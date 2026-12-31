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

import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.api.robots.ResourceId;
import com.peco2282.bcreborn.api.robots.ResourceIdBlock;
import com.peco2282.bcreborn.builders.BuildersBlock;
import com.peco2282.bcreborn.builders.BuildersItems;
import com.peco2282.bcreborn.builders.block.entity.ConstructionMarkerBlockEntity;
import com.peco2282.bcreborn.common.block.EngineBlock;
import com.peco2282.bcreborn.common.block.entity.EngineBlockEntity;
import com.peco2282.bcreborn.common.energy.EngineEnergyStorage;
import com.peco2282.bcreborn.energy.EnergyBlocks;
import com.peco2282.bcreborn.factory.FactoryBlocks;
import com.peco2282.bcreborn.robotics.RobotCommands;
import com.peco2282.bcreborn.robotics.RoboticsBlocks;
import com.peco2282.bcreborn.robotics.RoboticsRedstoneRobots;
import com.peco2282.bcreborn.robotics.block.entity.RequesterBlockEntity;
import com.peco2282.bcreborn.robotics.entity.RobotEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import com.peco2282.bcreborn.core.statements.DefaultTriggerProvider;
import com.peco2282.bcreborn.transport.TransportStatements;
import com.peco2282.bcreborn.transport.gates.Gate;
import com.peco2282.bcreborn.transport.gates.GateDefinition;
import com.peco2282.bcreborn.transport.gates.GatePluggable;
import com.peco2282.bcreborn.transport.statements.ActionValve;
import com.peco2282.bcreborn.transport.statements.TriggerPipeContents.PipeContents;

import java.util.List;

/**
 * Regression tests for the differences from the original 7.1.x listed in {@code docs/original-comparison.md}.
 */
@GameTestHolder(BCRebornTransport.MODID)
public class OriginalParityGameTests {
  private static final BlockPos CENTER = new BlockPos(1, 1, 1);

  private static void check(boolean condition, String message) {
    if (!condition) throw new GameTestAssertException(message);
  }

  private static List<ItemEntity> itemsAround(GameTestHelper helper, BlockPos pos) {
    return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(1.5));
  }

  private static void clearItems(GameTestHelper helper, BlockPos pos) {
    itemsAround(helper, pos).forEach(ItemEntity::discard);
  }

  /**
   * Original {@code BlockBuildCraft.breakBlock} drops the inventory, and the machines have a real hardness
   * (Builder / Filler / Architect / Library 5, Quarry 10, Frame 0.5).
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void brokenMachinesDropTheirInventory(GameTestHelper helper) {
    record Machine(Block block, int slot) {
    }
    List<Machine> machines = List.of(
      new Machine(BuildersBlock.BUILDER.get(), 1),
      new Machine(BuildersBlock.FILLER.get(), 0),
      new Machine(BuildersBlock.ARCHITECT.get(), 0),
      new Machine(BuildersBlock.BLUEPRINT_LIBRARY.get(), 0),
      new Machine(RoboticsBlocks.REQUESTER.get(), 0),
      new Machine(RoboticsBlocks.ZONE_PLAN.get(), 0),
      new Machine(FactoryBlocks.AUTO_WORKBENCH.get(), 0));
    for (Machine machine : machines) {
      clearItems(helper, CENTER);
      helper.setBlock(CENTER, machine.block().defaultBlockState());
      Container container = TestBlocks.be(helper, CENTER, Container.class);
      if (container instanceof RequesterBlockEntity requester) {
        requester.setRequest(machine.slot(), new ItemStack(Items.FLINT));
      }
      int count = 1; // the Architect's and the Library's slots hold one item
      container.setItem(machine.slot(), new ItemStack(Items.FLINT, count));
      helper.getLevel().destroyBlock(helper.absolutePos(CENTER), false);
      int dropped = itemsAround(helper, CENTER).stream().filter(e -> e.getItem().is(Items.FLINT))
        .mapToInt(e -> e.getItem().getCount()).sum();
      check(dropped == count, machine.block() + " must drop its " + count + " flint when broken, dropped " + dropped);
    }
    clearItems(helper, CENTER);

    record Hardness(Block block, float value) {
    }
    for (Hardness h : List.of(new Hardness(BuildersBlock.BUILDER.get(), 5F), new Hardness(BuildersBlock.FILLER.get(), 5F),
      new Hardness(BuildersBlock.ARCHITECT.get(), 5F), new Hardness(BuildersBlock.BLUEPRINT_LIBRARY.get(), 5F),
      new Hardness(BuildersBlock.QUARRY.get(), 10F), new Hardness(BuildersBlock.FRAME.get(), 0.5F))) {
      float actual = h.block().defaultBlockState().getDestroySpeed(helper.getLevel(), BlockPos.ZERO);
      check(actual == h.value(), h.block() + " must have hardness " + h.value() + ", has " + actual);
    }
    helper.succeed();
  }

  /** Original {@code TileEngineBase.isActive()} is always true: stored power still leaves after the fuel ran out. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void engineWithoutFuelStillSendsStoredPower(GameTestHelper helper) {
    BlockPos enginePos = new BlockPos(0, 1, 1);
    BlockPos receiverPos = new BlockPos(1, 1, 1);
    helper.setBlock(receiverPos, BuildersBlock.BUILDER.get().defaultBlockState());
    helper.setBlock(enginePos, EnergyBlocks.STONE_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.EAST));
    EngineBlockEntity engine = TestBlocks.be(helper, enginePos, EngineBlockEntity.class);
    EngineEnergyStorage<?> storage = TestBlocks.req(engine.getEngineStorage());
    storage.generateEnergy(5000, false);
    helper.setBlock(enginePos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    var receiver = TestBlocks.req(helper.getBlockEntity(receiverPos))
      .getCapability(ForgeCapabilities.ENERGY, Direction.WEST).resolve().orElseThrow();
    int start = receiver.getEnergyStored();
    helper.succeedWhen(() -> {
      check(!engine.isBurning(), "The engine has no fuel");
      helper.assertTrue(receiver.getEnergyStored() > start,
        "The stored power must reach the Builder, engine still holds " + engine.getEnergyStored());
    });
  }

  /** Forge 1.20.1 {@code onLivingAttack} returns true when the attack is allowed (1.7.10: when it was cancelled). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void playersCanDamageRobots(GameTestHelper helper) {
    RobotEntity robot = new RobotEntity(helper.getLevel(), RoboticsRedstoneRobots.ROBOT_LUMBERJACK.get());
    Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.5, 1.5));
    robot.setPos(at.x, at.y, at.z);
    robot.getBattery().receiveEnergy(RobotEntity.MAX_ENERGY, false);
    check(helper.getLevel().addFreshEntity(robot), "The robot must spawn");
    Player player = helper.makeMockPlayer();
    int before = robot.getBattery().getEnergyStored();
    check(robot.hurt(helper.getLevel().damageSources().playerAttack(player), 1F), "A player hit must hurt the robot");
    int lost = before - robot.getBattery().getEnergyStored();
    check(lost == 2600, "One damage point drains 2600 RF without armour, drained " + lost);

    // Original: each armour piece multiplies by 2 / (2 + defence); an iron helmet (2) halves it.
    robot.getWearables().add(new ItemStack(Items.IRON_HELMET));
    before = robot.getBattery().getEnergyStored();
    robot.invulnerableTime = 0;
    robot.hurt(helper.getLevel().damageSources().playerAttack(player), 1F);
    lost = before - robot.getBattery().getEnergyStored();
    check(lost == 1300, "An iron helmet halves the drain to 1300 RF, drained " + lost);
    robot.discard();
    helper.succeed();
  }

  /** {@code /robot} is not in the original; it needs permission level 2. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void robotCommandNeedsPermission(GameTestHelper helper) {
    var node = RobotCommands.command().build();
    var source = helper.getLevel().getServer().createCommandSourceStack();
    check(!node.canUse(source.withPermission(0)), "A normal player must not use /robot");
    check(node.canUse(source.withPermission(2)), "A game master can use /robot");
    helper.succeed();
  }

  /** Original {@code BlockConstructionMarker}: one blueprint at a time, taken back by sneaking with an empty hand. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 40)
  public void constructionMarkerKeepsAndReturnsItsBlueprint(GameTestHelper helper) {
    clearItems(helper, CENTER);
    helper.setBlock(CENTER.below(), Blocks.STONE);
    helper.setBlock(CENTER, BuildersBlock.CONSTRUCTION_MARKER.get().defaultBlockState()
      .setValue(com.peco2282.bcreborn.common.block.BuildCraftBlock.FACING, Direction.UP));
    ConstructionMarkerBlockEntity marker = TestBlocks.be(helper, CENTER, ConstructionMarkerBlockEntity.class);
    Player player = helper.makeMockPlayer();
    BlockState state = helper.getBlockState(CENTER);
    BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(CENTER)), Direction.UP, helper.absolutePos(CENTER), false);

    ItemStack first = new ItemStack(BuildersItems.BLUEPRINT_STANDARD.get());
    first.setHoverName(net.minecraft.network.chat.Component.literal("first"));
    player.setItemInHand(InteractionHand.MAIN_HAND, first);
    state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    check(marker.hasBlueprint() && player.getMainHandItem().isEmpty(), "The marker takes the first blueprint");

    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildersItems.BLUEPRINT_STANDARD.get()));
    state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    check(!player.getMainHandItem().isEmpty(), "A second blueprint stays in the hand");
    check(marker.getBlueprint().getHoverName().getString().equals("first"), "The first blueprint is kept");

    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    player.setShiftKeyDown(true);
    state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    check(!marker.hasBlueprint(), "Sneaking with an empty hand takes the blueprint back");
    check(itemsAround(helper, CENTER).stream().anyMatch(e -> e.getItem().getHoverName().getString().equals("first")),
      "The blueprint is dropped");
    clearItems(helper, CENTER);
    helper.succeed();
  }

  /** Original {@code TileRequester.isItemValidForSlot}: only the requested item fits a slot. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void requesterOnlyAcceptsRequestedItems(GameTestHelper helper) {
    helper.setBlock(CENTER, RoboticsBlocks.REQUESTER.get().defaultBlockState());
    RequesterBlockEntity requester = TestBlocks.be(helper, CENTER, RequesterBlockEntity.class);
    requester.setRequest(0, new ItemStack(Items.COBBLESTONE, 16));
    check(requester.canPlaceItem(0, new ItemStack(Items.COBBLESTONE)), "The requested item fits");
    check(!requester.canPlaceItem(0, new ItemStack(Items.DIRT)), "Another item does not fit a requested slot");
    check(!requester.canPlaceItem(1, new ItemStack(Items.COBBLESTONE)), "Nothing fits a slot without a request");
    var handler = requester.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve();
    check(handler.isPresent(), "Pipes and hoppers reach the slots");
    check(handler.get().insertItem(1, new ItemStack(Items.DIRT), true).getCount() == 1, "Pipes and hoppers follow the same rule");
    helper.succeed();
  }

  /** Original {@code ResourceIdBlock}: a side-less reservation (UNKNOWN) stays side-less after a reload. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void blockReservationSurvivesReload(GameTestHelper helper) {
    ResourceIdBlock id = new ResourceIdBlock(new BlockPos(3, 4, 5));
    CompoundTag tag = new CompoundTag();
    id.writeToNBT(tag);
    ResourceIdBlock loaded = ResourceId.load(tag);
    check(loaded != null && loaded.equals(new ResourceIdBlock(new BlockPos(3, 4, 5))),
      "The reloaded reservation must equal a new side-less one, got side " + (loaded == null ? null : loaded.side));
    ResourceIdBlock sided = new ResourceIdBlock(new BlockPos(3, 4, 5));
    sided.side = Direction.DOWN;
    CompoundTag sidedTag = new CompoundTag();
    sided.writeToNBT(sidedTag);
    check(sided.equals(ResourceId.load(sidedTag)), "A reservation with a side keeps it");
    helper.succeed();
  }

  private static PipeBlockEntity placePipe(GameTestHelper helper, BlockPos pos, PipeType type, PipeMaterial material) {
    BlockState state = TransportBlocks.get(type, material).get().defaultBlockState();
    helper.setBlock(pos, Block.updateFromNeighbourShapes(state, helper.getLevel(), helper.absolutePos(pos)));
    return TestBlocks.be(helper, pos, PipeBlockEntity.class);
  }

  private static boolean connected(GameTestHelper helper, BlockPos pipe, Direction side) {
    return helper.getBlockState(pipe).getValue(PipeBlock.PROPERTY_MAP.get(side));
  }

  /** Original TileBuilder is an IInventory and TileQuarry / TileEngineBase override the pipe connection. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void itemPipesFeedTheBuilderAndFollowConnectionOverrides(GameTestHelper helper) {
    helper.setBlock(new BlockPos(2, 1, 1), BuildersBlock.BUILDER.get().defaultBlockState());
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.COBBLESTONE);
    check(connected(helper, CENTER, Direction.EAST), "An item pipe connects to the Builder");
    var builder = TestBlocks.be(helper, new BlockPos(2, 1, 1), Container.class);
    check(!builder.canPlaceItem(0, new ItemStack(Items.STONE)) && builder.canPlaceItem(1, new ItemStack(Items.STONE)),
      "The Builder's blueprint slot only takes blueprints");

    // Engine output face: no item pipe; the Quarry: item pipes always connect.
    helper.setBlock(new BlockPos(1, 1, 0), EnergyBlocks.STONE_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.SOUTH));
    helper.setBlock(new BlockPos(0, 1, 1), BuildersBlock.QUARRY.get().defaultBlockState());
    boolean[] injected = {false};
    helper.succeedWhen(() -> {
      if (!injected[0]) {
        check(!connected(helper, CENTER, Direction.NORTH), "An item pipe does not connect to an engine's output face");
        check(connected(helper, CENTER, Direction.WEST), "An item pipe connects to the Quarry");
        TestBlocks.be(helper, CENTER, PipeBlockEntity.class).injectItem(new ItemStack(Items.COBBLESTONE, 4), Direction.SOUTH);
        injected[0] = true;
      }
      int count = 0;
      for (int i = 1; i < builder.getContainerSize(); i++) {
        if (builder.getItem(i).is(Items.COBBLESTONE)) count += builder.getItem(i).getCount();
      }
      helper.assertTrue(count == 4, "The pipe must deliver the cobblestone into the Builder, found " + count);
    });
  }

  /** Original PipeItemsObsidian: a 2560 RF battery, sucks on the side opposite its only connection. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void obsidianPipeSucksItemsIntoAChest(GameTestHelper helper) {
    clearItems(helper, CENTER);
    helper.setBlock(new BlockPos(1, 1, 0), Blocks.CHEST.defaultBlockState());
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.OBSIDIAN);
    check(pipe.getBattery() != null && pipe.getBattery().getMaxEnergyStored() == 2560, "The Obsidian pipe has a 2560 RF battery");
    check(pipe.getCapability(ForgeCapabilities.ENERGY, Direction.UP).isPresent(), "Engines can power the Obsidian pipe");
    pipe.getBattery().setEnergy(2560);
    ItemEntity item = new ItemEntity(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 2)).getX() + 0.5,
      helper.absolutePos(new BlockPos(1, 1, 2)).getY() + 0.2, helper.absolutePos(new BlockPos(1, 1, 2)).getZ() + 0.5,
      new ItemStack(Items.FLINT, 3));
    item.setDeltaMovement(Vec3.ZERO);
    helper.getLevel().addFreshEntity(item);
    ChestBlockEntity chest = TestBlocks.be(helper, new BlockPos(1, 1, 0), ChestBlockEntity.class);
    helper.succeedWhen(() -> {
      helper.assertTrue(chest.countItem(Items.FLINT) == 3, "The sucked flint must reach the chest, chest has " + chest.countItem(Items.FLINT));
      helper.assertTrue(pipe.getBattery().getEnergyStored() < 2560, "Sucking costs energy");
    });
  }

  /** Original onEntityCollidedWithBlock: an item touching the pipe is taken without energy. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void obsidianPipeTakesItemsTouchingItForFree(GameTestHelper helper) {
    clearItems(helper, CENTER);
    helper.setBlock(new BlockPos(1, 1, 0), Blocks.CHEST.defaultBlockState());
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.OBSIDIAN);
    BlockPos abs = helper.absolutePos(CENTER);
    // Resting on top of the pipe centre (0.75), still inside the pipe block.
    ItemEntity item = new ItemEntity(helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.8, abs.getZ() + 0.5, new ItemStack(Items.FLINT, 2));
    item.setDeltaMovement(Vec3.ZERO);
    helper.getLevel().addFreshEntity(item);
    ChestBlockEntity chest = TestBlocks.be(helper, new BlockPos(1, 1, 0), ChestBlockEntity.class);
    helper.succeedWhen(() -> {
      helper.assertTrue(chest.countItem(Items.FLINT) == 2, "The touching flint must reach the chest");
      helper.assertTrue(pipe.getBattery().getEnergyStored() == 0, "Distance 0 needs no energy");
    });
  }

  /** Original PipeTransportPower: engines only connect to Wood / Emerald pipes, which take only what was asked. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void enginesKeepTheirPowerWithoutDemand(GameTestHelper helper) {
    BlockPos enginePos = new BlockPos(0, 1, 1);
    helper.setBlock(enginePos, EnergyBlocks.STONE_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.EAST));
    EngineBlockEntity engine = TestBlocks.be(helper, enginePos, EngineBlockEntity.class);
    EngineEnergyStorage<?> storage = TestBlocks.req(engine.getEngineStorage());
    storage.generateEnergy(5000, false);
    helper.setBlock(enginePos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    placePipe(helper, CENTER, PipeType.ENERGY, PipeMaterial.COBBLESTONE);
    helper.runAfterDelay(10, () -> {
      check(!connected(helper, CENTER, Direction.WEST), "A cobblestone power pipe does not connect to an engine");
      check(engine.getEnergyStored() == 5000, "No power leaves into a pipe that does not take it, engine has " + engine.getEnergyStored());
      // A Wood pipe with nothing behind it asks for nothing either.
      placePipe(helper, CENTER, PipeType.ENERGY, PipeMaterial.WOOD);
      helper.runAfterDelay(10, () -> {
        check(connected(helper, CENTER, Direction.WEST), "A wood power pipe connects to the engine");
        check(engine.getEnergyStored() == 5000, "A wood pipe without demand takes nothing, engine has " + engine.getEnergyStored());
        helper.succeed();
      });
    });
  }

  /** Original TileEngineBase.isPoweredTile(): every engine works the pipes that use power, not only the redstone engine. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void enginesDriveExtractionPipes(GameTestHelper helper) {
    BlockPos enginePos = CENTER.above();
    helper.setBlock(new BlockPos(0, 1, 1), FactoryBlocks.TANK.get().defaultBlockState());
    helper.setBlock(new BlockPos(2, 1, 1), FactoryBlocks.TANK.get().defaultBlockState());
    var from = TestBlocks.be(helper, new BlockPos(0, 1, 1), com.peco2282.bcreborn.factory.block.entity.TankBlockEntity.class);
    var to = TestBlocks.be(helper, new BlockPos(2, 1, 1), com.peco2282.bcreborn.factory.block.entity.TankBlockEntity.class);
    from.tank.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 4000),
      net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.FLUID, PipeMaterial.WOOD);
    pipe.setExtractionSide(Direction.WEST);
    helper.setBlock(enginePos, EnergyBlocks.CREATIVE_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.DOWN));
    helper.setBlock(enginePos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    EngineBlockEntity<?> engine = TestBlocks.be(helper, enginePos, EngineBlockEntity.class);
    helper.succeedWhen(() -> {
      helper.assertTrue(engine.isPoweredTile(Direction.DOWN), "The wood fluid pipe takes engine power");
      helper.assertTrue(to.tank.getFluidAmount() > 0, "The engine must move the fluid");
    });
  }

  /** Original TileGenericPipe.internalGetEnergyHandler(): which pipes and pluggables take power on a side. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void enginesFindEveryPowerReceiverOnPipes(GameTestHelper helper) {
    BlockPos enginePos = CENTER.above();
    helper.setBlock(enginePos, EnergyBlocks.STONE_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.DOWN));
    EngineBlockEntity<?> engine = TestBlocks.be(helper, enginePos, EngineBlockEntity.class);
    for (PipeMaterial material : new PipeMaterial[]{PipeMaterial.WOOD, PipeMaterial.EMERALD, PipeMaterial.OBSIDIAN, PipeMaterial.STRIPES}) {
      placePipe(helper, CENTER, PipeType.ITEM, material);
      check(engine.isPoweredTile(Direction.DOWN), material + " item pipes take engine power");
    }
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.STONE);
    check(!engine.isPoweredTile(Direction.DOWN), "A stone item pipe takes no power");
    pipe.setPipePluggable(Direction.UP, new com.peco2282.bcreborn.robotics.station.RobotStationPluggable());
    check(engine.isPoweredTile(Direction.DOWN), "A robot station takes engine power");
    pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.WOOD);
    pipe.setPipePluggable(Direction.UP, new com.peco2282.bcreborn.transport.pipe.pluggable.PlugPluggable());
    check(!engine.isPoweredTile(Direction.DOWN), "A plug keeps the power out");
    helper.succeed();
  }

  /** Original: a Wood power pipe never feeds a machine; it hands power only to other power pipes. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void woodPowerPipeDoesNotFeedMachines(GameTestHelper helper) {
    BlockPos enginePos = new BlockPos(0, 1, 1);
    helper.setBlock(enginePos, EnergyBlocks.CREATIVE_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.EAST));
    helper.setBlock(enginePos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    helper.setBlock(new BlockPos(2, 1, 1), FactoryBlocks.MINING_WELL.get().defaultBlockState());
    placePipe(helper, CENTER, PipeType.ENERGY, PipeMaterial.WOOD);
    var well = TestBlocks.be(helper, new BlockPos(2, 1, 1), com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity.class);
    helper.runAfterDelay(40, () -> {
      check(TestBlocks.req(well.getBattery()).getEnergyStored() == 0, "The wood pipe must not feed the Mining Well directly");
      helper.succeed();
    });
  }

  /** Original PipeTransportPower.step(): power a pipe could not send stays for the next tick. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 40)
  public void powerPipesKeepUnsentPower(GameTestHelper helper) {
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ENERGY, PipeMaterial.STONE);
    var module = TestBlocks.req(pipe.getEnergyTransportModule());
    check(module.receiveEnergy(Direction.WEST, 40) == 40, "The pipe takes 40 RF");
    helper.runAfterDelay(5, () -> {
      double kept = module.getInternalPower()[Direction.WEST.ordinal()];
      check(kept == 40, "Unsent power must be kept without loss, found " + kept);
      helper.succeed();
    });
  }

  /** Original PipeFluidsDiamond: filtered sides first, weighted by matching slots; unfiltered sides otherwise. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void diamondFluidPipeFollowsItsFilters(GameTestHelper helper) {
    helper.setBlock(new BlockPos(2, 1, 1), FactoryBlocks.TANK.get().defaultBlockState());
    helper.setBlock(new BlockPos(0, 1, 1), FactoryBlocks.TANK.get().defaultBlockState());
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.FLUID, PipeMaterial.DIAMOND);
    pipe.getFilter(Direction.WEST).setItem(0, new ItemStack(Items.WATER_BUCKET));
    var east = TestBlocks.req(helper.getBlockEntity(new BlockPos(2, 1, 1)))
      .getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).resolve().orElseThrow();
    var west = TestBlocks.req(helper.getBlockEntity(new BlockPos(0, 1, 1)))
      .getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).resolve().orElseThrow();
    helper.runAfterDelay(3, () -> {
      var tank = TestBlocks.req(pipe.getFluidTank());
      tank.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 500),
        net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
      helper.succeedWhen(() -> {
        helper.assertTrue(west.getFluidInTank(0).getAmount() == 500, "All the water goes to the filtered west side, west has "
          + west.getFluidInTank(0).getAmount());
        helper.assertTrue(east.getFluidInTank(0).isEmpty(), "Nothing goes to the unfiltered east side");
      });
    });
  }

  /** Original PipeTransportFluids: fluid cannot be pulled out of a pipe, and a side takes at most the flow rate. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void fluidPipesCannotBeDrainedOrFlooded(GameTestHelper helper) {
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.FLUID, PipeMaterial.COBBLESTONE);
    var handler = pipe.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).resolve().orElseThrow();
    var water = new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000);
    int filled = handler.fill(water, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
    check(filled == PipeMaterial.COBBLESTONE.getFluidTransferRate(), "One side takes the flow rate per tick, took " + filled);
    check(handler.drain(100, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE).isEmpty(),
      "Nothing can drain a pipe");
    helper.succeed();
  }

  /** Original PipeFluidsSandstone: joins every fluid pipe, never a tank, and takes fluid only from pipes. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 40)
  public void sandstoneFluidPipeOnlyJoinsPipes(GameTestHelper helper) {
    helper.setBlock(new BlockPos(0, 1, 1), FactoryBlocks.TANK.get().defaultBlockState());
    placePipe(helper, new BlockPos(2, 1, 1), PipeType.FLUID, PipeMaterial.GOLD);
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.FLUID, PipeMaterial.SANDSTONE);
    helper.runAfterDelay(3, () -> {
      check(!connected(helper, CENTER, Direction.WEST), "A sandstone fluid pipe does not connect to a tank");
      check(connected(helper, CENTER, Direction.EAST), "A sandstone fluid pipe connects to a gold fluid pipe");
      var fromTank = pipe.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).resolve().orElseThrow();
      check(fromTank.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 10),
        net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE) == 0, "It takes no fluid from a non-pipe side");
      helper.succeed();
    });
  }

  private static Gate attachGate(PipeBlockEntity pipe, Direction side) {
    Gate gate = new Gate(pipe.getPipe(), GateDefinition.GateMaterial.IRON, GateDefinition.GateLogic.AND, side);
    pipe.setPipePluggable(side, new GatePluggable(gate));
    return gate;
  }

  /** Original: a neighbouring pipe is no inventory or tank, so its gate triggers stay out of the OR. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 40)
  public void neighbourPipesAreNoInventoriesForTriggers(GameTestHelper helper) {
    placePipe(helper, new BlockPos(2, 1, 1), PipeType.ITEM, PipeMaterial.COBBLESTONE);
    placePipe(helper, new BlockPos(1, 1, 2), PipeType.FLUID, PipeMaterial.COBBLESTONE);
    PipeBlockEntity neighbourItem = TestBlocks.be(helper, new BlockPos(2, 1, 1), PipeBlockEntity.class);
    PipeBlockEntity neighbourFluid = TestBlocks.be(helper, new BlockPos(1, 1, 2), PipeBlockEntity.class);
    var provider = new DefaultTriggerProvider();
    check(provider.getExternalTriggers(Direction.EAST, neighbourItem).isEmpty(), "An item pipe offers no inventory triggers");
    check(provider.getExternalTriggers(Direction.SOUTH, neighbourFluid).isEmpty(), "A fluid pipe offers no tank triggers");
    check(!DefaultTriggerProvider.triggerEmptyInventory.isTriggerActive(neighbourItem, Direction.EAST, null, new com.peco2282.bcreborn.api.statements.IStatementParameter[3]),
      "Inventory Empty is not true because of a neighbouring pipe");
    helper.succeed();
  }

  /** Original TriggerPipeContents: fluid and power branches. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 40)
  public void pipeContentsTriggersWorkOnFluidAndPowerPipes(GameTestHelper helper) {
    PipeBlockEntity fluidPipe = placePipe(helper, CENTER, PipeType.FLUID, PipeMaterial.COBBLESTONE);
    Gate fluidGate = attachGate(fluidPipe, Direction.UP);
    var params = new com.peco2282.bcreborn.api.statements.IStatementParameter[3];
    var empty = TransportStatements.TRIGGER_PIPE_CONTENTS.get(PipeContents.empty).get();
    var fluids = TransportStatements.TRIGGER_PIPE_CONTENTS.get(PipeContents.containsFluids).get();
    check(empty.isTriggerActive(fluidGate, params) && !fluids.isTriggerActive(fluidGate, params), "An empty fluid pipe is Empty");
    TestBlocks.req(fluidPipe.getFluidTank()).fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 10),
      net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
    check(!empty.isTriggerActive(fluidGate, params) && fluids.isTriggerActive(fluidGate, params), "Water makes Fluid Traversing true");
    var lava = new com.peco2282.bcreborn.api.statements.StatementParameterItemStack(new ItemStack(Items.LAVA_BUCKET));
    check(!fluids.isTriggerActive(fluidGate, new com.peco2282.bcreborn.api.statements.IStatementParameter[]{lava, null, null}),
      "A lava parameter does not match water");

    PipeBlockEntity powerPipe = placePipe(helper, new BlockPos(1, 2, 1), PipeType.ENERGY, PipeMaterial.STONE);
    Gate powerGate = attachGate(powerPipe, Direction.UP);
    var requests = TransportStatements.TRIGGER_PIPE_CONTENTS.get(PipeContents.requestsEnergy).get();
    var powerEmpty = TransportStatements.TRIGGER_PIPE_CONTENTS.get(PipeContents.empty).get();
    check(powerEmpty.isTriggerActive(powerGate, params) && !requests.isTriggerActive(powerGate, params), "An idle power pipe is Empty");
    helper.succeed();
  }

  /** Original Gate.setAction: replacing a valve action reopens the pipe. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 40)
  public void removingAValveReopensThePipe(GameTestHelper helper) {
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.COBBLESTONE);
    Gate gate = attachGate(pipe, Direction.UP);
    var valve = TransportStatements.ACTION_VALVE.get(ActionValve.ValveState.CLOSED).get();
    gate.setAction(0, valve);
    ((com.peco2282.bcreborn.api.statements.IActionInternal) valve).actionActivate(gate, new com.peco2282.bcreborn.api.statements.IStatementParameter[3]);
    check(!pipe.isInputOpen(Direction.NORTH) && !pipe.isOutputOpen(Direction.NORTH), "The valve closes the pipe");
    gate.setAction(0, null);
    check(pipe.isInputOpen(Direction.NORTH) && pipe.isOutputOpen(Direction.NORTH), "Removing the valve reopens the pipe");
    helper.succeed();
  }

  /** Original TileEngineIron: a bucket in the slot fills the tanks and leaves the empty bucket; ice is accepted. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 40)
  public void ironEngineEmptiesBucketsFromItsSlot(GameTestHelper helper) {
    helper.setBlock(CENTER, EnergyBlocks.IRON_ENGINE.get().defaultBlockState());
    var engine = TestBlocks.be(helper, CENTER, com.peco2282.bcreborn.energy.block.entity.IronEngineBlockEntity.class);
    check(engine.canPlaceItem(0, new ItemStack(Items.WATER_BUCKET)) && engine.canPlaceItem(0, new ItemStack(Items.ICE))
      && !engine.canPlaceItem(0, new ItemStack(Items.COBBLESTONE)), "The slot takes coolant and fuel containers and solid coolants only");
    engine.setItem(0, new ItemStack(Items.WATER_BUCKET));
    helper.succeedWhen(() -> {
      helper.assertTrue(engine.getFluidInTank(com.peco2282.bcreborn.energy.block.entity.IronEngineBlockEntity.TANK_COOLANT).getAmount() == 1000,
        "The water bucket must fill the coolant tank");
      helper.assertTrue(engine.getItem(0).is(Items.BUCKET), "The empty bucket stays in the slot");
    });
  }

  /** Original TileTank.fill(): a column holds one fluid. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void tankColumnHoldsOneFluid(GameTestHelper helper) {
    helper.setBlock(CENTER, FactoryBlocks.TANK.get().defaultBlockState());
    helper.setBlock(CENTER.above(), FactoryBlocks.TANK.get().defaultBlockState());
    var bottom = TestBlocks.be(helper, CENTER, com.peco2282.bcreborn.factory.block.entity.TankBlockEntity.class);
    var top = TestBlocks.be(helper, CENTER.above(), com.peco2282.bcreborn.factory.block.entity.TankBlockEntity.class);
    var action = net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
    check(bottom.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), action) == 1000,
      "The column takes water");
    check(top.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 1000), action) == 0,
      "The column refuses lava on top of water");
    helper.succeed();
  }

  /** Original SchematicPipe: the contents are stripped, rotation turns the pipe's sides, and nothing throws. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void pipeSchematicStripsContentsAndRotates(GameTestHelper helper) {
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.IRON);
    pipe.setIronPipeOutput(Direction.EAST);
    pipe.injectItem(new ItemStack(Items.FLINT), Direction.WEST);
    var schematic = new com.peco2282.bcreborn.transport.schematics.SchematicPipe();
    schematic.state = helper.getBlockState(CENTER);
    BlockPos abs = helper.absolutePos(CENTER);
    var context = new com.peco2282.bcreborn.common.blueprint.BptContext(helper.getLevel(),
      new com.peco2282.bcreborn.common.Box(abs, abs), new com.peco2282.bcreborn.api.blueprints.MappingRegistry());
    schematic.initializeFromObjectAt(context, abs.getX(), abs.getY(), abs.getZ());
    check(!schematic.tileNBT.contains("TravelingItems"), "The items in flight are not copied into the blueprint");
    check(schematic.isAlreadyBuilt(context, abs.getX(), abs.getY(), abs.getZ()), "The same pipe counts as built");
    schematic.rotateLeft(context);
    check(Direction.from3DDataValue(schematic.tileNBT.getInt("IronPipeOutput")) == Direction.SOUTH,
      "Turning with the blueprint takes the Iron output from east to south");
    helper.succeed();
  }

  /** 1.20 Blocks.GRASS is the plant: the grass block is the dirt schematic, plants and the end portal are not. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void schematicMappingFollowsThe120Blocks(GameTestHelper helper) {
    var registry = com.peco2282.bcreborn.common.blueprint.SchematicRegistry.INSTANCE;
    check(registry.createSchematicBlock(Blocks.GRASS_BLOCK) instanceof com.peco2282.bcreborn.builders.schematics.SchematicDirt,
      "The grass block is built as dirt");
    check(registry.createSchematicBlock(Blocks.GRASS) instanceof com.peco2282.bcreborn.common.builder.schematics.SchematicIgnore,
      "The grass plant is ignored");
    check(!(registry.createSchematicBlock(Blocks.END_PORTAL_FRAME) instanceof com.peco2282.bcreborn.builders.schematics.SchematicPortal),
      "The end portal frame does not become a nether portal");
    helper.succeed();
  }

  /**
   * Hardness, explosion resistance and tool of the original blocks. The old {@code setResistance(10)} is 6 in the
   * units of today; a block without it resists as much as it is hard. Material.iron needs a pickaxe to drop.
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void blocksAreAsHardAsTheOriginals(GameTestHelper helper) {
    record Strength(Block block, float hardness, float resistance, boolean iron) {
    }
    var energy = List.of(com.peco2282.bcreborn.core.CoreBlocks.WOODEN_ENGINE, EnergyBlocks.STONE_ENGINE, EnergyBlocks.IRON_ENGINE,
      EnergyBlocks.CREATIVE_ENGINE);
    List<Strength> all = new java.util.ArrayList<>();
    for (var engine : energy) all.add(new Strength(engine.get(), 5F, 5F, true));
    for (var block : List.of(BuildersBlock.ARCHITECT, BuildersBlock.BUILDER, BuildersBlock.FILLER, BuildersBlock.BLUEPRINT_LIBRARY,
      com.peco2282.bcreborn.factory.FactoryBlocks.HOPPER, com.peco2282.bcreborn.factory.FactoryBlocks.FLOOD_GATE,
      com.peco2282.bcreborn.factory.FactoryBlocks.PUMP, com.peco2282.bcreborn.factory.FactoryBlocks.REFINERY,
      com.peco2282.bcreborn.robotics.RoboticsBlocks.REQUESTER, com.peco2282.bcreborn.robotics.RoboticsBlocks.ZONE_PLAN,
      com.peco2282.bcreborn.transport.TransportBlocks.FILTERED_BUFFER)) {
      all.add(new Strength(block.get(), 5F, 5F, true));
    }
    for (var block : List.of(com.peco2282.bcreborn.silicon.SiliconBlocks.LASER, com.peco2282.bcreborn.silicon.SiliconBlocks.PACKAGER,
      com.peco2282.bcreborn.silicon.SiliconBlocks.ASSEMBLY_TABLE, com.peco2282.bcreborn.silicon.SiliconBlocks.STAMPING_TABLE)) {
      all.add(new Strength(block.get(), 10F, 10F, true));
    }
    all.add(new Strength(BuildersBlock.QUARRY.get(), 10F, 6F, true));
    all.add(new Strength(com.peco2282.bcreborn.factory.FactoryBlocks.MINING_WELL.get(), 5F, 6F, false));
    all.add(new Strength(com.peco2282.bcreborn.factory.FactoryBlocks.AUTO_WORKBENCH.get(), 3F, 3F, false));
    all.add(new Strength(com.peco2282.bcreborn.factory.FactoryBlocks.TANK.get(), 0.5F, 0.5F, false));
    all.add(new Strength(com.peco2282.bcreborn.factory.FactoryBlocks.PLAIN_PIPE.get(), 0F, 0F, false));
    all.add(new Strength(BuildersBlock.FRAME.get(), 0.5F, 0.5F, false));

    for (Strength s : all) {
      Block block = s.block();
      BlockState state = block.defaultBlockState();
      float hardness = state.getDestroySpeed(helper.getLevel(), helper.absolutePos(CENTER));
      check(hardness == s.hardness(), block + " must have hardness " + s.hardness() + ", has " + hardness);
      check(block.getExplosionResistance() == s.resistance(), block + " must resist explosions with " + s.resistance() + ", has "
        + block.getExplosionResistance());
      check(state.requiresCorrectToolForDrops() == s.iron(), block + (s.iron() ? " must need" : " must not need") + " a tool to drop");
      check(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(state) || !s.iron(), "A pickaxe must harvest " + block);
    }
    helper.succeed();
  }

  /** Original {@code isSideSolid()} and {@code BlockEngineBase.addCollisionBoxesToList()}. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void onlyTheOriginalSidesAreSolid(GameTestHelper helper) {
    BlockPos pos = helper.absolutePos(CENTER);
    for (var block : List.of(BuildersBlock.ARCHITECT, BuildersBlock.BUILDER, BuildersBlock.FILLER, BuildersBlock.QUARRY,
      com.peco2282.bcreborn.silicon.SiliconBlocks.LASER)) {
      helper.setBlock(CENTER, block.get());
      for (Direction side : Direction.values()) {
        check(!helper.getBlockState(CENTER).isFaceSturdy(helper.getLevel(), pos, side), block.getId() + " must not be solid on " + side);
      }
    }
    for (Direction facing : Direction.values()) {
      BlockState engine = EnergyBlocks.CREATIVE_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, facing);
      check(engine.getCollisionShape(helper.getLevel(), pos).toAabbs().size() > 1, "An engine collides with its base and its trunk");
      for (Direction side : Direction.values()) {
        check(engine.isFaceSturdy(helper.getLevel(), pos, side) == (side == facing.getOpposite()),
          "An engine facing " + facing + " must only be solid behind its base, wrong on " + side);
      }
    }
    helper.setBlock(CENTER, com.peco2282.bcreborn.factory.FactoryBlocks.PUMP.get());
    check(helper.getBlockState(CENTER).isFaceSturdy(helper.getLevel(), pos, Direction.NORTH), "A pump is a solid block");
    helper.succeed();
  }

  private static com.peco2282.bcreborn.api.statements.IStatementParameter[] searching(ItemStack stack) {
    return new com.peco2282.bcreborn.api.statements.IStatementParameter[]{
      new com.peco2282.bcreborn.api.statements.StatementParameterItemStack(stack)};
  }

  /** Original {@code TriggerInventory} and {@code TriggerInventoryLevel}: only the slots that take the item count. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void inventoryTriggersOnlyCountSlotsThatTakeTheItem(GameTestHelper helper) {
    helper.setBlock(CENTER, TransportBlocks.FILTERED_BUFFER.get());
    var buffer = TestBlocks.be(helper, CENTER, com.peco2282.bcreborn.transport.block.entity.FilteredBufferBlockEntity.class);
    buffer.getFilters().setItem(0, new ItemStack(Items.COBBLESTONE));
    buffer.setItem(0, new ItemStack(Items.COBBLESTONE, 48));
    var cobble = searching(new ItemStack(Items.COBBLESTONE));
    check(DefaultTriggerProvider.triggerSpaceInventory.isTriggerActive(buffer, Direction.UP, null, cobble), "16 more cobblestone fit");
    check(!DefaultTriggerProvider.triggerSpaceInventory.isTriggerActive(buffer, Direction.UP, null, searching(new ItemStack(Items.DIRT))),
      "An empty slot whose filter refuses dirt is no space for dirt");
    check(!DefaultTriggerProvider.triggerInventoryBelow75.isTriggerActive(buffer, Direction.UP, null, cobble),
      "48 of 64 cobblestone in the only cobblestone slot are not below 75%");
    helper.succeed();
  }

  /** Original {@code canPutStackInSlot()}: a sided container is also asked whether the item may enter through the side. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void inventoryTriggersAskTheSideOfTheContainer(GameTestHelper helper) {
    helper.setBlock(CENTER, Blocks.SHULKER_BOX);
    var box = helper.getBlockEntity(CENTER);
    var shulker = searching(new ItemStack(Items.SHULKER_BOX));
    check(DefaultTriggerProvider.triggerSpaceInventory.isTriggerActive(box, Direction.UP, null, searching(new ItemStack(Items.DIRT))),
      "Dirt fits into an empty shulker box");
    check(!DefaultTriggerProvider.triggerSpaceInventory.isTriggerActive(box, Direction.UP, null, shulker),
      "A shulker box has no space for another one");
    check(!DefaultTriggerProvider.triggerInventoryBelow75.isTriggerActive(box, Direction.UP, null, shulker),
      "Slots that refuse the item do not count as empty ones");
    helper.succeed();
  }

  /** Original {@code StatementParameterItemStackExact.equals()}: the same item with another amount is equal. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void exactStackParametersCompareWithoutTheAmount(GameTestHelper helper) {
    var one = new com.peco2282.bcreborn.core.statements.StatementParameterItemStackExact();
    var many = new com.peco2282.bcreborn.core.statements.StatementParameterItemStackExact();
    var other = new com.peco2282.bcreborn.core.statements.StatementParameterItemStackExact();
    var click = new com.peco2282.bcreborn.api.statements.StatementMouseClick(0, false);
    one.onClick(null, null, new ItemStack(Items.COBBLESTONE), click);
    many.onClick(null, null, new ItemStack(Items.COBBLESTONE, 32), click);
    other.onClick(null, null, new ItemStack(Items.DIRT), click);
    check(one.equals(many) && !one.equals(other), "Only the item counts");
    helper.succeed();
  }

  /** Original {@code EntityThrowable(World, EntityLivingBase)}: a thrown Package flies where the player looks. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void thrownPackagesFlyAndBurst(GameTestHelper helper) {
    BlockPos wall = CENTER.south();
    helper.setBlock(wall, Blocks.STONE);
    ItemStack pack = new ItemStack(com.peco2282.bcreborn.silicon.SiliconItems.PACKAGE_ITEM.get());
    pack.getOrCreateTag().put("item4", new ItemStack(Items.COBBLESTONE).save(new CompoundTag()));
    Player player = helper.makeMockPlayer();
    BlockPos pos = helper.absolutePos(CENTER);
    player.moveTo(pos.getX() + 0.5, pos.getY() - 1.12, pos.getZ() + 0.1, 0, 0);
    var thrown = new com.peco2282.bcreborn.silicon.entity.PackageEntity(helper.getLevel(), player, pack);
    check(Math.abs(thrown.getDeltaMovement().length() - 1.5) < 0.1 && thrown.getDeltaMovement().z > 1.4,
      "It must fly at speed 1.5 along the look, got " + thrown.getDeltaMovement());
    helper.getLevel().addFreshEntity(thrown);
    helper.succeedWhen(() -> {
      check(thrown.isRemoved(), "It must burst at the wall");
      helper.assertItemEntityPresent(Items.COBBLESTONE, wall, 1.5);
    });
  }

  /** Original {@code BlockMarker.onBlockAdded()}: a marker without support (put by a command) drops at once. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void markersWithoutSupportDropWhenTheyArePut(GameTestHelper helper) {
    BlockPos high = CENTER.above();
    BlockState marker = com.peco2282.bcreborn.core.CoreBlocks.BLUE_MARKER.get().defaultBlockState()
      .setValue(com.peco2282.bcreborn.common.block.BuildCraftBlock.FACING, Direction.UP);
    helper.setBlock(high, marker);
    helper.assertBlockPresent(Blocks.AIR, high);
    helper.assertItemEntityPresent(com.peco2282.bcreborn.core.CoreBlocks.BLUE_MARKER.get().asItem(), high, 1.5);
    helper.setBlock(CENTER, Blocks.STONE);
    helper.setBlock(high, marker);
    helper.assertBlockPresent(com.peco2282.bcreborn.core.CoreBlocks.BLUE_MARKER.get(), high);
    helper.succeed();
  }

  /** Original {@code TriggerFluidContainer}: a searched fluid has space only where it can be filled in. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void fluidSpaceTriggerAsksForTheSearchedFluid(GameTestHelper helper) {
    helper.setBlock(CENTER, FactoryBlocks.TANK.get());
    var tank = helper.getBlockEntity(CENTER);
    var handler = tank.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).resolve().orElseThrow();
    handler.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 15500),
      net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
    var space = DefaultTriggerProvider.triggerSpaceFluid;
    check(space.isTriggerActive(tank, Direction.UP, null, searching(new ItemStack(Items.WATER_BUCKET))), "Half a bucket of water still fits");
    check(!space.isTriggerActive(tank, Direction.UP, null, searching(new ItemStack(Items.LAVA_BUCKET))), "Lava does not fit on water");
    helper.succeed();
  }

  /** Original {@code TileEngineIron.blockFluidHandlerTriggers()}. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void combustionEngineOffersNoTankTriggers(GameTestHelper helper) {
    helper.setBlock(CENTER, EnergyBlocks.IRON_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.UP));
    var triggers = new DefaultTriggerProvider().getExternalTriggers(Direction.NORTH, helper.getBlockEntity(CENTER));
    check(!triggers.contains(DefaultTriggerProvider.triggerSpaceFluid) && !triggers.contains(DefaultTriggerProvider.triggerFullFluid),
      "The combustion engine only offers its own fuel triggers");
    helper.succeed();
  }

  /** Original {@code Pipe.updateNeighbors()}: a gate powers the block beside the pipe strongly, and what is behind it follows. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void gateSignalReachesALampBehindABlock(GameTestHelper helper) {
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.COBBLESTONE);
    BlockPos lamp = CENTER.west().above();
    helper.setBlock(CENTER.west(), Blocks.STONE);
    helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
    Gate gate = attachGate(pipe, Direction.NORTH);
    gate.setTrigger(0, TransportStatements.TRIGGER_PIPE_CONTENTS.get(PipeContents.empty).get());
    gate.setAction(0, com.peco2282.bcreborn.core.statements.DefaultActionProvider.actionRedstone);
    helper.runAfterDelay(5, () -> {
      helper.assertBlockProperty(lamp, net.minecraft.world.level.block.RedstoneLampBlock.LIT, true);
      gate.setTrigger(0, TransportStatements.TRIGGER_PIPE_CONTENTS.get(PipeContents.containsItems).get());
      helper.runAfterDelay(10, () -> {
        helper.assertBlockProperty(lamp, net.minecraft.world.level.block.RedstoneLampBlock.LIT, false);
        helper.succeed();
      });
    });
  }

  /** Original {@code PipeFluidsDiamond.FilterInventory}: an item without a fluid does not make its side a filtered one. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void diamondFluidPipeIgnoresFiltersWithoutFluid(GameTestHelper helper) {
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.FLUID, PipeMaterial.DIAMOND);
    pipe.getFilter(Direction.EAST).setItem(0, new ItemStack(Items.STONE));
    pipe.getFilter(Direction.WEST).setItem(0, new ItemStack(Items.LAVA_BUCKET));
    var water = new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 10);
    var destinations = com.peco2282.bcreborn.transport.pipe.behaviour.impl.fluid.DiamondFluidPipeBehaviour.INSTANCE
      .findDestinations(pipe, water, List.of(Direction.EAST, Direction.WEST));
    check(destinations.keySet().equals(java.util.Set.of(Direction.EAST)), "Water may only go east, got " + destinations.keySet());
    helper.succeed();
  }

  /** Original {@code PipeItemsWood.shouldTick()}: beside an inventory with nothing to pull the wait is 8 ticks, without power. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 60)
  public void woodenPipeRestartsItsWaitAtAnEmptyChest(GameTestHelper helper) {
    helper.setBlock(CENTER.west(), Blocks.CHEST);
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.WOOD);
    int[] most = {0};
    helper.onEachTick(() -> most[0] = Math.max(most[0], pipe.getTicksSincePull()));
    helper.runAfterDelay(30, () -> {
      check(pipe.getExtractionSide() == Direction.WEST, "The pipe must pull from the chest");
      check(most[0] >= 7 && most[0] <= 9, "The wait must restart after 8 ticks, got " + most[0]);
      helper.succeed();
    });
  }

  /** Original {@code TileAdvancedCraftingTable.craftItem()}: what is left of the ingredients goes to an inventory beside the table. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void craftingTablePassesOnRemaindersWithoutRoom(GameTestHelper helper) {
    helper.setBlock(CENTER.east(), Blocks.CHEST);
    helper.setBlock(CENTER, com.peco2282.bcreborn.silicon.SiliconBlocks.ADVANCED_CRAFTING_TABLE.get());
    var table = TestBlocks.be(helper, CENTER, com.peco2282.bcreborn.silicon.block.entity.AdvancedCraftingTableBlockEntity.class);
    var cake = List.of(Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET, Items.SUGAR, Items.EGG, Items.SUGAR,
      Items.WHEAT, Items.WHEAT, Items.WHEAT);
    for (int i = 0; i < 9; i++) {
      table.setItem(24 + i, new ItemStack(cake.get(i)));
      table.setItem(i, new ItemStack(cake.get(i)));
    }
    for (int i = 16; i < 24; i++) table.setItem(i, new ItemStack(Items.DIRT, 64));
    table.receiveLaserEnergy(5000);
    helper.succeedWhen(() -> {
      check(table.getItem(15).is(Items.CAKE), "The cake must be made although the buckets have no room");
      check(TestBlocks.be(helper, CENTER.east(), ChestBlockEntity.class).countItem(Items.BUCKET) == 3, "The buckets go to the chest");
    });
  }

  /** Original {@code PipeTransportPower.updateEntity()}: what lies behind a closed valve is not asked for its demand. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void closedValveStopsThePowerQuery(GameTestHelper helper) {
    helper.setBlock(CENTER.east(), FactoryBlocks.MINING_WELL.get());
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ENERGY, PipeMaterial.STONE);
    var module = TestBlocks.req(pipe.getEnergyTransportModule());
    helper.runAfterDelay(5, () -> {
      check(module.isQueryingPower(), "The empty mining well must ask for power");
      pipe.setValve(Direction.EAST, true, false);
      helper.runAfterDelay(5, () -> {
        check(!module.isQueryingPower(), "With the output closed there is no demand");
        helper.succeed();
      });
    });
  }
}
