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
import com.peco2282.bcreborn.builders.BuildersBlock;
import com.peco2282.bcreborn.common.utils.BlockUtils;
import com.peco2282.bcreborn.core.CoreConfig;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import com.peco2282.bcreborn.transport.pipe.TravelingItem;
import com.peco2282.bcreborn.transport.pipe.behaviour.ItemPipeBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** Behaviour and values of the original 7.1.x (docs/original-comparison.md P2). */
@GameTestHolder(BCRebornTransport.MODID)
public class OriginalBehaviourGameTests {
  private static final BlockPos CENTER = new BlockPos(1, 1, 1);

  private static void check(boolean condition, String message) {
    if (!condition) throw new GameTestAssertException(message);
  }

  private static PipeBlockEntity placePipe(GameTestHelper helper, BlockPos pos, PipeType type, PipeMaterial material) {
    BlockState state = TransportBlocks.get(type, material).get().defaultBlockState();
    helper.setBlock(pos, Block.updateFromNeighbourShapes(state, helper.getLevel(), helper.absolutePos(pos)));
    return TestBlocks.be(helper, pos, PipeBlockEntity.class);
  }

  /** Original BlockUtils.computeBlockBreakEnergy: BREAK_ENERGY * multiplier * (hardness + 1) * 2. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void blockBreakEnergyFollowsTheOriginalFormula(GameTestHelper helper) {
    helper.setBlock(CENTER, Blocks.STONE.defaultBlockState());
    double mult = CoreConfig.getMiningUsageMultiplier();
    int stone = BlockUtils.computeBlockBreakEnergy(helper.getLevel(), helper.absolutePos(CENTER));
    check(stone == (int) Math.floor(160 * mult * (1.5 + 1) * 2), "Stone costs 800 RF at multiplier 1, got " + stone);
    helper.setBlock(CENTER, Blocks.TORCH.defaultBlockState());
    int torch = BlockUtils.computeBlockBreakEnergy(helper.getLevel(), helper.absolutePos(CENTER));
    check(torch > 0, "A hardness-0 block is not free, got " + torch);
    helper.succeed();
  }

  /** Original TileAbstractBuilder: RFBattery(30720, 1000, 0); TileQuarry.hasWork(). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void builderBatteriesAndQuarryWork(GameTestHelper helper) {
    for (Block block : new Block[]{BuildersBlock.BUILDER.get(), BuildersBlock.FILLER.get()}) {
      helper.setBlock(CENTER, block.defaultBlockState());
      var machine = TestBlocks.be(helper, CENTER, com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity.class);
      var battery = TestBlocks.req(machine.getBattery());
      check(battery.getMaxEnergyStored() == 30720, block + " holds 30720 RF, holds " + battery.getMaxEnergyStored());
      battery.receiveEnergy(1000, false);
      check(battery.extractEnergy(1000, false) == 0, block + ": nothing can be pulled out");
    }
    helper.setBlock(CENTER, BuildersBlock.QUARRY.get().defaultBlockState());
    check(TestBlocks.be(helper, CENTER, com.peco2282.bcreborn.api.tiles.IHasWork.class).hasWork(), "A new Quarry has work");
    helper.succeed();
  }

  /** Original AdjustSpeed handlers: Quartz, Lapis and Daizuli slow down by 0.0025, Sandstone by the default 0.01. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void itemPipeSlowdowns(GameTestHelper helper) {
    record Case(PipeMaterial material, float expected) {
    }
    for (Case c : List.of(new Case(PipeMaterial.QUARTZ, 0.0975f), new Case(PipeMaterial.LAPIS, 0.0975f),
      new Case(PipeMaterial.DAIZULI, 0.0975f), new Case(PipeMaterial.SANDSTONE, 0.09f))) {
      PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, c.material());
      TravelingItem item = new TravelingItem(new ItemStack(Items.FLINT), Direction.WEST, 0.1f);
      ((ItemPipeBehaviour) pipe.getBehaviour()).adjustSpeed(pipe, item);
      check(Math.abs(item.getSpeed() - c.expected()) < 1e-5, c.material() + ": 0.1 must become " + c.expected() + ", got " + item.getSpeed());
    }
    helper.succeed();
  }

  /** Original PipeItemsDiamond: a clean filter matches a damaged tool (damage and NBT are ignored). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void diamondFilterIgnoresDamage(GameTestHelper helper) {
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.DIAMOND);
    pipe.getFilter(Direction.EAST).setItem(0, new ItemStack(Items.IRON_PICKAXE));
    ItemStack damaged = new ItemStack(Items.IRON_PICKAXE);
    damaged.setDamageValue(100);
    List<Direction> destinations = new ArrayList<>(List.of(Direction.EAST, Direction.WEST));
    ((ItemPipeBehaviour) pipe.getBehaviour()).filterDestinations(pipe, new TravelingItem(damaged, Direction.NORTH), destinations);
    check(destinations.equals(List.of(Direction.EAST)), "The damaged pickaxe goes to the pickaxe side, got " + destinations);
    List<Direction> others = new ArrayList<>(List.of(Direction.EAST, Direction.WEST));
    ((ItemPipeBehaviour) pipe.getBehaviour()).filterDestinations(pipe, new TravelingItem(new ItemStack(Items.DIRT), Direction.NORTH), others);
    check(others.equals(List.of(Direction.WEST)), "Unmatched items avoid filtered sides, got " + others);
    helper.succeed();
  }

  /** Original PipeItemsIron: only the output is open; a full output means the item is dropped, not shuttled. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void ironPipeDropsItemsWhenTheOutputIsFull(GameTestHelper helper) {
    BlockPos abs = helper.absolutePos(CENTER);
    helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1.5)).forEach(ItemEntity::discard);
    helper.setBlock(CENTER.east(), Blocks.CHEST.defaultBlockState());
    var chest = TestBlocks.be(helper, CENTER.east(), net.minecraft.world.level.block.entity.ChestBlockEntity.class);
    for (int i = 0; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.DIRT, 64));
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.IRON);
    pipe.setIronPipeOutput(Direction.EAST);
    pipe.injectItem(new ItemStack(Items.FLINT), Direction.WEST);
    helper.succeedWhen(() -> {
      helper.assertTrue(pipe.getTravelingItems().isEmpty(), "The item must not stay in the pipe");
      helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1.5)).stream()
        .anyMatch(e -> e.getItem().is(Items.FLINT)), "The item must be dropped");
    });
  }

  /** Original TileEngineBase: energy only on the output face, nothing to pull out; engines pass power forward. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void enginesShowEnergyOnTheirOutputFaceAndChain(GameTestHelper helper) {
    var facing = com.peco2282.bcreborn.common.block.EngineBlock.FACING;
    BlockPos back = new BlockPos(0, 1, 1);
    BlockPos front = new BlockPos(1, 1, 1);
    helper.setBlock(new BlockPos(2, 1, 1), BuildersBlock.BUILDER.get().defaultBlockState());
    helper.setBlock(front, com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get().defaultBlockState().setValue(facing, Direction.EAST));
    helper.setBlock(back, com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get().defaultBlockState().setValue(facing, Direction.EAST));
    var backEngine = TestBlocks.be(helper, back, com.peco2282.bcreborn.common.block.entity.EngineBlockEntity.class);
    com.peco2282.bcreborn.common.block.entity.EngineBlockEntity<?> frontEngine = TestBlocks.be(helper, front, com.peco2282.bcreborn.common.block.entity.EngineBlockEntity.class);
    check(!frontEngine.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY, Direction.WEST).isPresent(),
      "No energy on a side face");
    net.minecraftforge.energy.IEnergyStorage out = frontEngine.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY, Direction.EAST).resolve().orElseThrow();
    TestBlocks.req(frontEngine.getEngineStorage()).generateEnergy(100, false);
    check(!out.canExtract() && out.extractEnergy(100, false) == 0, "Nothing can be pulled out of an engine");
    TestBlocks.req(frontEngine.getEngineStorage()).extractEnergy(100, false);
    TestBlocks.req(backEngine.getEngineStorage()).generateEnergy(5000, false);
    helper.setBlock(back.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    helper.setBlock(front.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    var builder = TestBlocks.be(helper, new BlockPos(2, 1, 1), com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity.class);
    helper.succeedWhen(() -> {
      helper.assertTrue(backEngine.getEnergyStored() < 5000, "The back engine must send its power into the front engine");
      helper.assertTrue(TestBlocks.req(builder.getBattery()).getEnergyStored() > 0, "The power must reach the Builder through the front engine");
    });
  }

  /** Original OilPopulate.isReplaceableForLake(): the surface blocks (grass, sand, stone) can become a lake. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void oilLakesCanReplaceSurfaceBlocks(GameTestHelper helper) {
    for (Block block : new Block[]{Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.STONE, Blocks.DIRT}) {
      helper.setBlock(CENTER, block.defaultBlockState());
      BlockPos abs = helper.absolutePos(CENTER);
      check(com.peco2282.bcreborn.energy.worldgen.OilWellFeature.isReplaceableForLake(helper.getLevel(), abs.getX(), abs.getY(), abs.getZ()),
        block + " must be replaceable by an oil lake");
    }
    helper.setBlock(CENTER, Blocks.OBSIDIAN.defaultBlockState());
    BlockPos abs = helper.absolutePos(CENTER);
    check(!com.peco2282.bcreborn.energy.worldgen.OilWellFeature.isReplaceableForLake(helper.getLevel(), abs.getX(), abs.getY(), abs.getZ()),
      "Obsidian is not replaced");
    helper.succeed();
  }

  /** Original TileLaser.findTable(): only tables in front of the laser head count. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void laserOnlyPowersTablesInFrontOfIt(GameTestHelper helper) {
    var laserFacing = com.peco2282.bcreborn.silicon.block.LaserBlock.FACING;
    BlockPos tablePos = new BlockPos(1, 1, 1);
    helper.setBlock(tablePos, com.peco2282.bcreborn.silicon.SiliconBlocks.INTEGRATION_TABLE.get().defaultBlockState());
    var table = TestBlocks.be(helper, tablePos, com.peco2282.bcreborn.silicon.block.entity.IntegrationTableBlockEntity.class);
    table.setItem(0, com.peco2282.bcreborn.transport.gates.ItemGate.makeGateItem(
      com.peco2282.bcreborn.transport.gates.GateDefinition.GateMaterial.GOLD, com.peco2282.bcreborn.transport.gates.GateDefinition.GateLogic.AND));
    table.setItem(1, new ItemStack(com.peco2282.bcreborn.silicon.SiliconItems.REDSTONE_CHIPSET.get()));
    check(table.requiresLaserEnergy(), "The table has a recipe and needs energy");

    BlockPos laserPos = new BlockPos(1, 2, 1);
    helper.setBlock(laserPos, com.peco2282.bcreborn.silicon.SiliconBlocks.LASER.get().defaultBlockState().setValue(laserFacing, Direction.UP));
    var laser = TestBlocks.be(helper, laserPos, com.peco2282.bcreborn.silicon.block.entity.LaserBlockEntity.class);
    laser.findTable();
    check(laser.getLaserTarget() == null, "A laser facing up does not power the table below it");
    helper.setBlock(laserPos, com.peco2282.bcreborn.silicon.SiliconBlocks.LASER.get().defaultBlockState().setValue(laserFacing, Direction.DOWN));
    laser = TestBlocks.be(helper, laserPos, com.peco2282.bcreborn.silicon.block.entity.LaserBlockEntity.class);
    laser.findTable();
    check(laser.getLaserTarget() == table, "A laser facing down powers the table below it");
    helper.succeed();
  }

  /** Original TilePackager.canInsertItem(): from the top only paper into slot 9, from the sides only pattern items. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void packagerFollowsItsSideRulesForPipes(GameTestHelper helper) {
    helper.setBlock(CENTER, com.peco2282.bcreborn.silicon.SiliconBlocks.PACKAGER.get().defaultBlockState());
    var packager = TestBlocks.be(helper, CENTER, com.peco2282.bcreborn.silicon.block.entity.PackagerBlockEntity.class);
    var top = packager.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve().orElseThrow();
    check(net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(top, new ItemStack(Items.DIAMOND), true).getCount() == 1,
      "A diamond does not go in from the top");
    check(net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(top, new ItemStack(Items.PAPER), true).isEmpty(),
      "Paper goes in from the top");
    var side = packager.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, Direction.NORTH).resolve().orElseThrow();
    check(net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(side, new ItemStack(Items.PAPER), true).getCount() == 1,
      "Paper does not go in from a side without a pattern asking for it");
    helper.succeed();
  }

  /** Original BuildersActionProvider: a gate next to a Filler offers the pattern actions, and saved gates find them. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void gatesOfferFillerPatternActions(GameTestHelper helper) {
    helper.setBlock(CENTER.east(), BuildersBlock.FILLER.get().defaultBlockState());
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.COBBLESTONE);
    var gate = new com.peco2282.bcreborn.transport.gates.Gate(pipe.getPipe(),
      com.peco2282.bcreborn.transport.gates.GateDefinition.GateMaterial.IRON, com.peco2282.bcreborn.transport.gates.GateDefinition.GateLogic.AND, Direction.UP);
    pipe.setPipePluggable(Direction.UP, new com.peco2282.bcreborn.transport.gates.GatePluggable(gate));
    var filler = gate.getAllValidActions().stream()
      .filter(a -> a instanceof com.peco2282.bcreborn.builders.statements.ActionFiller).toList();
    check(!filler.isEmpty(), "The gate offers the Filler pattern actions");
    var action = filler.get(0);
    check(com.peco2282.bcreborn.api.statements.StatementManager.getStatement(action.getUniqueTag()) == action,
      "A saved gate finds the Filler action by its tag");
    helper.succeed();
  }

  /** Original Pipe.canConnectRedstone(): redstone dust connects to a pipe with a gate or an Iron pipe only. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void redstoneDustOnlyConnectsToGatedOrIronPipes(GameTestHelper helper) {
    PipeBlockEntity plain = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.COBBLESTONE);
    BlockPos abs = helper.absolutePos(CENTER);
    check(!helper.getBlockState(CENTER).canRedstoneConnectTo(helper.getLevel(), abs, Direction.NORTH), "No dust on a bare pipe");
    plain.setPipePluggable(Direction.UP, new com.peco2282.bcreborn.transport.gates.GatePluggable(new com.peco2282.bcreborn.transport.gates.Gate(plain.getPipe(),
      com.peco2282.bcreborn.transport.gates.GateDefinition.GateMaterial.REDSTONE, com.peco2282.bcreborn.transport.gates.GateDefinition.GateLogic.AND, Direction.UP)));
    check(helper.getBlockState(CENTER).canRedstoneConnectTo(helper.getLevel(), abs, Direction.NORTH), "Dust connects to a gated pipe");
    placePipe(helper, CENTER.east(), PipeType.ITEM, PipeMaterial.IRON);
    check(helper.getBlockState(CENTER.east()).canRedstoneConnectTo(helper.getLevel(), helper.absolutePos(CENTER.east()), Direction.NORTH),
      "Dust connects to an Iron pipe");
    helper.succeed();
  }

  /** Original AI costs (Attack 16, Break 11, Harvest 1 RF a tick) and the attackers robots ignore. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void robotEnergyCostsAndAttackers(GameTestHelper helper) {
    var robot = new com.peco2282.bcreborn.robotics.entity.RobotEntity(helper.getLevel(),
      com.peco2282.bcreborn.robotics.RoboticsRedstoneRobots.ROBOT_LUMBERJACK.get());
    check(new com.peco2282.bcreborn.robotics.ai.AIRobotAttack(robot).getEnergyCost() == 16, "Attack costs 16 RF a tick");
    check(new com.peco2282.bcreborn.robotics.ai.AIRobotBreak(robot).getEnergyCost() == 11, "Break costs 11 RF a tick");
    check(new com.peco2282.bcreborn.robotics.ai.AIRobotHarvest(robot).getEnergyCost() == 1, "Harvest costs 1 RF a tick");

    net.minecraft.world.phys.Vec3 at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1.5, 1.5));
    robot.setPos(at.x, at.y, at.z);
    robot.getBattery().receiveEnergy(com.peco2282.bcreborn.robotics.entity.RobotEntity.MAX_ENERGY, false);
    check(helper.getLevel().addFreshEntity(robot), "The robot must spawn");
    var wolf = net.minecraft.world.entity.EntityType.WOLF.create(helper.getLevel());
    var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(helper.getLevel());
    int before = robot.getBattery().getEnergyStored();
    robot.hurt(helper.getLevel().damageSources().mobAttack(TestBlocks.req(zombie)), 1F);
    check(robot.getBattery().getEnergyStored() == before, "A hostile mob's hit is ignored");
    robot.invulnerableTime = 0;
    robot.hurt(helper.getLevel().damageSources().mobAttack(TestBlocks.req(wolf)), 1F);
    check(robot.getBattery().getEnergyStored() < before, "A wolf's bite hurts the robot");
    robot.discard();
    helper.succeed();
  }

  /** Original facade blacklist (1.20 names) and ItemFacade.registerValidFacades (no block entities). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void facadeBlacklistUses120Names(GameTestHelper helper) {
    var facade = com.peco2282.bcreborn.transport.item.FacadeItem.class;
    check(com.peco2282.bcreborn.transport.item.FacadeItem.isBlockBlacklisted(Blocks.OAK_LEAVES), "Leaves are blacklisted");
    check(com.peco2282.bcreborn.transport.item.FacadeItem.isBlockBlacklisted(Blocks.INFESTED_STONE), "Infested stone is blacklisted");
    check(!com.peco2282.bcreborn.transport.item.FacadeItem.isBlockValidForCreativeTab(Blocks.SPAWNER.defaultBlockState()), "No spawner facade");
    check(!com.peco2282.bcreborn.transport.item.FacadeItem.isBlockValidForCreativeTab(Blocks.FURNACE.defaultBlockState()), "No facade of a block entity");
    check(com.peco2282.bcreborn.transport.item.FacadeItem.isBlockValidForCreativeTab(Blocks.STONE.defaultBlockState()), "Stone facades exist");
    helper.succeed();
  }

  private static net.minecraft.world.item.context.UseOnContext useOn(GameTestHelper helper, net.minecraft.world.entity.player.Player player, BlockPos pos) {
    BlockPos abs = helper.absolutePos(pos);
    return new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
      new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs), Direction.UP, abs, false));
  }

  /** Original ItemWrench: one per stack, and it turns vanilla blocks (chests only while sneaking). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void wrenchTurnsVanillaBlocks(GameTestHelper helper) {
    ItemStack wrench = new ItemStack(com.peco2282.bcreborn.core.CoreItems.WRENCH.get());
    check(wrench.getMaxStackSize() == 1, "A wrench does not stack");
    var player = helper.makeMockPlayer();
    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, wrench);
    helper.setBlock(CENTER, Blocks.FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.FurnaceBlock.FACING, Direction.NORTH));
    wrench.onItemUseFirst(useOn(helper, player, CENTER));
    check(helper.getBlockState(CENTER).getValue(net.minecraft.world.level.block.FurnaceBlock.FACING) == Direction.EAST,
      "The furnace turns, got " + helper.getBlockState(CENTER));
    helper.setBlock(CENTER, Blocks.CHEST.defaultBlockState());
    wrench.onItemUseFirst(useOn(helper, player, CENTER));
    check(helper.getBlockState(CENTER).getValue(net.minecraft.world.level.block.ChestBlock.FACING) == Direction.NORTH,
      "A chest only turns while sneaking");
    helper.succeed();
  }

  /** Original ItemPaintbrush: vanilla blocks are recoloured, the clean brush never wears, a worn brush becomes clean. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void paintbrushRecoloursVanillaBlocksAndWearsBackToClean(GameTestHelper helper) {
    check(!new ItemStack(com.peco2282.bcreborn.core.CoreItems.PAINTBRUSH.get()).isDamageableItem(), "The clean brush never wears");
    var player = helper.makeMockPlayer();
    ItemStack red = new ItemStack(com.peco2282.bcreborn.core.CoreItems.COLORED_PAINTBRUSH.get(net.minecraft.world.item.DyeColor.RED).get());
    red.setDamageValue(red.getMaxDamage());
    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, red);
    helper.setBlock(CENTER, Blocks.WHITE_WOOL.defaultBlockState());
    red.useOn(useOn(helper, player, CENTER));
    check(helper.getBlockState(CENTER).is(Blocks.RED_WOOL), "White wool becomes red wool");
    check(player.getMainHandItem().is(com.peco2282.bcreborn.core.CoreItems.PAINTBRUSH.get()), "The worn-out brush is a clean brush again");
    helper.succeed();
  }

  /** Original BlockMarker.onBlockActivated(): a Map Location is not swallowed by the marker. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void markersLetTheMapLocationThrough(GameTestHelper helper) {
    helper.setBlock(CENTER, com.peco2282.bcreborn.core.CoreBlocks.BLUE_MARKER.get().defaultBlockState());
    var player = helper.makeMockPlayer();
    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(com.peco2282.bcreborn.core.CoreItems.MAP_LOCATION.get()));
    BlockPos abs = helper.absolutePos(CENTER);
    var result = helper.getBlockState(CENTER).use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND,
      new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs), Direction.UP, abs, false));
    check(result == net.minecraft.world.InteractionResult.PASS, "The marker passes the click on to the Map Location");
    helper.succeed();
  }

  /** Original API: BlockInteractionEvent can veto using a BuildCraft block; the wrench is in forge:tools/wrench. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void apiEventsAndWrenchTag(GameTestHelper helper) {
    check(new ItemStack(com.peco2282.bcreborn.core.CoreItems.WRENCH.get()).is(com.peco2282.bcreborn.common.utils.Wrenches.WRENCH_TAG),
      "The wrench is in forge:tools/wrench");
    helper.setBlock(CENTER, BuildersBlock.FILLER.get().defaultBlockState());
    var player = helper.makeMockPlayer();
    BlockPos abs = helper.absolutePos(CENTER);
    var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs), Direction.UP, abs, false);
    boolean[] seen = {false};
    java.util.function.Consumer<com.peco2282.bcreborn.api.events.BlockInteractionEvent> veto = e -> {
      seen[0] = true;
      e.setCanceled(true);
    };
    net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(veto);
    try {
      var event = new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,
        net.minecraft.world.InteractionHand.MAIN_HAND, abs, hit);
      net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
      check(seen[0] && event.isCanceled(), "A vetoed BlockInteractionEvent cancels the click");
    } finally {
      net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(veto);
    }
    check(new com.peco2282.bcreborn.core.list.ListMatchHandlerClass().matches(com.peco2282.bcreborn.api.lists.ListMatchHandler.Type.TYPE,
      new ItemStack(Items.BREAD), new ItemStack(Items.APPLE), false), "A List of type matches food with food");
    helper.succeed();
  }

  /** Original BlockGenericPipe: facades (2/16 thick) and other pluggables are part of the pipe's shape. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void pipeShapeIncludesPluggables(GameTestHelper helper) {
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.COBBLESTONE);
    BlockPos abs = helper.absolutePos(CENTER);
    check(!helper.getBlockState(CENTER).isFaceSturdy(helper.getLevel(), abs, Direction.NORTH), "A bare pipe has no sturdy face");
    var stone = new com.peco2282.bcreborn.transport.pipe.pluggable.FacadePluggable(new com.peco2282.bcreborn.transport.item.FacadeItem.FacadeState[]{
      new com.peco2282.bcreborn.transport.item.FacadeItem.FacadeState(Blocks.STONE.defaultBlockState(), null, false)});
    pipe.setPipePluggable(Direction.NORTH, stone);
    var shape = helper.getBlockState(CENTER).getShape(helper.getLevel(), abs);
    check(shape.bounds().minZ == 0 && shape.max(Direction.Axis.X) == 1, "The facade panel covers the north face");
    check(helper.getBlockState(CENTER).isFaceSturdy(helper.getLevel(), abs, Direction.NORTH), "A solid facade face is sturdy (torches hold)");
    var facadeBox = stone.getBoundingBox(Direction.NORTH);
    check(Math.abs(facadeBox.maxZ - 2.0 / 16.0) < 1e-6, "Facades are 2/16 thick");
    helper.succeed();
  }

  /** Original BCBoardNBT: a programmed board shows its colour, and the upper names are camel case. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void programmedBoardsShowTheirColour(GameTestHelper helper) {
    var lumberjack = com.peco2282.bcreborn.robotics.RoboticsRedstoneRobots.ROBOT_LUMBERJACK.get();
    ItemStack board = com.peco2282.bcreborn.robotics.item.RedstoneBoardItem.createStack(lumberjack);
    check(board.is(com.peco2282.bcreborn.robotics.RoboticsItems.REDSTONE_BOARDS.get(lumberjack.getBoardType()).get()),
      "A programmed board uses the item of its colour, got " + board);
    check(com.peco2282.bcreborn.robotics.item.RedstoneBoardItem.getBoardNBT(board) == lumberjack, "The board keeps its program");
    var carrier = com.peco2282.bcreborn.robotics.RoboticsRedstoneRobots.ROBOT_FLUID_CARRIER.get();
    check(carrier.getUpperName().equals("FluidCarrier"), "The fluid carrier's upper name is FluidCarrier, got " + carrier.getUpperName());
    helper.succeed();
  }

  /** Original TileLaser.getTexture(): the beam colour follows the average power sent. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void laserColourFollowsThePowerSent(GameTestHelper helper) {
    var kindFor = (java.util.function.DoubleFunction<com.peco2282.bcreborn.common.LaserKind>)
      com.peco2282.bcreborn.silicon.block.entity.LaserBlockEntity::kindFor;
    check(kindFor.apply(5) == com.peco2282.bcreborn.common.LaserKind.Red && kindFor.apply(15) == com.peco2282.bcreborn.common.LaserKind.Yellow
      && kindFor.apply(25) == com.peco2282.bcreborn.common.LaserKind.Green && kindFor.apply(40) == com.peco2282.bcreborn.common.LaserKind.Blue,
      "laser_1..4 by 10 RF/t steps");
    helper.succeed();
  }

  /** Original PackageFontRenderer: a filled package shows its contents (a tooltip image, no raw placeholders). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void packageTooltipShowsItsContents(GameTestHelper helper) {
    ItemStack pkg = new ItemStack(com.peco2282.bcreborn.silicon.SiliconItems.PACKAGE_ITEM.get());
    check(pkg.getTooltipImage().isEmpty() && !pkg.hasTag(), "An empty package has no tooltip image and gets no tag");
    pkg.getOrCreateTag().put("item4", new ItemStack(Items.DIAMOND, 3).save(new net.minecraft.nbt.CompoundTag()));
    var image = pkg.getTooltipImage();
    check(image.isPresent() && image.get() instanceof com.peco2282.bcreborn.silicon.item.PackageItem.Contents contents
      && contents.items().get(4).is(Items.DIAMOND), "The package shows its diamond in the middle");
    java.util.List<net.minecraft.network.chat.Component> lines = new java.util.ArrayList<>();
    pkg.getItem().appendHoverText(pkg, helper.getLevel(), lines, net.minecraft.world.item.TooltipFlag.NORMAL);
    check(lines.stream().noneMatch(c -> c.getString().contains("BC_PACKAGE_SPECIAL")), "No raw placeholder lines");
    helper.succeed();
  }
}
