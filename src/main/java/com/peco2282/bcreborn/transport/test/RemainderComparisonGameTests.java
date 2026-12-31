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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import com.peco2282.bcreborn.api.lists.ListMatchHandler;
import com.peco2282.bcreborn.api.robots.RobotManager;
import com.peco2282.bcreborn.builders.BuildersBlock;
import com.peco2282.bcreborn.builders.block.entity.BlueprintLibraryBlockEntity;
import com.peco2282.bcreborn.builders.block.ConstructionMarkerBlock;
import com.peco2282.bcreborn.builders.block.entity.BuilderBlockEntity;
import com.peco2282.bcreborn.builders.block.entity.ConstructionMarkerBlockEntity;
import com.peco2282.bcreborn.builders.menu.BuilderMenu;
import com.peco2282.bcreborn.core.list.ListMatchHandlerOreDictionary;
import com.peco2282.bcreborn.core.statements.TriggerEnergy;
import com.peco2282.bcreborn.factory.FactoryBlocks;
import com.peco2282.bcreborn.factory.block.entity.TankBlockEntity;
import com.peco2282.bcreborn.robotics.RoboticsRedstoneRobots;
import com.peco2282.bcreborn.robotics.ai.AIRobotShutdown;
import com.peco2282.bcreborn.robotics.entity.RobotEntity;
import com.peco2282.bcreborn.robotics.station.DockingStationPipe;
import com.peco2282.bcreborn.robotics.station.RobotStationPluggable;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.pipe.behaviour.FluidPipeBehaviour;
import com.peco2282.bcreborn.transport.pipe.behaviour.impl.WoodPipeLogic;
import com.peco2282.bcreborn.transport.pipe.extraction.FluidExtractionBattery;
import com.peco2282.bcreborn.transport.pipe.transport.FluidTransportModule;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;

/** Differences to the original found by comparing the remaining classes (2026-12-31). */
@GameTestHolder(BCRebornTransport.MODID)
public class RemainderComparisonGameTests {
  private static final BlockPos CENTER = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("false, _ -> fail")
  private static void check(boolean condition, String message) {
    if (!condition) throw new GameTestAssertException(message);
  }

  private static PipeBlockEntity pipe(GameTestHelper helper, BlockPos pos, PipeType type, PipeMaterial material) {
    BlockState state = TransportBlocks.get(type, material).get().defaultBlockState();
    helper.setBlock(pos, Block.updateFromNeighbourShapes(state, helper.getLevel(), helper.absolutePos(pos)));
    return TestBlocks.be(helper, pos, PipeBlockEntity.class);
  }

  /** Original moveFromCenter(): the flow rate is the limit of each output, not of all together. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void fluidOutputsEachCarryTheFlowRate(GameTestHelper helper) {
    helper.setBlock(CENTER.east(), FactoryBlocks.TANK.get());
    helper.setBlock(CENTER.west(), FactoryBlocks.TANK.get());
    PipeBlockEntity pipe = pipe(helper, CENTER, PipeType.FLUID, PipeMaterial.COBBLESTONE);
    int rate = PipeMaterial.COBBLESTONE.getFluidTransferRate();
    TestBlocks.req(pipe.getFluidTank()).setFluid(new FluidStack(Fluids.WATER, 10 * rate));
    TestBlocks.req(pipe.getFluidTransportModule()).tick(helper.getLevel(), pipe.getBlockPos());
    for (Direction side : new Direction[]{Direction.EAST, Direction.WEST}) {
      int got = TestBlocks.be(helper, CENTER.relative(side), TankBlockEntity.class).getCapability(ForgeCapabilities.FLUID_HANDLER)
        .map(tank -> tank.getFluidInTank(0).getAmount()).orElse(0);
      check(got == rate, side + " must get " + rate + " mB in one tick, got " + got);
    }
    helper.succeed();
  }

  /** Original computeTTLs(): an input stays one for a while after the pipe ran empty. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void emptyFluidPipesRememberTheirInputs(GameTestHelper helper) {
    helper.setBlock(CENTER.east(), FactoryBlocks.TANK.get());
    PipeBlockEntity pipe = pipe(helper, CENTER, PipeType.FLUID, PipeMaterial.COBBLESTONE);
    FluidTransportModule module = TestBlocks.req(pipe.getFluidTransportModule());
    module.onFluidFilled(Direction.EAST);
    for (int i = 0; i < 5; i++) module.tick(helper.getLevel(), pipe.getBlockPos());
    check(module.getTransferState(Direction.EAST) == FluidTransportModule.TransferState.Input, "The input must stay one");
    for (int i = 0; i < 70; i++) module.tick(helper.getLevel(), pipe.getBlockPos());
    check(module.getTransferState(Direction.EAST) != FluidTransportModule.TransferState.Input, "It ends after its time");
    helper.succeed();
  }

  /** Original PipeFluidsWood.receiveEnergy(): without a tank to pull from no energy is taken. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void woodenFluidPipesTakeNoPowerForNothing(GameTestHelper helper) {
    PipeBlockEntity pipe = pipe(helper, CENTER, PipeType.FLUID, PipeMaterial.WOOD);
    var energy = pipe.getCapability(ForgeCapabilities.ENERGY, Direction.UP).orElseThrow(IllegalStateException::new);
    check(energy.receiveEnergy(100, false) == 0, "Nothing to pull from, so no energy is taken");
    helper.setBlock(CENTER.east(), FactoryBlocks.TANK.get());
    WoodPipeLogic.switchSourceIfNeeded(pipe);
    check(energy.receiveEnergy(100, false) == FluidExtractionBattery.maxLiquid() / FluidExtractionBattery.mbPerRf(), "With a tank it is filled");
    helper.succeed();
  }

  /** Original PipeLogicWood: without a source no side is the source. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void woodenFluidPipesWithoutSourceOutputEverywhere(GameTestHelper helper) {
    PipeBlockEntity pipe = pipe(helper, CENTER, PipeType.FLUID, PipeMaterial.WOOD);
    FluidPipeBehaviour behaviour = (FluidPipeBehaviour) pipe.getBehaviour();
    for (Direction side : Direction.values()) check(behaviour.canOutputFluid(pipe, side), side + " must be open");
    helper.setBlock(CENTER.below(), FactoryBlocks.TANK.get());
    check(!behaviour.canOutputFluid(pipe, Direction.DOWN), "The tank below is the source");
    check(helper.getBlockState(CENTER).getValue(PipeBlock.EXTRACTION_SIDE) == 0, "Its arm is solid");
    helper.setBlock(CENTER.below(), Blocks.AIR);
    check(behaviour.canOutputFluid(pipe, Direction.DOWN), "Without the tank the side is open again");
    check(helper.getBlockState(CENTER).getValue(PipeBlock.EXTRACTION_SIDE) == PipeBlock.EXTRACTION_SIDE_NONE, "And no arm is solid");
    helper.succeed();
  }

  /** Original TriggerEnergy.isTriggeringPipe(): a wooden kinesis pipe reports its own battery. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void energyTriggersReadTheWoodenPipe(GameTestHelper helper) {
    PipeBlockEntity wood = pipe(helper, CENTER, PipeType.ENERGY, PipeMaterial.WOOD);
    PipeBlockEntity stone = pipe(helper, CENTER.above(), PipeType.ENERGY, PipeMaterial.STONE);
    check(TriggerEnergy.isTriggeringPipe(wood), "A wooden kinesis pipe stores energy");
    check(!TriggerEnergy.isTriggeringPipe(stone), "A stone one does not");
    var module = TestBlocks.req(wood.getEnergyTransportModule());
    check(module.isSourceLevel(false) && !module.isSourceLevel(true), "An empty battery is low");
    helper.succeed();
  }

  /** Original requestEnergy(): what a side asks for is not cut to what the pipe carries. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void powerDemandIsNotCut(GameTestHelper helper) {
    PipeBlockEntity cobble = pipe(helper, CENTER, PipeType.ENERGY, PipeMaterial.COBBLESTONE);
    pipe(helper, CENTER.east(), PipeType.ENERGY, PipeMaterial.DIAMOND);
    var module = TestBlocks.req(cobble.getEnergyTransportModule());
    module.requestEnergy(Direction.EAST, 2560);
    check(module.nextPowerQuery[Direction.EAST.get3DDataValue()] == 2560, "Asked for " + module.nextPowerQuery[Direction.EAST.get3DDataValue()]);
    helper.succeed();
  }

  /** Original canConnectRedstone(): item and fluid Iron pipes and Daizuli pipes. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void dustConnectsToTheRightPipes(GameTestHelper helper) {
    for (PipeType type : new PipeType[]{PipeType.ITEM, PipeType.FLUID, PipeType.ENERGY}) {
      pipe(helper, CENTER, type, PipeMaterial.IRON);
      check(helper.getBlockState(CENTER).canRedstoneConnectTo(helper.getLevel(), helper.absolutePos(CENTER), Direction.NORTH) == (type != PipeType.ENERGY),
        "Iron " + type);
      helper.setBlock(CENTER, Blocks.AIR);
    }
    pipe(helper, CENTER, PipeType.ITEM, PipeMaterial.DAIZULI);
    check(helper.getBlockState(CENTER).canRedstoneConnectTo(helper.getLevel(), helper.absolutePos(CENTER), Direction.NORTH), "Daizuli");
    helper.succeed();
  }

  /** Original CLASS: a shared ore name such as ingotIron, not a group of materials. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void listsWithTypeAndMaterialAreStrict(GameTestHelper helper) {
    var handler = new ListMatchHandlerOreDictionary();
    var type = ListMatchHandler.Type.CLASS;
    ItemStack iron = new ItemStack(Items.IRON_INGOT);
    check(handler.matches(type, iron, new ItemStack(Items.IRON_INGOT), false), "Iron matches iron");
    check(!handler.matches(type, iron, new ItemStack(Items.GOLD_INGOT), false), "Iron must not match gold");
    check(!handler.matches(type, iron, new ItemStack(Items.DIAMOND), false), "Iron must not match diamonds");
    check(handler.matches(type, new ItemStack(Items.STONE), new ItemStack(Items.STONE), false), "Stone matches itself");
    helper.succeed();
  }

  /** Original DockingStationPipe: Emerald and Emzuli pipes are wooden pipes. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void stationsOnEmeraldPipesProvideItems(GameTestHelper helper) {
    for (PipeMaterial material : new PipeMaterial[]{PipeMaterial.WOOD, PipeMaterial.EMERALD, PipeMaterial.EMZULI}) {
      helper.setBlock(CENTER.east(), Blocks.CHEST);
      PipeBlockEntity pipe = pipe(helper, CENTER, PipeType.ITEM, material);
      WoodPipeLogic.switchSourceIfNeeded(pipe);
      pipe.setPipePluggable(Direction.UP, new RobotStationPluggable());
      var station = RobotManager.serverRegistry(helper.getLevel()).getStation(pipe.getBlockPos(), Direction.UP);
      check(station instanceof DockingStationPipe s && s.getItemInput() != null, "A station on " + material + " must reach the chest");
      helper.setBlock(CENTER, Blocks.AIR);
    }
    helper.succeed();
  }

  /** Original EntityRobot.writeEntityToNBT(): a robot that is shut down keeps its program. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void shutDownRobotsKeepTheirBoard(GameTestHelper helper) {
    RobotEntity robot = new RobotEntity(helper.getLevel(), RoboticsRedstoneRobots.ROBOT_MINER.get());
    robot.mainAI.startDelegateAI(new AIRobotShutdown(robot));
    CompoundTag saved = robot.saveWithoutId(new CompoundTag());
    RobotEntity loaded = new RobotEntity(helper.getLevel(), RoboticsRedstoneRobots.EMPTY.get());
    loaded.load(saved);
    check(loaded.getBoard().getNBTHandler() == RoboticsRedstoneRobots.ROBOT_MINER.get(), "It came back as " + loaded.getBoard().getNBTHandler().getID());
    helper.succeed();
  }

  /** Original PipePluggable data: the client learns whether a station is linked. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void stationsSendTheirState(GameTestHelper helper) {
    PipeBlockEntity pipe = pipe(helper, CENTER, PipeType.ITEM, PipeMaterial.STONE);
    RobotStationPluggable pluggable = new RobotStationPluggable();
    pipe.setPipePluggable(Direction.UP, pluggable);
    RobotEntity robot = new RobotEntity(helper.getLevel(), RoboticsRedstoneRobots.ROBOT_CARRIER.get());
    var registry = RobotManager.serverRegistry(helper.getLevel());
    registry.registerRobot(robot);
    check(TestBlocks.req(pluggable.getStation()).takeAsMain(robot), "The station is free");
    pluggable.update(pipe, Direction.UP);
    var state = pluggable.getRenderState();
    registry.killRobot(robot);
    CompoundTag tag = new CompoundTag();
    pluggable.writeTag(tag);
    RobotStationPluggable client = new RobotStationPluggable();
    client.readTag(tag);
    check(client.getRenderState() == state && client.getRenderState() != new RobotStationPluggable().getRenderState(),
      "The client must see " + state + ", sees " + client.getRenderState());
    helper.succeed();
  }

  /** Original iterateBpt(): an item that is no blueprint leaves slot 0, and a builder without a blueprint is done. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void buildersHandBackOtherItems(GameTestHelper helper) {
    helper.setBlock(CENTER, BuildersBlock.BUILDER.get());
    BuilderBlockEntity builder = TestBlocks.be(helper, CENTER, BuilderBlockEntity.class);
    BuilderMenu menu = new BuilderMenu(1, helper.makeMockPlayer().getInventory(), builder);
    check(menu.getSlot(0).container == builder && menu.getSlot(1).container == builder, "The slots must mark the builder changed");
    menu.getSlot(0).set(new ItemStack(Items.COBBLESTONE, 5));
    CompoundTag tag = builder.saveWithoutMetadata();
    tag.putBoolean("done", false);
    builder.load(tag);
    check(builder.hasWork(), "The builder was at work");
    helper.runAfterDelay(5, () -> {
      check(builder.getItem(0).isEmpty() && builder.getItem(1).getCount() == 5, "The cobblestone must move to the materials");
      check(!builder.hasWork(), "Without a blueprint there is no work");
      helper.succeed();
    });
  }

  /** Original inv.addListener(this): blocks a machine uses are saved as used. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void usedMaterialsAreSaved(GameTestHelper helper) {
    for (Block block : new Block[]{BuildersBlock.BUILDER.get(), BuildersBlock.FILLER.get()}) {
      helper.setBlock(CENTER, block);
      var machine = (net.minecraft.world.Container) TestBlocks.be(helper, CENTER, net.minecraft.world.level.block.entity.BlockEntity.class);
      machine.setItem(3, new ItemStack(Items.COBBLESTONE, 5));
      var chunk = helper.getLevel().getChunkAt(helper.absolutePos(CENTER));
      chunk.setUnsaved(false);
      machine.removeItem(3, 1);
      check(chunk.isUnsaved(), block + " must save that a block was used");
      helper.setBlock(CENTER, Blocks.AIR);
    }
    helper.succeed();
  }

  /** Original TileBlueprintLibrary: the selection belongs to the player and is not saved. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void libraryDoesNotSaveTheSelection(GameTestHelper helper) {
    helper.setBlock(CENTER, BuildersBlock.BLUEPRINT_LIBRARY.get());
    BlueprintLibraryBlockEntity library = TestBlocks.be(helper, CENTER, BlueprintLibraryBlockEntity.class);
    CompoundTag other = library.saveWithoutMetadata();
    library.setSelectedBlueprint(3);
    library.load(other);
    check(library.getSelectedBlueprint() == 3, "A sync must not change the selection of this player");
    helper.succeed();
  }

  /** Original description packet: the marker's direction laser is sent to players who come later. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void markersSendTheirLaser(GameTestHelper helper) {
    helper.setBlock(CENTER.below(), Blocks.STONE);
    helper.setBlock(CENTER, BuildersBlock.CONSTRUCTION_MARKER.get().defaultBlockState().setValue(ConstructionMarkerBlock.FACING, Direction.UP));
    ConstructionMarkerBlockEntity marker = TestBlocks.be(helper, CENTER, ConstructionMarkerBlockEntity.class);
    marker.setDirection(Direction.EAST);
    helper.runAfterDelay(3, () -> {
      check(marker.laser != null, "The marker has a laser");
      ConstructionMarkerBlockEntity client = new ConstructionMarkerBlockEntity(marker.getBlockPos(), marker.getBlockState());
      client.handleUpdateTag(marker.getUpdateTag());
      check(client.laser != null, "The client must get it with the chunk");
      helper.succeed();
    });
  }
}
