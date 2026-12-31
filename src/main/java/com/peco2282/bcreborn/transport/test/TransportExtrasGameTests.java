/*
 * BC Reborn
 *
 * Copyright (c) 2011-2017, SpaceToad and the BuildCraft Team
 * Copyright (c) 2025-2026 peco2282
 *
 * Contains original work and code derived from BuildCraft.
 *
 * Licensed under the Minecraft Mod Public License 1.0 (MMPL).
 * See LICENSE for details.
 */
package com.peco2282.bcreborn.transport.test;

import com.mojang.authlib.GameProfile;
import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.common.block.EngineBlock;
import com.peco2282.bcreborn.core.statements.ActionRedstoneOutput;
import com.peco2282.bcreborn.energy.EnergyBlocks;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.TransportItems;
import com.peco2282.bcreborn.transport.TransportStatements;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.block.entity.FilteredBufferBlockEntity;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.gates.Gate;
import com.peco2282.bcreborn.transport.gates.GateDefinition;
import com.peco2282.bcreborn.transport.gates.GatePluggable;
import com.peco2282.bcreborn.transport.item.GateCopierItem;
import com.peco2282.bcreborn.transport.menu.FilteredBufferMenu;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import com.peco2282.bcreborn.transport.pipe.pluggable.PowerAdapterPluggable;
import com.peco2282.bcreborn.transport.statements.TriggerPipeContents.PipeContents;
import com.peco2282.bcreborn.common.gui.slots.IPhantomSlot;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

/** The Filtered Buffer, Gate Copier and Power Adapter of the original transport module. */
@GameTestHolder(BCRebornTransport.MODID)
public class TransportExtrasGameTests {
  private static final BlockPos POS = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  private static FilteredBufferBlockEntity buffer(GameTestHelper helper) {
    helper.setBlock(POS, TransportBlocks.FILTERED_BUFFER.get());
    return TestBlocks.be(helper, POS, FilteredBufferBlockEntity.class);
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void filteredBufferTakesOnlyFilteredItems(GameTestHelper helper) {
    FilteredBufferBlockEntity buffer = buffer(helper);
    buffer.getFilters().setItem(0, new ItemStack(Items.COBBLESTONE));
    buffer.getFilters().setItem(1, new ItemStack(Items.IRON_PICKAXE));
    IItemHandler handler = buffer.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElseThrow(IllegalStateException::new);
    check(helper, handler.getSlots() == 9, "Nine storage slots");
    check(helper, handler.insertItem(0, new ItemStack(Items.COBBLESTONE, 64), false).isEmpty(), "Slot 0 takes cobblestone");
    check(helper, handler.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "Slot 0 refuses dirt");
    check(helper, handler.insertItem(2, new ItemStack(Items.COBBLESTONE), false).getCount() == 1, "A slot without a filter takes nothing");
    ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
    worn.setDamageValue(100);
    check(helper, handler.insertItem(1, worn, false).isEmpty(), "A damageable item fits its filter at any damage");
    check(helper, buffer.getItem(0).getCount() == 64 && buffer.getItem(1).is(Items.IRON_PICKAXE), "The items must be stored");
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void filteredBufferKeepsAndDropsItsContents(GameTestHelper helper) {
    FilteredBufferBlockEntity buffer = buffer(helper);
    buffer.getFilters().setItem(3, new ItemStack(Items.COBBLESTONE));
    buffer.setItem(3, new ItemStack(Items.COBBLESTONE, 10));
    CompoundTag saved = buffer.saveWithoutMetadata();
    FilteredBufferBlockEntity copy = new FilteredBufferBlockEntity(buffer.getBlockPos(), buffer.getBlockState());
    copy.load(saved);
    check(helper, copy.getItem(3).getCount() == 10 && copy.getFilters().getItem(3).is(Items.COBBLESTONE), "Storage and filters must be saved");
    helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
    int dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(2)).stream()
      .filter(e -> e.getItem().is(Items.COBBLESTONE)).mapToInt(e -> e.getItem().getCount()).sum();
    check(helper, dropped == 10, "Breaking the buffer drops what it stores, dropped " + dropped);
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void filteredBufferFilterIsLockedWhileItsSlotHoldsItems(GameTestHelper helper) {
    FilteredBufferBlockEntity buffer = buffer(helper);
    buffer.getFilters().setItem(0, new ItemStack(Items.COBBLESTONE));
    FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "BufferTest"));
    FilteredBufferMenu menu = new FilteredBufferMenu(1, player.getInventory(), buffer);
    check(helper, menu.getSlot(0) instanceof IPhantomSlot filter && filter.canAdjust(), "An empty slot's filter can change");
    buffer.setItem(0, new ItemStack(Items.COBBLESTONE));
    check(helper, menu.getSlot(0) instanceof IPhantomSlot filter && !filter.canAdjust(), "A filter is locked while its slot holds items");
    check(helper, !menu.getSlot(3).mayPlace(new ItemStack(Items.DIRT)) && menu.getSlot(1).mayPlace(new ItemStack(Items.COBBLESTONE)),
      "Storage slots only take their filter's item");
    helper.succeed();
  }

  private static Gate gate(GameTestHelper helper, BlockPos pos, GateDefinition.GateMaterial material, GateDefinition.GateLogic logic) {
    helper.setBlock(pos, TransportBlocks.get(PipeType.ITEM, PipeMaterial.COBBLESTONE).get());
    PipeBlockEntity pipe = TestBlocks.be(helper, pos, PipeBlockEntity.class);
    Gate gate = new Gate(pipe.getPipe(), material, logic, Direction.UP);
    pipe.setPipePluggable(Direction.UP, new GatePluggable(gate));
    return ((GatePluggable) TestBlocks.req(pipe.getPipePluggable(Direction.UP))).realGate;
  }

  /** Right-clicks the top of the pipe at {@code pos}, where its gate sits. */
  private static void click(GameTestHelper helper, FakePlayer player, BlockPos pos, boolean sneaking) {
    BlockPos abs = helper.absolutePos(pos);
    player.setShiftKeyDown(sneaking);
    ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
    BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.45, 0), Direction.UP, abs, false);
    UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
    stack.getItem().onItemUseFirst(stack, context);
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void gateCopierCopiesAndPastesRules(GameTestHelper helper) {
    Gate source = gate(helper, new BlockPos(0, 1, 1), GateDefinition.GateMaterial.IRON, GateDefinition.GateLogic.AND);
    source.setTrigger(0, TransportStatements.TRIGGER_PIPE_CONTENTS.get(PipeContents.empty).get());
    // An action every pipe offers (a pipe direction action is only valid on an iron pipe).
    source.setAction(0, source.getAllValidActions().stream().filter(a -> a instanceof ActionRedstoneOutput).findFirst().orElseThrow());
    Gate target = gate(helper, new BlockPos(2, 1, 1), GateDefinition.GateMaterial.IRON, GateDefinition.GateLogic.AND);

    FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "CopierTest"));
    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TransportItems.GATE_COPIER.get()));
    ItemStack copier = player.getItemInHand(InteractionHand.MAIN_HAND);
    click(helper, player, new BlockPos(2, 1, 1), true);
    check(helper, !GateCopierItem.hasCopy(copier) && target.getTrigger(0) == null, "An empty copier pastes nothing");
    click(helper, player, new BlockPos(0, 1, 1), false);
    check(helper, GateCopierItem.hasCopy(copier), "Right-clicking a gate copies it");
    click(helper, player, new BlockPos(2, 1, 1), true);
    check(helper, target.getTrigger(0) == source.getTrigger(0) && target.getAction(0) == source.getAction(0),
      "Sneak + right-click pastes the rules, got " + target.getTrigger(0) + " / " + target.getAction(0));
    player.setShiftKeyDown(false);
    helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
    click(helper, player, new BlockPos(1, 1, 1), false);
    copier.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
      new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))), Direction.UP, helper.absolutePos(new BlockPos(1, 1, 1)), false)));
    check(helper, !GateCopierItem.hasCopy(copier), "Copying something that is not a gate clears the copier");
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void gateCopierWarnsAboutSmallerGatesAndOtherLogic(GameTestHelper helper) {
    Gate source = gate(helper, new BlockPos(0, 1, 1), GateDefinition.GateMaterial.DIAMOND, GateDefinition.GateLogic.AND);
    source.setTrigger(0, TransportStatements.TRIGGER_PIPE_CONTENTS.get(PipeContents.empty).get());
    Gate target = gate(helper, new BlockPos(2, 1, 1), GateDefinition.GateMaterial.REDSTONE, GateDefinition.GateLogic.OR);
    List<String> warnings = GateCopierItem.paste(target, GateCopierItem.copy(source));
    check(helper, warnings.contains("warning.slots") && warnings.contains("warning.logic"),
      "A smaller gate with other logic must warn, got " + warnings);
    check(helper, target.getTrigger(0) == source.getTrigger(0), "What fits is still pasted");
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void powerAdapterLetsAPowerPipeChargeAStripesPipe(GameTestHelper helper) {
    BlockPos engine = new BlockPos(0, 1, 1);
    helper.setBlock(engine.below(), Blocks.REDSTONE_BLOCK);
    helper.setBlock(engine, EnergyBlocks.CREATIVE_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.EAST));
    BlockPos powerPos = new BlockPos(1, 1, 1);
    BlockPos stripesPos = new BlockPos(2, 1, 1);
    helper.setBlock(stripesPos, TransportBlocks.get(PipeType.ITEM, PipeMaterial.STRIPES).get());
    PipeBlockEntity stripes = TestBlocks.be(helper, stripesPos, PipeBlockEntity.class);
    helper.setBlock(powerPos, TransportBlocks.get(PipeType.ENERGY, PipeMaterial.WOOD).get());
    check(helper, !PipeBlock.isConnected(helper.getBlockState(powerPos), Direction.EAST), "Without an adapter the power pipe stays apart");
    // Installing the adapter afterwards must connect the power pipe already there.
    stripes.setPipePluggable(Direction.WEST, new PowerAdapterPluggable());

    IEnergyStorage adapter = stripes.getCapability(ForgeCapabilities.ENERGY, Direction.WEST).orElseThrow(IllegalStateException::new);
    check(helper, adapter.receiveEnergy(1000, true) == PowerAdapterPluggable.MAX_POWER && !adapter.canExtract(),
      "The adapter passes at most 40 RF per call and gives nothing back");
    check(helper, PipeBlock.isConnected(helper.getBlockState(powerPos), Direction.EAST), "The power pipe must connect to the adapter");
    check(helper, !PipeBlock.isConnected(helper.getBlockState(stripesPos), Direction.WEST), "The adapter closes its side of the item pipe");
    helper.succeedWhen(() -> helper.assertTrue(stripes.getExtractionEnergy() > 0,
      "Power must reach the stripes pipe's battery through the adapter"));
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void powerPipeIgnoresAnItemPipeWithoutAdapter(GameTestHelper helper) {
    BlockPos engine = new BlockPos(0, 1, 1);
    helper.setBlock(engine.below(), Blocks.REDSTONE_BLOCK);
    helper.setBlock(engine, EnergyBlocks.CREATIVE_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.EAST));
    helper.setBlock(new BlockPos(2, 1, 1), TransportBlocks.get(PipeType.ITEM, PipeMaterial.STRIPES).get());
    PipeBlockEntity stripes = TestBlocks.be(helper, new BlockPos(2, 1, 1), PipeBlockEntity.class);
    helper.setBlock(new BlockPos(1, 1, 1), TransportBlocks.get(PipeType.ENERGY, PipeMaterial.WOOD).get());
    helper.runAfterDelay(40, () -> {
      check(helper, !PipeBlock.isConnected(helper.getBlockState(new BlockPos(1, 1, 1)), Direction.EAST), "No adapter, no connection");
      check(helper, stripes.getExtractionEnergy() == 0, "Without an adapter the item pipe gets no power from a power pipe");
      helper.succeed();
    });
  }

  /** A right click as the server gets it: unlike {@code BlockState.use}, it honours {@code doesSneakBypassUse()}. */
  private static void rightClick(GameTestHelper helper, FakePlayer player, ItemStack held, Vec3 offset, Direction face, boolean sneaking) {
    BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
    player.setItemInHand(InteractionHand.MAIN_HAND, held);
    player.setShiftKeyDown(sneaking);
    player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND,
      new BlockHitResult(Vec3.atCenterOf(pos).add(offset), face, pos, false));
    player.setShiftKeyDown(false);
  }

  /** Original {@code BlockGenericPipe.onBlockActivated()}: what an item in the hand does to a pipe, sneaking or not. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void itemsInTheHandReachThePipeLikeTheOriginal(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 1, 1);
    // A diamond pipe: it opens its screen for everything that is not handled before.
    helper.setBlock(pos, TransportBlocks.get(PipeType.ITEM, PipeMaterial.DIAMOND).get());
    PipeBlockEntity pipe = TestBlocks.be(helper, pos, PipeBlockEntity.class);
    FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ClickTest"));
    Vec3 core = new Vec3(0, 0, -0.25);
    Vec3 plate = new Vec3(0, 0, -0.5);

    com.peco2282.bcreborn.api.transport.PipeWire red = com.peco2282.bcreborn.api.transport.PipeWire.RED;
    rightClick(helper, player, red.getStack(), core, Direction.NORTH, true);
    check(helper, pipe.isWired(red), "Sneaking with a wire puts it on");
    rightClick(helper, player, red.getStack(), core, Direction.NORTH, true);
    check(helper, !pipe.isWired(red), "Sneaking again with the same wire takes it off");

    ItemStack facade = TransportItems.FACADE.get().getFacadeForBlock(Blocks.STONE.defaultBlockState());
    ItemStack plug = new ItemStack(TransportItems.PIPE_PLUG.get());
    for (ItemStack stack : new ItemStack[]{facade, plug}) {
      rightClick(helper, player, stack.copy(), core, Direction.NORTH, false);
      var installed = pipe.getPipePluggable(Direction.NORTH);
      check(helper, installed != null, stack + " must go onto the pipe instead of opening its screen");
      rightClick(helper, player, (stack == facade ? plug : facade).copy(), plate, Direction.NORTH, true);
      check(helper, pipe.getPipePluggable(Direction.NORTH) == installed, "Sneaking with another pluggable leaves " + stack);
      rightClick(helper, player, stack.copy(), plate, Direction.NORTH, true);
      check(helper, pipe.getPipePluggable(Direction.NORTH) == null, "Sneaking with the same kind takes " + stack + " off");
    }

    pipe.setGlassColor(net.minecraft.world.item.DyeColor.RED);
    rightClick(helper, player, new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET), core, Direction.NORTH, false);
    check(helper, pipe.getGlassColor() == null, "A water bucket washes the glass colour off");
    check(helper, player.getMainHandItem().is(net.minecraft.world.item.Items.WATER_BUCKET), "The bucket stays full");

    ItemStack map = new ItemStack(com.peco2282.bcreborn.core.CoreItems.MAP_LOCATION.get());
    rightClick(helper, player, map, core, Direction.NORTH, false);
    ItemStack marked = player.getMainHandItem();
    check(helper, marked.getItem() instanceof com.peco2282.bcreborn.api.items.IMapLocation location
        && pipe.getBlockPos().equals(location.getPoint(marked)) && location.getPointSide(marked) == Direction.NORTH,
      "A map location records the clicked side of the pipe, got " + marked.getTag());
    helper.succeed();
  }

  /** Original {@code onBlockActivated()} of the machines that take fluid containers, pipes and the wrench. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void itemsInTheHandReachTheMachinesLikeTheOriginal(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 1, 1);
    FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "MachineTest"));
    player.getAbilities().instabuild = false;
    Vec3 side = new Vec3(0, 0, -0.5);
    ItemStack pipe = new ItemStack(TransportBlocks.get(PipeType.ITEM, PipeMaterial.COBBLESTONE).get());
    ItemStack water = new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET);

    // A pipe goes next to the machine instead of opening its screen.
    for (net.minecraft.world.level.block.Block machine : new net.minecraft.world.level.block.Block[]{
      com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get(), com.peco2282.bcreborn.energy.EnergyBlocks.IRON_ENGINE.get(),
      com.peco2282.bcreborn.factory.FactoryBlocks.HOPPER.get(), com.peco2282.bcreborn.factory.FactoryBlocks.AUTO_WORKBENCH.get()}) {
      helper.setBlock(pos.north(), Blocks.AIR);
      helper.setBlock(pos, machine);
      rightClick(helper, player, pipe.copy(), side, Direction.NORTH, false);
      check(helper, helper.getBlockState(pos.north()).getBlock() instanceof com.peco2282.bcreborn.transport.block.PipeBlock,
        "A pipe must be placed next to " + machine);
    }
    helper.setBlock(pos.north(), Blocks.AIR);

    var builders = com.peco2282.bcreborn.builders.BuildersBlock.BUILDER.get();
    helper.setBlock(pos, builders);
    rightClick(helper, player, water.copy(), side, Direction.NORTH, false);
    var tank = TestBlocks.be(helper, pos, com.peco2282.bcreborn.builders.block.entity.BuilderBlockEntity.class).getFluidTanks().get(0);
    check(helper, tank.getFluidAmount() == 1000, "A water bucket fills the builder, has " + tank.getFluidAmount());
    check(helper, player.getMainHandItem().is(net.minecraft.world.item.Items.BUCKET), "The bucket is empty then");

    helper.setBlock(pos, com.peco2282.bcreborn.energy.EnergyBlocks.IRON_ENGINE.get());
    var engine = TestBlocks.be(helper, pos, com.peco2282.bcreborn.energy.block.entity.IronEngineBlockEntity.class);
    var execute = net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
    engine.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), execute);
    check(helper, engine.drain(1000, execute).isEmpty(), "The coolant does not come out unasked");
    engine.fill(new net.minecraftforge.fluids.FluidStack(com.peco2282.bcreborn.energy.EnergyFluids.OIL_SOURCE.get(), 1000), execute);
    rightClick(helper, player, new ItemStack(net.minecraft.world.item.Items.BUCKET), side, Direction.NORTH, false);
    check(helper, player.getMainHandItem().is(com.peco2282.bcreborn.energy.EnergyFluids.OIL_BUCKET.get()), "An empty bucket takes the fuel out, has "
      + player.getMainHandItem());

    helper.setBlock(pos, com.peco2282.bcreborn.factory.FactoryBlocks.TANK.get());
    var fluidTank = TestBlocks.be(helper, pos, com.peco2282.bcreborn.factory.block.entity.TankBlockEntity.class);
    fluidTank.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 1000), execute);
    rightClick(helper, player, water.copy(), side, Direction.NORTH, false);
    check(helper, helper.getBlockState(pos.north()).isAir(), "A bucket that the tank refuses is not emptied next to it");

    helper.setBlock(pos, com.peco2282.bcreborn.factory.FactoryBlocks.PUMP.get());
    var pump = TestBlocks.be(helper, pos, com.peco2282.bcreborn.factory.block.entity.PumpBlockEntity.class);
    var single = (com.peco2282.bcreborn.energy.fluids.SingleUseTank) pump.tank;
    single.setAcceptedFluid(net.minecraft.world.level.material.Fluids.LAVA);
    rightClick(helper, player, new ItemStack(com.peco2282.bcreborn.core.CoreItems.WRENCH.get()), side, Direction.NORTH, false);
    check(helper, single.getAcceptedFluid() == null, "The wrench lets the pump take another fluid");
    helper.succeed();
  }

  /** Original {@code TilePump}: the signal stops the pumping only, and a waterlogged block is not pumped away. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void poweredPumpStillEmptiesItsTank(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 1, 1);
    var execute = net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
    helper.setBlock(pos, com.peco2282.bcreborn.factory.FactoryBlocks.PUMP.get());
    helper.setBlock(pos.east(), com.peco2282.bcreborn.factory.FactoryBlocks.TANK.get());
    helper.setBlock(pos.above(), Blocks.REDSTONE_BLOCK);
    var pump = TestBlocks.be(helper, pos, com.peco2282.bcreborn.factory.block.entity.PumpBlockEntity.class);
    pump.tank.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), execute);
    check(helper, !pump.hasWork(), "Nothing to pump is no work");

    BlockPos stairs = helper.absolutePos(pos.west());
    helper.getLevel().setBlock(stairs, Blocks.OAK_STAIRS.defaultBlockState()
      .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true), 3);
    check(helper, com.peco2282.bcreborn.common.utils.BlockUtils.drainBlock(helper.getLevel(), stairs, true).getAmount() == 1000, "The water comes out");
    check(helper, helper.getLevel().getBlockState(stairs).is(Blocks.OAK_STAIRS) && helper.getLevel().getFluidState(stairs).isEmpty(), "The stairs stay");

    var tank = TestBlocks.be(helper, pos.east(), com.peco2282.bcreborn.factory.block.entity.TankBlockEntity.class);
    helper.succeedWhen(() -> helper.assertTrue(tank.tank.getFluidAmount() == 1000, "The powered pump must push its water out, tank has "
      + tank.tank.getFluidAmount()));
  }

  /** Original {@code TileAutoWorkbench.canConnectEnergy()}: redstone engines only. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void onlyRedstoneEnginesPowerTheAutoWorkbench(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 1, 1);
    helper.setBlock(pos, com.peco2282.bcreborn.factory.FactoryBlocks.AUTO_WORKBENCH.get());
    helper.setBlock(pos.west(), com.peco2282.bcreborn.core.CoreBlocks.WOODEN_ENGINE.get());
    helper.setBlock(pos.east(), com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get());
    var bench = helper.getBlockEntity(pos);
    var energy = net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY;
    check(helper, bench.getCapability(energy, Direction.WEST).isPresent(), "A redstone engine connects");
    check(helper, !bench.getCapability(energy, Direction.EAST).isPresent(), "A stirling engine does not");
    helper.succeed();
  }
}
