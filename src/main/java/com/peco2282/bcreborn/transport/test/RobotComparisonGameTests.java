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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import com.peco2282.bcreborn.api.core.BuildCraftAPI;
import com.peco2282.bcreborn.core.CoreItems;
import com.peco2282.bcreborn.core.item.MapLocationItem;
import com.peco2282.bcreborn.core.properties.WorldPropertyIsFluidSource;
import com.peco2282.bcreborn.robotics.RoboticsRedstoneRobots;
import com.peco2282.bcreborn.robotics.entity.RobotEntity;
import com.peco2282.bcreborn.robotics.station.RobotStationPluggable;
import com.peco2282.bcreborn.api.robots.RobotManager;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.entity.EntityType;

/** Differences to the original robots found by the second comparison (2026-12-31). */
@GameTestHolder(BCRebornTransport.MODID)
public class RobotComparisonGameTests {
  private static final BlockPos CENTER = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("false, _ -> fail")
  private static void check(boolean condition, String message) {
    if (!condition) throw new GameTestAssertException(message);
  }

  /** Original BuildCraftCore.postInit(): plants and fluids are soft. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void plantsAreSoft(GameTestHelper helper) {
    for (Block block : new Block[]{Blocks.WHEAT, Blocks.POPPY, Blocks.OAK_SAPLING, Blocks.SUGAR_CANE, Blocks.WATER, Blocks.VINE}) {
      helper.setBlock(CENTER.below(), block == Blocks.WHEAT ? Blocks.FARMLAND : Blocks.DIRT);
      helper.getLevel().setBlock(helper.absolutePos(CENTER), block.defaultBlockState(), 18);
      check(BuildCraftAPI.isSoftBlock(helper.getLevel(), helper.absolutePos(CENTER)), block + " must be soft");
    }
    helper.setBlock(CENTER, Blocks.STONE);
    check(!BuildCraftAPI.isSoftBlock(helper.getLevel(), helper.absolutePos(CENTER)), "Stone is not soft");
    helper.succeed();
  }

  /** Original WorldPropertyIsFluidSource: metadata 0 only. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void flowingWaterIsNoSource(GameTestHelper helper) {
    var property = new WorldPropertyIsFluidSource();
    BlockPos abs = helper.absolutePos(CENTER);
    check(property.get(helper.getLevel(), Blocks.WATER.defaultBlockState(), abs), "Still water is a source");
    check(!property.get(helper.getLevel(), Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3), abs), "Flowing water is none");
    helper.succeed();
  }

  /** Original EntityRobot.getBoundingBox() and its neighbours: solid, centred, not pushed and not picked up. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void robotsAreSolidAndStayPut(GameTestHelper helper) {
    RobotEntity robot = new RobotEntity(helper.getLevel(), RoboticsRedstoneRobots.ROBOT_CARRIER.get());
    robot.setPos(10, 20, 30);
    check(robot.getBoundingBox().equals(new AABB(9.75, 19.75, 29.75, 10.25, 20.25, 30.25)), "Half a block around it, got " + robot.getBoundingBox());
    check(robot.canBeCollidedWith() && !robot.isPushable() && !robot.isPushedByFluid(), "A solid robot that nothing pushes");
    check(!robot.startRiding(TestBlocks.req(EntityType.BOAT.create(helper.getLevel())), true), "A robot takes no boat");
    helper.succeed();
  }

  /** Original: an explosion without a living igniter does not hurt a robot. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void redstoneTntLeavesRobotsAlone(GameTestHelper helper) {
    RobotEntity robot = new RobotEntity(helper.getLevel(), RoboticsRedstoneRobots.ROBOT_CARRIER.get());
    robot.getBattery().setEnergy(50000);
    var tnt = TestBlocks.req(EntityType.TNT.create(helper.getLevel()));
    check(!robot.hurt(helper.getLevel().damageSources().explosion(tnt, null), 5), "TNT lit by redstone does no harm");
    check(robot.getBattery().getEnergyStored() == 50000, "It costs no energy");
    robot.hurt(helper.getLevel().damageSources().explosion(tnt, helper.makeMockPlayer()), 5);
    check(robot.getBattery().getEnergyStored() < 50000, "TNT of a player does");
    helper.succeed();
  }

  /** Original TileGenericPipe.validate(): a station that comes from the save takes robots again. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void loadedStationsAreUsable(GameTestHelper helper) {
    BlockState state = TransportBlocks.get(PipeType.ITEM, PipeMaterial.STONE).get().defaultBlockState();
    helper.setBlock(CENTER, state);
    PipeBlockEntity pipe = TestBlocks.be(helper, CENTER, PipeBlockEntity.class);
    pipe.setPipePluggable(Direction.SOUTH, new RobotStationPluggable());
    CompoundTag saved = pipe.saveWithoutMetadata();
    helper.setBlock(CENTER, Blocks.AIR);
    var registry = RobotManager.serverRegistry(helper.getLevel());
    BlockPos abs = helper.absolutePos(CENTER);
    check(registry.getStation(abs, Direction.SOUTH) == null, "The station goes with its pipe");
    helper.setBlock(CENTER, state);
    PipeBlockEntity loaded = TestBlocks.be(helper, CENTER, PipeBlockEntity.class);
    loaded.load(saved);
    helper.runAfterDelay(5, () -> {
      var station = registry.getStation(abs, Direction.SOUTH);
      check(station != null && loaded.getPipePluggable(Direction.SOUTH) instanceof RobotStationPluggable p && p.getStation() == station,
        "The loaded station must be in the registry");
      helper.setBlock(CENTER, Blocks.AIR);
      check(registry.getStation(abs, Direction.SOUTH) == null, "A loaded station goes with its pipe too");
      helper.succeed();
    });
  }

  /** Original ItemMapLocation.getZone(): a clean map restricts nothing. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void cleanMapsSetNoZone(GameTestHelper helper) {
    ItemStack map = new ItemStack(CoreItems.MAP_LOCATION.get());
    check(((MapLocationItem) map.getItem()).getZone(map) == null, "A clean map has no zone");
    helper.succeed();
  }
}
