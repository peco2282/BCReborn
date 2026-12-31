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

import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import com.peco2282.bcreborn.core.CoreBlocks;
import com.peco2282.bcreborn.core.block.entity.PathMarkerBlockEntity;
import com.peco2282.bcreborn.BCRebornBuilders;
import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.builders.BuildersBlock;
import com.peco2282.bcreborn.builders.BuildersItems;
import com.peco2282.bcreborn.builders.block.entity.BuilderBlockEntity;
import com.peco2282.bcreborn.builders.item.BlueprintItem;
import com.peco2282.bcreborn.common.Box;
import com.peco2282.bcreborn.common.block.BuildCraftBlock;
import com.peco2282.bcreborn.common.blueprint.Blueprint;
import com.peco2282.bcreborn.common.blueprint.BlueprintBase;
import com.peco2282.bcreborn.common.blueprint.BptContext;
import com.peco2282.bcreborn.common.blueprint.Template;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Verifies the Builder ported from the original 7.1.x {@code TileBuilder} together with the blueprint library
 * ({@code LibraryDatabase}) and blueprint items ({@code Blueprint / Template.getStack()}).
 * <p>
 * A 2 x 1 x 2 structure at SOURCE is recorded, stored in the server database, and built by a Builder at BUILDER
 * into TARGET. The Builder faces WEST, so it builds towards EAST and the blueprint is not rotated.
 */
@GameTestHolder(BCRebornTransport.MODID)
public class BuilderGameTests {
  private static final String TEMPLATE = "quarry_13x8x13";
  private static final BlockPos BUILDER = new BlockPos(1, 2, 1);
  private static final BlockPos TARGET = new BlockPos(3, 2, 3);
  private static final BlockPos SOURCE = new BlockPos(8, 2, 8);

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  /** A context over the source area, for schematic calls that take one. */
  private static BptContext context(GameTestHelper helper) {
    BlockPos min = helper.absolutePos(SOURCE);
    return new Blueprint(1, 1, 1).getContext(helper.getLevel(), new Box(min, min));
  }

  /** Records the 2 x 1 x 2 area at SOURCE (as the Architect does) and stores it in the server database. */
  private static ItemStack record(GameTestHelper helper, BlueprintBase bpt, String name, BuilderBlockEntity anchor) {
    BlockPos min = helper.absolutePos(SOURCE);
    Box box = new Box(min, min.offset(1, 0, 1));
    BptContext context = bpt.getContext(helper.getLevel(), box);
    for (int x = 0; x < 2; x++) {
      for (int z = 0; z < 2; z++) {
        bpt.readFromWorld(context, anchor, min.getX() + x, min.getY(), min.getZ() + z);
      }
    }
    // The builder takes the anchor's place: anchor -> target min offset as the Architect would record it.
    BlockPos builder = helper.absolutePos(BUILDER);
    BlockPos target = helper.absolutePos(TARGET);
    bpt.anchorX = builder.getX() - target.getX();
    bpt.anchorY = builder.getY() - target.getY();
    bpt.anchorZ = builder.getZ() - target.getZ();
    bpt.id.name = name;
    bpt.author = "GameTest";
    BCRebornBuilders.getServerDB().add(bpt.id, bpt.getNBT());
    return bpt.getStack();
  }

  private static BuilderBlockEntity placeBuilder(GameTestHelper helper) {
    roof(helper);
    helper.setBlock(BUILDER, BuildersBlock.BUILDER.get().defaultBlockState()
      .setValue(BuildCraftBlock.HORIZONTAL_FACING, Direction.WEST));
    BuilderBlockEntity builder = TestBlocks.be(helper, BUILDER, BuilderBlockEntity.class);
    builder.getBattery().setEnergy(builder.getBattery().getMaxEnergyStored());
    return builder;
  }

  /**
   * The quarry template is open at the top and the GameTest world has natural terrain above it: gravel (or water)
   * can fall onto the blocks a test checks, so the builder tests get a stone roof.
   */
  private static void roof(GameTestHelper helper) {
    for (int x = 0; x < 13; x++) {
      for (int z = 0; z < 13; z++) {
        helper.setBlock(new BlockPos(x, 7, z), Blocks.STONE.defaultBlockState());
      }
    }
  }

  private static void clearTarget(GameTestHelper helper) {
    for (int x = 0; x < 2; x++) {
      for (int z = 0; z < 2; z++) {
        helper.setBlock(TARGET.offset(x, 0, z), Blocks.AIR.defaultBlockState());
      }
    }
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 600)
  public void builderBuildsTemplateWithAnyMaterial(GameTestHelper helper) {
    clearTarget(helper);
    for (int x = 0; x < 2; x++) {
      for (int z = 0; z < 2; z++) {
        helper.setBlock(SOURCE.offset(x, 0, z), Blocks.COBBLESTONE.defaultBlockState());
      }
    }
    BuilderBlockEntity builder = placeBuilder(helper);
    ItemStack stack = record(helper, new Template(2, 1, 2), "gametest_template", builder);
    check(helper, stack.is(BuildersItems.BLUEPRINT_TEMPLATE.get()), "A template must give a template item (getStack was a stub)");
    check(helper, BlueprintItem.loadBlueprint(stack) instanceof Template, "The stored template must load back from the database");

    builder.setItem(1, new ItemStack(Items.DIRT, 16));
    builder.setItem(0, stack);

    helper.succeedWhen(() -> {
      for (int x = 0; x < 2; x++) {
        for (int z = 0; z < 2; z++) {
          helper.assertBlockPresent(Blocks.DIRT, TARGET.offset(x, 0, z));
        }
      }
      helper.assertTrue(builder.getItem(0).isEmpty(), "The finished template must leave the blueprint slot");
      helper.assertTrue(builder.isDone(), "The builder must be done");
    });
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 600)
  public void builderBuildsBlueprintFromInventory(GameTestHelper helper) {
    clearTarget(helper);
    helper.setBlock(SOURCE, Blocks.STONE_BRICKS.defaultBlockState());
    helper.setBlock(SOURCE.offset(1, 0, 0), Blocks.OAK_PLANKS.defaultBlockState());
    helper.setBlock(SOURCE.offset(0, 0, 1), Blocks.OAK_PLANKS.defaultBlockState());
    helper.setBlock(SOURCE.offset(1, 0, 1), Blocks.AIR.defaultBlockState());
    BuilderBlockEntity builder = placeBuilder(helper);
    ItemStack stack = record(helper, new Blueprint(2, 1, 2), "gametest_blueprint", builder);
    check(helper, stack.is(BuildersItems.BLUEPRINT_STANDARD.get()), "A blueprint must give a blueprint item");

    builder.setItem(1, new ItemStack(Items.STONE_BRICKS, 4));
    builder.setItem(2, new ItemStack(Items.OAK_PLANKS, 4));
    builder.setItem(0, stack);

    helper.succeedWhen(() -> {
      helper.assertBlockPresent(Blocks.STONE_BRICKS, TARGET);
      helper.assertBlockPresent(Blocks.OAK_PLANKS, TARGET.offset(1, 0, 0));
      helper.assertBlockPresent(Blocks.OAK_PLANKS, TARGET.offset(0, 0, 1));
      helper.assertTrue(builder.getItem(1).getCount() == 3 && builder.getItem(2).getCount() == 2,
        "The blueprint must use the exact materials, got " + builder.getItem(1) + " / " + builder.getItem(2));
      helper.assertTrue(builder.getItem(0).isEmpty(), "The finished blueprint must leave the blueprint slot");
    });
  }

  /** Original TileBuilder is an IRequestProvider: a delivery robot brings what the blueprint still needs. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 600)
  public void builderRequestsTheItemsItStillNeeds(GameTestHelper helper) {
    clearTarget(helper);
    helper.setBlock(SOURCE, Blocks.STONE_BRICKS.defaultBlockState());
    helper.setBlock(SOURCE.offset(1, 0, 0), Blocks.OAK_PLANKS.defaultBlockState());
    helper.setBlock(SOURCE.offset(0, 0, 1), Blocks.OAK_PLANKS.defaultBlockState());
    helper.setBlock(SOURCE.offset(1, 0, 1), Blocks.AIR.defaultBlockState());
    BuilderBlockEntity builder = placeBuilder(helper);
    check(helper, builder.getRequestsCount() == 0, "A builder without a blueprint asks for nothing");
    builder.setItem(1, new ItemStack(Items.OAK_PLANKS, 1));
    builder.setItem(0, record(helper, new Blueprint(2, 1, 2), "gametest_requests", builder));
    // Without energy nothing is built, so the requirements stay as they are.
    builder.getBattery().setEnergy(0);

    helper.runAfterDelay(20, () -> {
      int bricks = -1;
      int planks = -1;
      for (int i = 0; i < builder.getRequestsCount(); i++) {
        ItemStack request = builder.getRequest(i);
        if (request.is(Items.STONE_BRICKS)) bricks = i;
        if (request.is(Items.OAK_PLANKS)) planks = i;
      }
      check(helper, bricks >= 0 && planks >= 0, "The builder must ask for the bricks and the planks");
      check(helper, builder.getRequest(planks).getCount() == 1, "One of the two planks is already there");
      ItemStack rest = builder.offerItem(planks, new ItemStack(Items.OAK_PLANKS, 5));
      check(helper, rest.getCount() == 4, "Only the missing plank is taken, left " + rest);
      check(helper, builder.getRequest(planks).isEmpty(), "Nothing more is asked for once it is there");
      check(helper, builder.offerItem(bricks, new ItemStack(Items.STONE_BRICKS, 1)).isEmpty(), "The brick is taken whole");
      builder.getBattery().setEnergy(builder.getBattery().getMaxEnergyStored());
      helper.succeedWhen(() -> {
        helper.assertBlockPresent(Blocks.STONE_BRICKS, TARGET);
        helper.assertBlockPresent(Blocks.OAK_PLANKS, TARGET.offset(1, 0, 0));
        helper.assertBlockPresent(Blocks.OAK_PLANKS, TARGET.offset(0, 0, 1));
      });
    });
  }

  /**
   * Original BptBuilderBlueprint: a fluid source block costs a bucket's worth from the builder's tanks (filled by
   * pipes) or a full bucket. Before, a fluid block had no item and was built for free.
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 600)
  public void builderPlacesWaterFromItsTank(GameTestHelper helper) {
    clearTarget(helper);
    helper.setBlock(SOURCE, Blocks.WATER.defaultBlockState());
    helper.setBlock(SOURCE.offset(1, 0, 0), Blocks.STONE_BRICKS.defaultBlockState());
    helper.setBlock(SOURCE.offset(0, 0, 1), Blocks.STONE_BRICKS.defaultBlockState());
    helper.setBlock(SOURCE.offset(1, 0, 1), Blocks.STONE_BRICKS.defaultBlockState());
    BuilderBlockEntity builder = placeBuilder(helper);
    ItemStack stack = record(helper, new Blueprint(2, 1, 2), "gametest_water", builder);
    var water = new java.util.LinkedList<ItemStack>();
    new com.peco2282.bcreborn.api.blueprints.SchematicFluid(Blocks.WATER).getRequirementsForPlacement(context(helper), water);
    check(helper, water.size() == 1 && water.get(0).is(Items.WATER_BUCKET), "A water source costs a water bucket, got " + water);

    var tanks = builder.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER, Direction.UP)
      .orElseThrow(IllegalStateException::new);
    check(helper, tanks.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 2000),
      net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE) == 2000, "The builder's tanks take water");
    check(helper, tanks.drain(1000, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE).isEmpty(),
      "Nothing can be drained from a builder");
    builder.setItem(1, new ItemStack(Items.STONE_BRICKS, 3));
    builder.setItem(0, stack);

    helper.succeedWhen(() -> {
      helper.assertBlockPresent(Blocks.STONE_BRICKS, TARGET.offset(1, 0, 1));
      helper.assertTrue(helper.getLevel().getFluidState(helper.absolutePos(TARGET)).isSource(), "The water source must be built");
      helper.assertTrue(builder.getFluidTanks().stream().mapToInt(t -> t.getFluidAmount()).sum() == 1000,
        "One bucket's worth must come from the tank");
    });
  }

  /**
   * Original SchematicEngine: a survival builder builds a running, fuelled engine as an idle engine facing the same
   * way, for one engine item and without the fuel. Before, engines were creative only (generic block entity schematic).
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 600)
  public void builderBuildsEngineWithItsOrientation(GameTestHelper helper) {
    clearTarget(helper);
    for (int x = 0; x < 2; x++) {
      for (int z = 0; z < 2; z++) {
        helper.setBlock(SOURCE.offset(x, 0, z), Blocks.AIR.defaultBlockState());
      }
    }
    helper.setBlock(SOURCE, com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get().defaultBlockState()
      .setValue(com.peco2282.bcreborn.common.block.EngineBlock.FACING, Direction.EAST)
      .setValue(com.peco2282.bcreborn.common.block.EngineBlock.ACTIVE, true));
    var source = TestBlocks.be(helper, SOURCE, com.peco2282.bcreborn.energy.block.entity.StoneEngineBlockEntity.class);
    source.setItem(0, new ItemStack(Items.COAL, 5));
    BuilderBlockEntity builder = placeBuilder(helper);
    ItemStack stack = record(helper, new Blueprint(2, 1, 2), "gametest_engine", builder);

    builder.setItem(1, new ItemStack(com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get()));
    builder.setItem(0, stack);

    helper.succeedWhen(() -> {
      helper.assertBlockPresent(com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get(), TARGET);
      BlockState built = helper.getBlockState(TARGET);
      helper.assertTrue(built.getValue(com.peco2282.bcreborn.common.block.EngineBlock.FACING) == Direction.EAST,
        "The engine must face east like the original, got " + built);
      var engine = TestBlocks.be(helper, TARGET, com.peco2282.bcreborn.energy.block.entity.StoneEngineBlockEntity.class);
      helper.assertTrue(engine.getItem(0).isEmpty(), "The fuel must not be copied, got " + engine.getItem(0));
      helper.assertTrue(builder.getItem(0).isEmpty(), "The finished blueprint must leave the blueprint slot");
      // The finished blueprint moves to the first free slot, which the used engine item left.
      for (int slot = 1; slot < builder.getContainerSize(); slot++) {
        helper.assertFalse(builder.getItem(slot).is(com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get().asItem()),
          "The engine must cost the one engine item, left " + builder.getItem(slot) + " in slot " + slot);
      }
    });
  }

  /** The engine schematic turns sideways engines with the blueprint and leaves upright ones; creative stays creative. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void engineSchematicRotatesAndKeepsCreativeOnly(GameTestHelper helper) {
    var registry = com.peco2282.bcreborn.common.blueprint.SchematicRegistry.INSTANCE;
    var facing = com.peco2282.bcreborn.common.block.EngineBlock.FACING;
    for (Block block : new Block[]{CoreBlocks.WOODEN_ENGINE.get(), com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get(),
      com.peco2282.bcreborn.energy.EnergyBlocks.IRON_ENGINE.get()}) {
      var schematic = registry.createSchematicBlock(block.defaultBlockState().setValue(facing, Direction.EAST));
      check(helper, schematic instanceof com.peco2282.bcreborn.builders.schematics.SchematicEngine, block + " must use the engine schematic");
      check(helper, schematic.getBuildingPermission() == com.peco2282.bcreborn.api.blueprints.BuildingPermission.ALL,
        block + " must be buildable in survival");
      schematic.state = block.defaultBlockState().setValue(facing, Direction.EAST);
      schematic.rotateLeft(context(helper));
      check(helper, schematic.state.getValue(facing) == Direction.SOUTH, block + ": east turned like the positions must face south, got " + schematic.state);
      schematic.state = block.defaultBlockState().setValue(facing, Direction.UP);
      schematic.rotateLeft(context(helper));
      check(helper, schematic.state.getValue(facing) == Direction.UP, block + ": an upright engine must stay upright");
    }
    var creative = registry.createSchematicBlock(com.peco2282.bcreborn.energy.EnergyBlocks.CREATIVE_ENGINE.get().defaultBlockState());
    check(helper, creative.getBuildingPermission() == com.peco2282.bcreborn.api.blueprints.BuildingPermission.CREATIVE_ONLY,
      "The creative engine must stay creative only");
    helper.succeed();
  }

  /** Facings, gate and filler directions must turn the same way as the positions of a turned blueprint. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void blueprintTurnMovesAndFacesTheSameWay(GameTestHelper helper) {
    var context = context(helper);
    var origin = context.rotatePositionLeft(new com.peco2282.bcreborn.api.core.Position(0, 0, 0));
    for (Direction dir : Direction.Plane.HORIZONTAL) {
      var moved = context.rotatePositionLeft(new com.peco2282.bcreborn.api.core.Position(dir.getStepX(), 0, dir.getStepZ()));
      Direction expected = Direction.fromDelta((int) (moved.x - origin.x), 0, (int) (moved.z - origin.z));
      var state = Blocks.FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.FurnaceBlock.FACING, dir);
      var turned = com.peco2282.bcreborn.api.blueprints.SchematicBlock.turnLeft(state)
        .getValue(net.minecraft.world.level.block.FurnaceBlock.FACING);
      check(helper, turned == expected, "A block facing " + dir + " must turn to " + expected + ", got " + turned);
      var rotatable = new com.peco2282.bcreborn.api.blueprints.SchematicRotatableBlock(state);
      rotatable.rotateLeft(context);
      check(helper, rotatable.state.getValue(net.minecraft.world.level.block.FurnaceBlock.FACING) == expected,
        "The rotatable schematic must turn " + dir + " to " + expected);
      var action = com.peco2282.bcreborn.transport.TransportStatements.ACTION_PIPE_DIRECTION.get(dir).get();
      check(helper, action.rotateLeft() == com.peco2282.bcreborn.transport.TransportStatements.ACTION_PIPE_DIRECTION
        .get(expected).get(), "The pipe direction action must turn " + dir + " to " + expected);
    }
    // The centre parameter is a 3x3 grid (north-west first, row by row); the XZ one is west, east, north, south.
    var northWest = (com.peco2282.bcreborn.common.builder.patterns.PatternParameterCenter)
      new com.peco2282.bcreborn.common.builder.patterns.PatternParameterCenter(0).rotateLeft();
    check(helper, northWest.getDirection() == 2, "North-west must turn to north-east, got " + northWest.getDirection());
    var west = (com.peco2282.bcreborn.common.builder.patterns.PatternParameterXZDir)
      new com.peco2282.bcreborn.common.builder.patterns.PatternParameterXZDir(0).rotateLeft();
    check(helper, west.getDirection() == 2, "West must turn to north, got " + west.getDirection());
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void blueprintLibrarySurvivesRefresh(GameTestHelper helper) {
    Template template = new Template(1, 1, 1);
    template.id.name = "gametest_refresh";
    template.author = "GameTest";
    BCRebornBuilders.getServerDB().add(template.id, template.getNBT());
    BCRebornBuilders.getServerDB().refresh();
    check(helper, BCRebornBuilders.getServerDB().exists(template.id),
      "A stored blueprint must be written to disk and found again after a refresh (save() never wrote the file)");
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void builderWithoutBlueprintIsIdle(GameTestHelper helper) {
    helper.setBlock(new BlockPos(1, 1, 1), BuildersBlock.BUILDER.get().defaultBlockState());
    BuilderBlockEntity builder = TestBlocks.be(helper, new BlockPos(1, 1, 1), BuilderBlockEntity.class);
    builder.setItem(0, new ItemStack(BuildersItems.BLUEPRINT_TEMPLATE.get()));
    helper.runAfterDelay(3, () -> {
      check(helper, builder.getBlueprint() == null && !builder.getBox().isInitialized(),
        "A blank blueprint item has nothing to build");
      check(helper, builder.getItem(0).isEmpty() && builder.getItem(1).is(BuildersItems.BLUEPRINT_TEMPLATE.get()),
        "Original iterateBpt(): with nothing to build the blueprint moves to the first free slot");
      helper.succeed();
    });
  }

  /**
   * Original TileBuilder.PathIterator: with path markers next to the builder, the template is built again and
   * again along the path. The markers run east from next to the builder; the copies are 2 wide, so they land
   * 3 blocks apart.
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 1200)
  public void builderRepeatsTemplateAlongPathMarkers(GameTestHelper helper) {
    BlockPos first = BUILDER.offset(0, 0, 1);
    BlockPos last = first.offset(6, 0, 0);
    for (int x = 0; x < 2; x++) {
      for (int z = 0; z < 2; z++) {
        helper.setBlock(SOURCE.offset(x, 0, z), Blocks.COBBLESTONE.defaultBlockState());
      }
    }
    BlockState marker = CoreBlocks.PATH_MARKER.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP);
    // Markers need a block to stand on, or they pop off at the next neighbour update.
    helper.setBlock(first.below(), Blocks.STONE.defaultBlockState());
    helper.setBlock(last.below(), Blocks.STONE.defaultBlockState());
    helper.setBlock(first, marker);
    helper.setBlock(last, marker);
    PathMarkerBlockEntity start = TestBlocks.be(helper, first, PathMarkerBlockEntity.class);
    start.createAndConnect(TestBlocks.be(helper, last, PathMarkerBlockEntity.class));
    check(helper, start.getPath().size() == 2, "The two markers must form a path");

    BuilderBlockEntity builder = placeBuilder(helper);
    ItemStack stack = record(helper, new Template(2, 1, 2), "gametest_path_template", builder);
    builder.setItem(1, new ItemStack(Items.DIRT, 64));
    builder.setItem(0, stack);

    // The template sits at +2/+2 from its origin (see record()); the origin walks from `first` towards `last`.
    BlockPos copy = first.offset(2, 0, 2);
    helper.succeedWhen(() -> {
      helper.assertBlockNotPresent(CoreBlocks.PATH_MARKER.get(), first);
      helper.assertBlockNotPresent(CoreBlocks.PATH_MARKER.get(), last);
      // Original createLasersForPath(): one stripes laser between the centres of the two markers.
      var lasers = builder.getPathLasers();
      helper.assertTrue(lasers.size() == 1 && lasers.get(0).kind == com.peco2282.bcreborn.common.LaserKind.Stripes
          && java.util.Set.of(lasers.get(0).tail.toBlockPos(), lasers.get(0).head.toBlockPos())
          .equals(java.util.Set.of(helper.absolutePos(first), helper.absolutePos(last))),
        "The builder must draw a laser along its path, got " + lasers);
      for (int n = 0; n < 3; n++) {
        for (int x = 0; x < 2; x++) {
          for (int z = 0; z < 2; z++) {
            helper.assertBlockPresent(Blocks.DIRT, copy.offset(n * 3 + x, 0, z));
          }
        }
        if (n < 2) helper.assertBlockPresent(Blocks.AIR, copy.offset(n * 3 + 2, 0, 0));
      }
      helper.assertTrue(builder.getItem(0).isEmpty(), "The template must leave the blueprint slot at the end of the path");
      helper.assertTrue(builder.isDone(), "The builder must be done");
    });
  }
}
