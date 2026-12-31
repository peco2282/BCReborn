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
import com.peco2282.bcreborn.energy.EnergyConfig;
import com.peco2282.bcreborn.energy.EnergyFluids;
import com.peco2282.bcreborn.energy.block.BuildCraftFluidBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Original {@code BlockBuildCraftFluid}: oil and fuel burn, oil drags entities down, burning fluids explode in the Nether. */
@GameTestHolder(BCRebornTransport.MODID)
public class FluidBlockGameTests {
  private static final BlockPos POS = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void oilAndFuelBurnLikeTheOriginal(GameTestHelper helper) {
    ServerLevel level = helper.getLevel();
    BlockPos pos = helper.absolutePos(POS);
    BlockState oil = EnergyFluids.OIL_BLOCK.get().defaultBlockState();
    BlockState fuel = EnergyFluids.FUEL_BLOCK.get().defaultBlockState();
    boolean oilBurns = EnergyConfig.isOilBurn();
    check(helper, oil.isFlammable(level, pos, Direction.UP) == oilBurns, "Oil burns when oilCanBurn is on");
    check(helper, oil.isFireSource(level, pos, Direction.UP) == oilBurns, "Burning oil never burns away (flammability 0): a fire source");
    check(helper, oil.getFireSpreadSpeed(level, pos, Direction.UP) == (oilBurns ? BuildCraftFluidBlock.FIRE_SPREAD_SPEED : 0), "Oil fire spread speed");
    check(helper, fuel.isFlammable(level, pos, Direction.UP) && fuel.getFlammability(level, pos, Direction.UP) == 5
      && fuel.getFireSpreadSpeed(level, pos, Direction.UP) == BuildCraftFluidBlock.FIRE_SPREAD_SPEED, "Fuel burns (flammability 5)");
    check(helper, !fuel.isFireSource(level, pos, Direction.UP), "Fuel burns away, so it is no fire source");
    check(helper, oil.canBeReplaced(Fluids.WATER), "Oil is replaceable like water");
    check(helper, oil.getMapColor(level, pos) == net.minecraft.world.level.material.MapColor.COLOR_BLACK
      && fuel.getMapColor(level, pos) == net.minecraft.world.level.material.MapColor.COLOR_YELLOW, "Oil is black and fuel yellow on a map");
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void denseOilDragsEntitiesDown(GameTestHelper helper) {
    Pig pig = helper.spawn(EntityType.PIG, POS);
    BlockPos pos = helper.absolutePos(POS);
    pig.setDeltaMovement(0.4, 0.3, -0.4);
    EnergyFluids.OIL_BLOCK.get().defaultBlockState().entityInside(helper.getLevel(), pos, pig);
    Vec3 oil = pig.getDeltaMovement();
    if (EnergyConfig.isOilDense()) {
      check(helper, oil.y < 0 && Math.abs(oil.x) <= 0.05 && Math.abs(oil.z) <= 0.05, "Dense oil must hold the pig and pull it down, motion " + oil);
    }
    pig.setDeltaMovement(0.4, 0.3, -0.4);
    EnergyFluids.FUEL_BLOCK.get().defaultBlockState().entityInside(helper.getLevel(), pos, pig);
    check(helper, pig.getDeltaMovement().y > 0, "Fuel is not dense, motion " + pig.getDeltaMovement());
    pig.discard();
    helper.succeed();
  }

  /** Original updateTick(): fuel explodes in the Nether; in the overworld it only flows. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void fuelExplodesInTheNether(GameTestHelper helper) {
    helper.setBlock(POS, EnergyFluids.FUEL_BLOCK.get());
    check(helper, !helper.getLevel().getBlockTicks().hasScheduledTick(helper.absolutePos(POS), EnergyFluids.FUEL_BLOCK.get()),
      "Fuel must not explode in the overworld");
    ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
    check(helper, nether != null, "The Nether must exist");
    // Far from anything; the chunk is loaded only for this test.
    BlockPos pos = new BlockPos(30000, 120, 30000);
    TestBlocks.req(nether).setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
    try {
      nether.setBlock(pos.below(), Blocks.NETHERRACK.defaultBlockState(), 3);
      nether.setBlock(pos.east(), EnergyFluids.FUEL_BLOCK.get().defaultBlockState(), 2);
      nether.setBlock(pos, EnergyFluids.FUEL_BLOCK.get().defaultBlockState(), 3);
      check(helper, nether.getBlockTicks().hasScheduledTick(pos, EnergyFluids.FUEL_BLOCK.get()), "Fuel placed in the Nether must schedule its explosion");
      nether.getBlockState(pos).tick(nether, pos, nether.random);
      check(helper, !nether.getBlockState(pos).is(EnergyFluids.FUEL_BLOCK.get()), "The fuel must be gone after exploding");
      check(helper, !nether.getBlockState(pos.below()).is(Blocks.NETHERRACK), "The explosion must break the netherrack below");
      check(helper, !nether.getBlockState(pos.east()).is(EnergyFluids.FUEL_BLOCK.get()), "The explosion must take the fuel next to it, so it chains");
    } finally {
      nether.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, false);
    }
    helper.succeed();
  }

  /** Original {@code BlockFluidClassic}: one level per block, a tick rate of viscosity / 200, and the light opacity. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "quarry_13x8x13", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void fluidsFlowLikeTheOriginal(GameTestHelper helper) {
    ServerLevel level = helper.getLevel();
    check(helper, EnergyFluids.OIL_SOURCE.get().getTickDelay(level) == 50, "Oil flows every 50 ticks");
    check(helper, EnergyFluids.FUEL_SOURCE.get().getTickDelay(level) == 5, "Fuel flows every 5 ticks like water");
    BlockPos pos = helper.absolutePos(POS);
    check(helper, EnergyFluids.OIL_BLOCK.get().defaultBlockState().getLightBlock(level, pos) == 8, "Oil takes 8 light");
    check(helper, EnergyFluids.FUEL_BLOCK.get().defaultBlockState().getLightBlock(level, pos) == 3, "Fuel takes 3 light");

    // A closed trench, longer than the seven blocks that the fuel can flow.
    BlockPos source = new BlockPos(2, 3, 5);
    for (int x = -1; x <= 9; x++) {
      for (int z = -1; z <= 1; z++) {
        helper.setBlock(source.offset(x, -1, z), Blocks.GLASS);
        if (z != 0 || x == -1 || x == 9) helper.setBlock(source.offset(x, 0, z), Blocks.GLASS);
      }
    }
    helper.setBlock(source, EnergyFluids.FUEL_BLOCK.get());
    helper.runAfterDelay(80, () -> {
      for (int x = 1; x <= 8; x++) {
        int amount = helper.getBlockState(source.east(x)).getFluidState().getAmount();
        check(helper, amount == 8 - x, "Fuel " + x + " blocks away must have level " + (8 - x) + ", has " + amount);
      }
      helper.succeed();
    });
  }


  /** Original: the colour on a map comes from the block's material (iron, wood, ground, glass). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void machinesHaveTheirMaterialColourOnMaps(GameTestHelper helper) {
    java.util.Map<String, net.minecraft.world.level.material.MapColor> colours = new java.util.LinkedHashMap<>();
    var metal = net.minecraft.world.level.material.MapColor.METAL;
    for (String id : new String[]{"bcrebornbuilders:architect", "bcrebornbuilders:builder", "bcrebornbuilders:filler", "bcrebornbuilders:quarry",
      "bcrebornbuilders:blueprint_library", "bcreborncore:wood_engine", "bcrebornenergy:stone_engine", "bcrebornenergy:iron_engine",
      "bcrebornfactory:pump", "bcrebornfactory:refinery", "bcrebornfactory:hopper", "bcrebornfactory:flood_gate", "bcrebornsilicon:laser", "bcrebornsilicon:assembly_table",
      "bcrebornsilicon:packager", "bcreborntransport:filtered_buffer"}) {
      colours.put(id, metal);
    }
    colours.put("bcrebornfactory:mining_well", net.minecraft.world.level.material.MapColor.DIRT);
    colours.put("bcrebornfactory:auto_workbench", net.minecraft.world.level.material.MapColor.WOOD);
    colours.put("bcrebornfactory:tank", net.minecraft.world.level.material.MapColor.NONE);
    colours.forEach((id, colour) -> {
      var block = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(net.minecraft.resources.ResourceLocation.tryParse(id));
      check(helper, block != null && block != Blocks.AIR, "Unknown block " + id);
      var found = block.defaultBlockState().getMapColor(helper.getLevel(), helper.absolutePos(POS));
      check(helper, found == colour, id + " has map colour " + found.id + " instead of " + colour.id);
    });
    helper.succeed();
  }
}
