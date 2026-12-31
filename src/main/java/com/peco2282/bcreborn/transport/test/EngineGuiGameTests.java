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
import com.peco2282.bcreborn.builders.BuildersBlock;
import com.peco2282.bcreborn.common.block.EngineBlock;
import com.peco2282.bcreborn.core.CoreItems;
import com.peco2282.bcreborn.energy.EnergyBlocks;
import com.peco2282.bcreborn.energy.EnergyFluids;
import com.peco2282.bcreborn.energy.block.entity.IronEngineBlockEntity;
import com.peco2282.bcreborn.energy.block.entity.StoneEngineBlockEntity;
import com.peco2282.bcreborn.energy.menu.IronEngineMenu;
import com.peco2282.bcreborn.energy.menu.StoneEngineMenu;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Verifies the engine GUI data and piston sync ported from the original 7.1.x {@code GuiEngine},
 * {@code GuiCombustionEngine} and {@code TileEngineBase}.
 */
@GameTestHolder(BCRebornTransport.MODID)
public class EngineGuiGameTests {
  private static final BlockPos ENGINE = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  /**
   * Copies the server menu data into a client menu the way the vanilla data packet does
   * ({@code ClientboundContainerSetDataPacket} writes each value as a short).
   */
  private static void sync(AbstractContainerMenu server, AbstractContainerMenu client) {
    server.addSlotListener(new ContainerListener() {
      @Override
      public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) {
      }

      @Override
      public void dataChanged(AbstractContainerMenu menu, int id, int value) {
        client.setData(id, (short) value);
      }
    });
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void ironEngineMenuSyncsLargeEnergyAndTanks(GameTestHelper helper) {
    helper.setBlock(ENGINE, EnergyBlocks.IRON_ENGINE.get().defaultBlockState());
    IronEngineBlockEntity engine = TestBlocks.be(helper, ENGINE, IronEngineBlockEntity.class);
    CompoundTag tag = engine.saveWithoutMetadata();
    tag.getCompound("engineEnergy").putInt("Energy", 70000);
    engine.load(tag);
    engine.fill(new FluidStack(EnergyFluids.OIL_SOURCE.get(), 4000), FluidAction.EXECUTE);
    engine.fill(new FluidStack(Fluids.WATER, 2500), FluidAction.EXECUTE);

    var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "EngineGuiTest"));
    IronEngineMenu server = new IronEngineMenu(1, player.getInventory(), engine);
    IronEngineMenu client = new IronEngineMenu(1, new Inventory(player));
    sync(server, client);

    check(helper, client.getEnergy() == 70000,
      "Energy above 32767 must survive the 16-bit data slots, got " + client.getEnergy());
    check(helper, client.getMaxEnergy() == engine.getMaxEnergyStored(), "Max energy must sync");
    check(helper, client.getFuel().getAmount() == 4000 && client.getFuel().getFluid() == EnergyFluids.OIL_SOURCE.get(),
      "The client must see the fuel tank, got " + client.getFuel().getAmount());
    check(helper, client.getCoolant().getAmount() == 2500 && client.getCoolant().getFluid() == Fluids.WATER,
      "The client must see the coolant tank");
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void stoneEngineShiftClickMovesFuel(GameTestHelper helper) {
    helper.setBlock(ENGINE, EnergyBlocks.STONE_ENGINE.get().defaultBlockState());
    StoneEngineBlockEntity engine = TestBlocks.be(helper, ENGINE, StoneEngineBlockEntity.class);
    var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "EngineShiftTest"));
    BlockPos abs = helper.absolutePos(ENGINE);
    player.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5);
    player.getInventory().setItem(0, new ItemStack(Items.COAL, 8));
    StoneEngineMenu menu = new StoneEngineMenu(1, player.getInventory(), engine);

    // Slot layout: engine slot 0, then 27 main inventory slots, then the 9 hotbar slots (hotbar 0 = menu slot 28).
    menu.quickMoveStack(player, 28);
    check(helper, engine.getItem(0).is(Items.COAL) && engine.getItem(0).getCount() == 8,
      "Shift-click must move fuel into the engine (it used to return an acacia door)");
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void wrenchTurnsStoneEngine(GameTestHelper helper) {
    checkWrenchTurns(helper, EnergyBlocks.STONE_ENGINE.get());
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void wrenchTurnsIronEngine(GameTestHelper helper) {
    checkWrenchTurns(helper, EnergyBlocks.IRON_ENGINE.get());
  }

  /** Using the block with a wrench must turn the engine to its other receiver instead of opening the GUI. */
  private static void checkWrenchTurns(GameTestHelper helper, Block block) {
    // Fillers on two sides take power and do not turn themselves.
    for (Direction side : new Direction[]{Direction.EAST, Direction.WEST}) {
      helper.setBlock(ENGINE.relative(side), BuildersBlock.FILLER.get().defaultBlockState());
    }
    helper.setBlock(ENGINE, block.defaultBlockState());
    helper.runAfterDelay(5, () -> {
      var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "EngineWrenchTest"));
      BlockPos abs = helper.absolutePos(ENGINE);
      player.setPos(abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5);
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CoreItems.WRENCH.get()));
      Direction before = helper.getBlockState(ENGINE).getValue(EngineBlock.FACING);
      helper.getBlockState(ENGINE).use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
        new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
      Direction after = helper.getBlockState(ENGINE).getValue(EngineBlock.FACING);
      check(helper, after != before && after.getAxis() == Direction.Axis.X,
        "The wrench must turn the engine to a receiver, " + before + " -> " + after);
      helper.succeed();
    });
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void syncDoesNotOverwritePistonPosition(GameTestHelper helper) {
    helper.setBlock(ENGINE, EnergyBlocks.STONE_ENGINE.get().defaultBlockState());
    StoneEngineBlockEntity engine = TestBlocks.be(helper, ENGINE, StoneEngineBlockEntity.class);
    engine.progress = 0.3f;

    FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
    engine.writeData(buf);
    StoneEngineBlockEntity client = new StoneEngineBlockEntity(engine.getBlockPos(), engine.getBlockState());
    client.progress = 0.7f;
    client.readData(buf);
    check(helper, client.progress == 0.7f,
      "The client animates on its own; sync must not overwrite the piston position (original TileEngineBase)");
    check(helper, buf.readableBytes() == 0, "Sync must carry only stage / pumping / orientation");
    helper.succeed();
  }

  /** The flag the client's piston follows: bit 3 of the synced state. */
  private static boolean isPumping(com.peco2282.bcreborn.common.block.entity.EngineBlockEntity<?> engine) {
    var buffer = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
    engine.writeData(buffer);
    return (buffer.readUnsignedByte() & 0x08) != 0;
  }

  /** Original TileEngineBase.sendPower(): the piston rests while the receiver is full, and moves again after. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void enginePistonRestsWhileTheReceiverIsFull(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 2, 1);
    helper.setBlock(pos.above(), com.peco2282.bcreborn.builders.BuildersBlock.FILLER.get());
    var filler = TestBlocks.be(helper, pos.above(), com.peco2282.bcreborn.builders.block.entity.FillerBlockEntity.class);
    filler.getBattery().setEnergy(filler.getBattery().getMaxEnergyStored());
    helper.setBlock(pos, com.peco2282.bcreborn.energy.EnergyBlocks.CREATIVE_ENGINE.get());
    helper.setBlock(pos.west(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
    var engine = TestBlocks.be(helper, pos, com.peco2282.bcreborn.energy.block.entity.CreativeEngineBlockEntity.class);
    helper.runAfterDelay(60, () -> {
      check(helper, engine.getOrientation() == net.minecraft.core.Direction.UP, "The engine must face the filler");
      check(helper, engine.getEnergyStored() > 0, "The engine must run");
      check(helper, !isPumping(engine), "Nothing is sent to a full receiver, so the piston must rest");
      filler.getBattery().setEnergy(0);
    });
    helper.runAfterDelay(64, () -> {
      check(helper, filler.getBattery().getEnergyStored() > 0, "The filler must be charged again");
      check(helper, isPumping(engine), "The piston must move while power goes out");
      helper.succeed();
    });
  }

  /** Original TileEngineStone: paper burns for 400 ticks at 1 RF a tick, also when it was the last sheet. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void stoneEngineBurnsPaper(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 2, 1);
    helper.setBlock(pos, com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get());
    helper.setBlock(pos.west(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
    var engine = TestBlocks.be(helper, pos, com.peco2282.bcreborn.energy.block.entity.StoneEngineBlockEntity.class);
    ItemStack paper = new ItemStack(net.minecraft.world.item.Items.PAPER);
    check(helper, engine.canPlaceItem(0, paper), "Paper is a fuel of the Stirling engine");
    engine.setItem(0, paper);
    helper.runAfterDelay(40, () -> {
      check(helper, engine.getItem(0).isEmpty() && engine.isBurning(), "The paper must burn");
      check(helper, engine.currentOutput == 1, "Paper gives 1 RF a tick, got " + engine.currentOutput);
      check(helper, engine.getEnergyStored() > 0 && engine.getEnergyStored() <= 41, "Stored " + engine.getEnergyStored());
      helper.succeed();
    });
  }

  /** Original TileEngineBase.updateEntity(): an overheated engine loses 50 RF a tick, whatever its output limit is. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void overheatedStoneEngineLosesFiftyPerTick(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 2, 1);
    helper.setBlock(pos, com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get());
    var engine = TestBlocks.be(helper, pos, com.peco2282.bcreborn.energy.block.entity.StoneEngineBlockEntity.class);
    engine.energyStage = com.peco2282.bcreborn.common.block.entity.EngineBlockEntity.EnergyStage.OVERHEAT;
    engine.receiveEnergyFromEngine(engine.getOrientation().getOpposite(), 5000, false);
    int before = engine.getEnergyStored();
    helper.runAfterDelay(20, () -> {
      int lost = before - engine.getEnergyStored();
      check(helper, before == 5000 && lost >= 18 * 50 && lost <= 22 * 50, "Lost " + lost + " of " + before);
      helper.succeed();
    });
  }

  /** Original TileEngineIron.canFill() / canDrain(): no fluid goes through the side the engine outputs to. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void ironEngineTakesNoFluidThroughItsOutput(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 2, 1);
    helper.setBlock(pos, com.peco2282.bcreborn.energy.EnergyBlocks.IRON_ENGINE.get());
    var engine = TestBlocks.be(helper, pos, com.peco2282.bcreborn.energy.block.entity.IronEngineBlockEntity.class);
    for (var side : net.minecraft.core.Direction.values()) {
      boolean open = engine.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER, side).isPresent();
      check(helper, open == (side != engine.getOrientation()), "Fluid access on " + side + ": " + open);
    }
    helper.succeed();
  }

  /** Original GuiEngine: the ledger shows the heat with two decimals, so the menu must not round it to degrees. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void engineMenuKeepsTheHeatDecimals(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 2, 1);
    helper.setBlock(pos, com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get());
    var engine = TestBlocks.be(helper, pos, com.peco2282.bcreborn.energy.block.entity.StoneEngineBlockEntity.class);
    engine.heat = 123.45F;
    var data = com.peco2282.bcreborn.energy.menu.EngineMenuData.create(engine, () -> 0);
    int heat = data.get(com.peco2282.bcreborn.energy.menu.EngineMenuData.HEAT);
    check(helper, heat == 12345, "The menu must carry 123.45 degrees, got " + heat);
    check(helper, com.peco2282.bcreborn.common.block.entity.EngineBlockEntity.MAX_HEAT * 100 <= Short.MAX_VALUE, "The value must fit the 16 bits of a data slot");
    helper.succeed();
  }

}
