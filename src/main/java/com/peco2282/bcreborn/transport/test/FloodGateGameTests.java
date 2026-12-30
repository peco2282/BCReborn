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
import com.peco2282.bcreborn.factory.FactoryBlocks;
import com.peco2282.bcreborn.factory.block.FloodGateBlock;
import com.peco2282.bcreborn.factory.block.entity.FloodGateBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The Flood Gate as the original TileFloodGate: fills the lowest open layer first, sides, redstone. */
@GameTestHolder(BCRebornTransport.MODID)
public class FloodGateGameTests {
  private static final String TEMPLATE = "quarry_13x8x13";
  /** A stone basin with a 3x3 inside at y 1..2; the gate sits in the middle of its upper layer. */
  private static final BlockPos GATE = new BlockPos(6, 2, 6);

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  private static FloodGateBlockEntity basin(GameTestHelper helper) {
    for (int x = 4; x <= 8; x++) {
      for (int z = 4; z <= 8; z++) {
        helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        boolean wall = x == 4 || x == 8 || z == 4 || z == 8;
        for (int y = 1; y <= 2; y++) {
          helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.AIR);
        }
      }
    }
    helper.setBlock(GATE, FactoryBlocks.FLOOD_GATE.get());
    return TestBlocks.be(helper, GATE, FloodGateBlockEntity.class);
  }

  private static boolean isWaterSource(GameTestHelper helper, BlockPos pos) {
    var state = helper.getLevel().getFluidState(helper.absolutePos(pos));
    return state.isSource() && state.getType().isSame(Fluids.WATER);
  }

  private static int sources(GameTestHelper helper, int y) {
    int count = 0;
    for (int x = 5; x <= 7; x++) {
      for (int z = 5; z <= 7; z++) {
        if (isWaterSource(helper, new BlockPos(x, y, z))) count++;
      }
    }
    return count;
  }

  /** Keeps the gate's tank full, like a pump feeding it. */
  private static void feed(GameTestHelper helper, FloodGateBlockEntity gate) {
    helper.onEachTick(() -> gate.fill(new FluidStack(Fluids.WATER, FloodGateBlockEntity.MAX_LIQUID), FluidAction.EXECUTE));
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 1200)
  public void floodGateFillsTheLowestLayerFirst(GameTestHelper helper) {
    FloodGateBlockEntity gate = basin(helper);
    feed(helper, gate);
    helper.onEachTick(() -> {
      if (sources(helper, 2) > 0) {
        check(helper, sources(helper, 1) == 9, "The lower layer must be full before the upper one gets a source, lower has " + sources(helper, 1));
      }
    });
    helper.succeedWhen(() -> {
      helper.assertTrue(sources(helper, 1) == 9, "The lower layer must fill, has " + sources(helper, 1));
      helper.assertTrue(sources(helper, 2) == 8, "Then the upper layer around the gate, has " + sources(helper, 2));
      helper.assertTrue(!isWaterSource(helper, GATE.above()), "Nothing is placed above the gate");
    });
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 400)
  public void floodGateLeavesBlockedSidesAlone(GameTestHelper helper) {
    FloodGateBlockEntity gate = basin(helper);
    for (Direction side : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST}) {
      gate.switchSide(side);
    }
    gate.switchSide(Direction.UP);
    check(helper, gate.isSideBlocked(Direction.DOWN.ordinal()) && !gate.isSideBlocked(Direction.UP.ordinal()),
      "The wrench blocks the sides but never the top");
    feed(helper, gate);
    helper.runAfterDelay(300, () -> {
      check(helper, isWaterSource(helper, GATE.west()), "Only the open west side is filled");
      check(helper, !isWaterSource(helper, GATE.below()) && !isWaterSource(helper, GATE.north()) && !isWaterSource(helper, GATE.east()),
        "Blocked sides stay dry");
      helper.succeed();
    });
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 400)
  public void redstoneStopsTheFloodGate(GameTestHelper helper) {
    FloodGateBlockEntity gate = basin(helper);
    helper.setBlock(GATE.above(), Blocks.REDSTONE_BLOCK);
    check(helper, gate.isPowered(), "A redstone signal must stop the gate");
    feed(helper, gate);
    helper.runAfterDelay(100, () -> {
      check(helper, sources(helper, 1) == 0 && sources(helper, 2) == 0, "A powered gate places nothing");
      helper.setBlock(GATE.above(), Blocks.AIR);
      check(helper, !gate.isPowered(), "Without the signal the gate runs again");
    });
    helper.succeedWhen(() -> helper.assertTrue(sources(helper, 1) > 0, "The gate must fill again once the signal is gone"));
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID)
  public void floodGateOnlyTakesFluidIn(GameTestHelper helper) {
    FloodGateBlockEntity gate = basin(helper);
    IFluidHandler handler = gate.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).orElseThrow(IllegalStateException::new);
    check(helper, handler.fill(new FluidStack(Fluids.WATER, 5000), FluidAction.EXECUTE) == FloodGateBlockEntity.MAX_LIQUID,
      "Pipes can fill the 2-bucket tank");
    check(helper, handler.drain(1000, FluidAction.EXECUTE).isEmpty(), "Nothing can be drained from a flood gate");
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID)
  public void floodGateShowsItsClosedSides(GameTestHelper helper) {
    FloodGateBlockEntity gate = basin(helper);
    var north = FloodGateBlock.CLOSED.get(Direction.NORTH);
    var east = FloodGateBlock.CLOSED.get(Direction.EAST);
    check(helper, !helper.getBlockState(GATE).getValue(north), "A new gate has every side open");
    gate.switchSide(Direction.NORTH);
    check(helper, helper.getBlockState(GATE).getValue(north), "Closing a side changes the model");
    check(helper, !helper.getBlockState(GATE).getValue(east), "Only that side changes");
    gate.switchSide(Direction.NORTH);
    check(helper, !helper.getBlockState(GATE).getValue(north), "Opening it again changes the model back");
    gate.switchSide(Direction.EAST);
    // A world saved before the model showed the sides: the entity has a closed side, the block state does not.
    helper.setBlock(GATE, helper.getBlockState(GATE).setValue(east, false));
    helper.succeedWhen(() -> helper.assertTrue(helper.getBlockState(GATE).getValue(east),
      "The gate must show the side its entity has closed"));
  }
}
