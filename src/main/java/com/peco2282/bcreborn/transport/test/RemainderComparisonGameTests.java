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
import com.peco2282.bcreborn.common.inventory.ItemHandlerContainer;
import com.peco2282.bcreborn.common.utils.Utils;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import com.peco2282.bcreborn.BCRebornBuilders;
import com.peco2282.bcreborn.api.blueprints.BlueprintDeployer;
import com.peco2282.bcreborn.api.statements.IStatementContainer;
import com.peco2282.bcreborn.api.statements.StatementMouseClick;
import com.peco2282.bcreborn.builders.block.entity.ArchitectBlockEntity;
import com.peco2282.bcreborn.common.Box;
import com.peco2282.bcreborn.common.block.BlockEntityBuffer;
import com.peco2282.bcreborn.common.blueprint.Blueprint;
import com.peco2282.bcreborn.common.blueprint.BlueprintReadConfiguration;
import com.peco2282.bcreborn.common.blueprint.Template;
import com.peco2282.bcreborn.core.statements.StatementParameterDirection;
import com.peco2282.bcreborn.energy.fluids.Tank;
import com.peco2282.bcreborn.energy.fluids.TankUtils;
import com.peco2282.bcreborn.transport.pipe.TravelingItem;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;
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
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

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

  /** Original pushFluidToConsumers(): the limit counts for all sides together. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void pumpsShareTheirLimitBetweenTheSides(GameTestHelper helper) {
    helper.setBlock(CENTER.east(), FactoryBlocks.TANK.get());
    helper.setBlock(CENTER.west(), FactoryBlocks.TANK.get());
    BlockPos abs = helper.absolutePos(CENTER);
    Tank tank = new Tank("pump", 10000);
    tank.fill(new FluidStack(Fluids.WATER, 10000), FluidAction.EXECUTE);
    TankUtils.pushFluidToConsumers(tank, 400, BlockEntityBuffer.makeBuffer(helper.getLevel(), abs.getX(), abs.getY(), abs.getZ(), false));
    check(tank.getFluidAmount() == 9600, "400 mB must leave the pump in one tick, " + (10000 - tank.getFluidAmount()) + " did");
    helper.succeed();
  }

  /** Original BuildCraftBuilders.preInit(): BlueprintDeployer.instance places a blueprint file at once. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void otherModsCanDeployBlueprints(GameTestHelper helper) {
    helper.setBlock(new BlockPos(0, 1, 0), Blocks.GOLD_BLOCK);
    BlockPos from = helper.absolutePos(new BlockPos(0, 1, 0));
    BlockPos to = helper.absolutePos(new BlockPos(2, 1, 2));
    Blueprint bpt = new Blueprint(1, 1, 1);
    helper.setBlock(new BlockPos(0, 2, 0), BuildersBlock.BUILDER.get());
    bpt.readFromWorld(bpt.getContext(helper.getLevel(), new Box(from, from)), TestBlocks.be(helper, new BlockPos(0, 2, 0), BuilderBlockEntity.class),
      from.getX(), from.getY(), from.getZ());
    try {
      var file = java.nio.file.Files.createTempFile("gametest", ".bpt").toFile();
      NbtIo.writeCompressed(bpt.getNBT(), file);
      TestBlocks.req(BlueprintDeployer.instance).deployBlueprint(helper.getLevel(), to.getX(), to.getY(), to.getZ(), Direction.EAST, file);
      java.nio.file.Files.delete(file.toPath());
    } catch (java.io.IOException e) {
      throw new RuntimeException(e);
    }
    helper.assertBlockPresent(Blocks.GOLD_BLOCK, new BlockPos(2, 1, 2));
    helper.succeed();
  }

  /** Original ItemStack.writeToNBT(): what another mod keeps in a capability of the item is saved too. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void travelingItemsKeepTheirCapabilities(GameTestHelper helper) {
    ResourceLocation id = BCRebornTransport.location("gametest_cap");
    var capability = ForgeCapabilities.ENERGY;
    java.util.function.Consumer<AttachCapabilitiesEvent<ItemStack>> listener = event -> {
      if (!event.getObject().is(Items.BARRIER)) return;
      EnergyStorage storage = new EnergyStorage(1000);
      event.addCapability(id, new ICapabilitySerializable<Tag>() {
        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
          return capability.orEmpty(cap, LazyOptional.of(() -> storage));
        }

        @Override
        public Tag serializeNBT() {
          return storage.serializeNBT();
        }

        @Override
        public void deserializeNBT(Tag tag) {
          storage.deserializeNBT(tag);
        }
      });
    };
    MinecraftForge.EVENT_BUS.addGenericListener(ItemStack.class, listener);
    try {
      ItemStack stack = new ItemStack(Items.BARRIER);
      stack.getCapability(capability).ifPresent(energy -> energy.receiveEnergy(700, false));
      TravelingItem loaded = TravelingItem.load(new TravelingItem(stack, Direction.WEST).save());
      int energy = loaded.getStack().getCapability(capability).map(IEnergyStorage::getEnergyStored).orElse(-1);
      check(energy == 700, "The item must keep its 700 RF, has " + energy);
    } finally {
      MinecraftForge.EVENT_BUS.unregister(listener);
    }
    helper.succeed();
  }

  /** Original StatementParameterDirection.onClick(): from no direction, left goes up from UP, right down from SOUTH's side. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void directionParametersStartLikeTheOriginal(GameTestHelper helper) {
    PipeBlockEntity pipe = pipe(helper, CENTER, PipeType.ITEM, PipeMaterial.STONE);
    IStatementContainer source = () -> pipe;
    StatementParameterDirection alone = new StatementParameterDirection();
    alone.onClick(source, null, ItemStack.EMPTY, new StatementMouseClick(0, false));
    check(alone.direction == null, "A pipe without connections has no direction, got " + alone.direction);
    helper.setBlock(CENTER.above(), Blocks.CHEST);
    helper.setBlock(CENTER.below(), Blocks.CHEST);
    helper.setBlock(CENTER.east(), Blocks.CHEST);
    StatementParameterDirection left = new StatementParameterDirection();
    left.onClick(source, null, ItemStack.EMPTY, new StatementMouseClick(0, false));
    check(left.direction == Direction.UP, "Left starts at the top, got " + left.direction);
    StatementParameterDirection right = new StatementParameterDirection();
    right.onClick(source, null, ItemStack.EMPTY, new StatementMouseClick(1, false));
    check(right.direction == Direction.EAST, "Right starts at the last side, got " + right.direction);
    helper.succeed();
  }

  /** An entry that does not fit into one packet stays in the library instead of breaking the world tick. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void librariesKeepEntriesThatAreTooLarge(GameTestHelper helper) {
    helper.setBlock(CENTER, BuildersBlock.BLUEPRINT_LIBRARY.get());
    BlueprintLibraryBlockEntity library = TestBlocks.be(helper, CENTER, BlueprintLibraryBlockEntity.class);
    BlockPos abs = helper.absolutePos(CENTER.above());
    Template template = new Template(1, 1, 1);
    template.readFromWorld(template.getContext(helper.getLevel(), new Box(abs, abs)), library, abs.getX(), abs.getY(), abs.getZ());
    template.id.name = "gametest_large";
    template.author = "GameTest";
    CompoundTag nbt = template.getNBT();
    byte[] noise = new byte[1_100_000];
    new java.util.Random(1).nextBytes(noise);
    nbt.putByteArray("noise", noise);
    BCRebornBuilders.getServerDB().add(template.id, nbt);
    library.setItem(0, template.getStack());
    check(library.progressIn == 1, "The template must be readable");
    helper.runAfterDelay(120, () -> {
      check(!library.getItem(0).isEmpty() && library.getItem(1).isEmpty() && library.progressIn == 0, "The item must stay in its slot");
      helper.succeed();
    });
  }

  /** Original: name and settings of the Architect Table are saved. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void architectsSaveTheirNameAndSettings(GameTestHelper helper) {
    helper.setBlock(CENTER, BuildersBlock.ARCHITECT.get());
    ArchitectBlockEntity architect = TestBlocks.be(helper, CENTER, ArchitectBlockEntity.class);
    architect.setName("my house");
    BlueprintReadConfiguration config = new BlueprintReadConfiguration();
    config.rotate = !config.rotate;
    architect.setReadConfiguration(config);
    ArchitectBlockEntity loaded = new ArchitectBlockEntity(architect.getBlockPos(), architect.getBlockState());
    loaded.load(architect.saveWithoutMetadata());
    check(loaded.name.equals("my house"), "The name is lost: " + loaded.name);
    check(loaded.readConfiguration.rotate == config.rotate, "The settings are lost");
    helper.succeed();
  }

  /** Original handleRightClick(): a container with fluid fills the tank and never takes fluid out of it. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void filledContainersNeverDrainATank(GameTestHelper helper) {
    ResourceLocation id = BCRebornTransport.location("gametest_fluid");
    java.util.function.Consumer<AttachCapabilitiesEvent<ItemStack>> listener = event -> {
      if (event.getObject().is(Items.BARRIER)) event.addCapability(id, new FluidHandlerItemStack(event.getObject(), 2000));
    };
    MinecraftForge.EVENT_BUS.addGenericListener(ItemStack.class, listener);
    try {
      ItemStack held = new ItemStack(Items.BARRIER);
      held.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).ifPresent(f -> f.fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE));
      var player = helper.makeMockPlayer();
      player.setItemInHand(InteractionHand.MAIN_HAND, held);
      Tank tank = new Tank("test", 1000);
      tank.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE);
      check(!TankUtils.handleRightClick(tank, Direction.UP, player, true, false), "A full tank takes nothing");
      check(tank.getFluidAmount() == 1000, "The container must not drain the tank, left: " + tank.getFluidAmount());
      tank.drain(800, FluidAction.EXECUTE);
      check(TankUtils.handleRightClick(tank, Direction.UP, player, true, false), "A tank with room is filled");
      check(tank.getFluidAmount() == 700, "The 500 mB of the container must arrive, now: " + tank.getFluidAmount());
    } finally {
      MinecraftForge.EVENT_BUS.unregister(listener);
    }
    helper.succeed();
  }

  /** Machines and robots use a storage block that only has the Forge item capability. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void machinesFillInventoriesWithOnlyACapability(GameTestHelper helper) {
    ResourceLocation id = BCRebornTransport.location("gametest_storage");
    BlockPos at = helper.absolutePos(CENTER.east());
    ItemStackHandler storage = new ItemStackHandler(2);
    java.util.function.Consumer<AttachCapabilitiesEvent<BlockEntity>> listener = event -> {
      if (!event.getObject().getBlockPos().equals(at)) return;
      event.addCapability(id, new ICapabilityProvider() {
        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
          return ForgeCapabilities.ITEM_HANDLER.orEmpty(cap, LazyOptional.of(() -> storage));
        }
      });
    };
    MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, listener);
    try {
      helper.setBlock(CENTER.east(), Blocks.BELL);
      int added = Utils.addToRandomInventoryAround(helper.getLevel(), helper.absolutePos(CENTER), new ItemStack(Items.COBBLESTONE, 64));
      check(added == 64 && storage.getStackInSlot(0).getCount() == 64, "The storage must take the stack, took " + added);
      added = Utils.addToRandomInventoryAround(helper.getLevel(), helper.absolutePos(CENTER), new ItemStack(Items.DIRT, 10));
      check(added == 10, "The second slot must take the dirt");
      added = Utils.addToRandomInventoryAround(helper.getLevel(), helper.absolutePos(CENTER), new ItemStack(Items.SAND));
      check(added == 0, "A full storage takes nothing");
      // A wooden pipe of a robot station takes items out the same way.
      net.minecraft.world.Container container = TestBlocks.req(ItemHandlerContainer.find(helper.getLevel().getBlockEntity(at), Direction.WEST));
      check(container.removeItem(1, 4).getCount() == 4 && storage.getStackInSlot(1).getCount() == 6, "Four dirt must come out");
      // A pipe is filled as a pipe, never as a storage.
      check(ItemHandlerContainer.find(pipe(helper, CENTER.above(), PipeType.ITEM, PipeMaterial.STONE), Direction.DOWN) == null, "A pipe is no storage");
    } finally {
      MinecraftForge.EVENT_BUS.unregister(listener);
    }
    helper.succeed();
  }
}
