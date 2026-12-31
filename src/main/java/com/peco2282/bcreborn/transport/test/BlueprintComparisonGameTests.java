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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import com.peco2282.bcreborn.BCRebornBuilders;
import com.peco2282.bcreborn.api.blueprints.MappingRegistry;
import com.peco2282.bcreborn.api.blueprints.SchematicBlock;
import com.peco2282.bcreborn.builders.BuildersBlock;
import com.peco2282.bcreborn.builders.block.entity.BuilderBlockEntity;
import com.peco2282.bcreborn.common.Box;
import com.peco2282.bcreborn.common.block.BuildCraftBlock;
import com.peco2282.bcreborn.common.blueprint.Blueprint;
import com.peco2282.bcreborn.common.blueprint.BptContext;
import com.peco2282.bcreborn.common.blueprint.SchematicRegistry;
import com.peco2282.bcreborn.common.builder.schematics.SchematicIgnore;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import java.util.LinkedList;
import java.util.List;

/** Differences to the original blueprints found by the second comparison (2026-12-31). */
@GameTestHolder(BCRebornTransport.MODID)
public class BlueprintComparisonGameTests {
  private static final BlockPos CENTER = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("false, _ -> fail")
  private static void check(boolean condition, String message) {
    if (!condition) throw new GameTestAssertException(message);
  }

  private static BptContext context(GameTestHelper helper, BlockPos abs) {
    return new BptContext(helper.getLevel(), new Box(abs, abs), new MappingRegistry());
  }

  private static SchematicBlock schematic(BlockState state) {
    SchematicBlock schematic = SchematicRegistry.INSTANCE.createSchematicBlock(state);
    schematic.state = state;
    return schematic;
  }

  /** The state a recorded {@code state} has after the Builder put it at CENTER. */
  private static BlockState built(GameTestHelper helper, BlockState state) {
    BlockPos abs = helper.absolutePos(CENTER);
    schematic(state).placeInWorld(context(helper, abs), abs.getX(), abs.getY(), abs.getZ(), new LinkedList<>());
    return helper.getBlockState(CENTER);
  }

  /** What the block at CENTER costs in a blueprint. */
  private static List<ItemStack> cost(GameTestHelper helper, BlockState state) {
    helper.setBlock(CENTER, state);
    BlockPos abs = helper.absolutePos(CENTER);
    BptContext context = context(helper, abs);
    SchematicBlock schematic = schematic(state);
    schematic.initializeFromObjectAt(context, abs.getX(), abs.getY(), abs.getZ());
    schematic.storeRequirements(context, abs.getX(), abs.getY(), abs.getZ());
    LinkedList<ItemStack> items = new LinkedList<>();
    schematic.getRequirementsForPlacement(context, items);
    return items;
  }

  private static void build(GameTestHelper helper, String name, ItemStack material, BlockState support, BlockPos supportAt,
                            BlockState state, BlockPos at) {
    BlockPos source = new BlockPos(8, 2, 8);
    BlockPos target = new BlockPos(3, 2, 3);
    helper.setBlock(source.offset(supportAt), support);
    helper.setBlock(source.offset(at), state);
    helper.setBlock(new BlockPos(1, 2, 1), BuildersBlock.BUILDER.get().defaultBlockState()
      .setValue(BuildCraftBlock.HORIZONTAL_FACING, Direction.WEST));
    BuilderBlockEntity builder = TestBlocks.be(helper, new BlockPos(1, 2, 1), BuilderBlockEntity.class);
    builder.getBattery().setEnergy(builder.getBattery().getMaxEnergyStored());
    BlockPos min = helper.absolutePos(source);
    Blueprint bpt = new Blueprint(2, 3, 3);
    BptContext context = bpt.getContext(helper.getLevel(), new Box(min, min.offset(1, 2, 2)));
    for (BlockPos pos : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(1, 2, 2))) {
      bpt.readFromWorld(context, builder, min.getX() + pos.getX(), min.getY() + pos.getY(), min.getZ() + pos.getZ());
    }
    bpt.anchorX = 1 - target.getX();
    bpt.anchorY = 2 - target.getY();
    bpt.anchorZ = 1 - target.getZ();
    bpt.id.name = name;
    bpt.author = "GameTest";
    BCRebornBuilders.getServerDB().add(bpt.id, bpt.getNBT());
    builder.setItem(1, material);
    builder.setItem(2, new ItemStack(support.getBlock(), 4));
    builder.setItem(0, bpt.getStack());
    helper.succeedWhen(() -> {
      helper.assertBlockPresent(state.getBlock(), target.offset(at));
      helper.assertTrue(builder.getItem(0).isEmpty(), "The finished blueprint must leave the slot");
    });
  }

  /** Original SchematicWallSide: a torch on the floor waits for the block below it, not for the air above. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "quarry_13x8x13", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 600)
  public void builderPutsATorchOnTheFloor(GameTestHelper helper) {
    build(helper, "gametest_torch", new ItemStack(Items.TORCH, 2), Blocks.STONE_BRICKS.defaultBlockState(), BlockPos.ZERO,
      Blocks.TORCH.defaultBlockState(), BlockPos.ZERO.above());
  }

  /** A lever on the floor waits for the block below it. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "quarry_13x8x13", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 600)
  public void builderPutsALeverOnTheFloor(GameTestHelper helper) {
    build(helper, "gametest_lever", new ItemStack(Items.LEVER, 2), Blocks.STONE_BRICKS.defaultBlockState(), BlockPos.ZERO,
      Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR), BlockPos.ZERO.above());
  }

  /** A ladder waits for the block it hangs on. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "quarry_13x8x13", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 600)
  public void builderPutsALadderOnAWall(GameTestHelper helper) {
    build(helper, "gametest_ladder", new ItemStack(Items.LADDER, 2), Blocks.STONE_BRICKS.defaultBlockState(), BlockPos.ZERO,
      Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), BlockPos.ZERO.south());
  }

  /** Ores: no block for the price of what it drops. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void oresAreNotMultiplied(GameTestHelper helper) {
    for (Block ore : new Block[]{Blocks.IRON_ORE, Blocks.GOLD_ORE, Blocks.COPPER_ORE, Blocks.DEEPSLATE_IRON_ORE}) {
      var cost = cost(helper, ore.defaultBlockState());
      check(cost.size() == 1 && cost.get(0).is(ore.asItem()), ore + " must cost the ore, costs " + cost);
    }
    check(built(helper, Blocks.DIAMOND_ORE.defaultBlockState()).is(Blocks.STONE), "Diamond ore is built as stone");
    check(built(helper, Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState()).is(Blocks.DEEPSLATE), "Deepslate ore is built as deepslate");
    helper.succeed();
  }

  /** Original SchematicMetadataMask clears the decay bit. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void builtLeavesDoNotDecay(GameTestHelper helper) {
    BlockState leaves = built(helper, Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, false));
    check(leaves.is(Blocks.OAK_LEAVES) && leaves.getValue(BlockStateProperties.PERSISTENT), "The leaves must stay");
    helper.succeed();
  }

  /** Connections follow the neighbours at the new place. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void fencesConnectToWhatIsThere(GameTestHelper helper) {
    helper.setBlock(CENTER.east(), Blocks.STONE);
    BlockState fence = built(helper, Blocks.OAK_FENCE.defaultBlockState().setValue(BlockStateProperties.WEST, true));
    check(fence.getValue(BlockStateProperties.EAST) && !fence.getValue(BlockStateProperties.WEST), "The fence joins the stone only");
    BlockPos abs = helper.absolutePos(CENTER);
    for (Block block : new Block[]{Blocks.OAK_FENCE, Blocks.COBBLESTONE_WALL, Blocks.IRON_BARS}) {
      helper.setBlock(CENTER, Block.updateFromNeighbourShapes(block.defaultBlockState(), helper.getLevel(), abs));
      check(schematic(block.defaultBlockState()).isAlreadyBuilt(context(helper, abs), abs.getX(), abs.getY(), abs.getZ()),
        block + " counts as built, however it is connected");
    }
    helper.succeed();
  }

  /** 1.7.10 Blocks.snow is the full block; the layers are built. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void snowLayersAreBuilt(GameTestHelper helper) {
    check(schematic(Blocks.SNOW_BLOCK.defaultBlockState()) instanceof SchematicIgnore, "The snow block is ignored");
    helper.setBlock(CENTER.below(), Blocks.STONE);
    var cost = cost(helper, Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 3));
    check(cost.size() == 1 && cost.get(0).is(Items.SNOW) && cost.get(0).getCount() == 3, "Three layers cost three, got " + cost);
    helper.succeed();
  }
}
