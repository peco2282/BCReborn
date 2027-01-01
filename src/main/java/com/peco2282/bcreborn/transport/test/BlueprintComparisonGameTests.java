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

  /** The lava of a cauldron is a material of its own: without the bucket nothing is built. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "quarry_13x8x13", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 900)
  public void builderNeedsTheLavaOfACauldron(GameTestHelper helper) {
    build(helper, "gametest_lava_cauldron", new ItemStack(Items.CAULDRON), Blocks.STONE_BRICKS.defaultBlockState(), BlockPos.ZERO,
      Blocks.LAVA_CAULDRON.defaultBlockState(), BlockPos.ZERO.above());
    BlockPos target = new BlockPos(3, 3, 3);
    helper.runAfterDelay(300, () -> {
      helper.assertBlockPresent(Blocks.STONE_BRICKS, target.below());
      helper.assertBlockNotPresent(Blocks.LAVA_CAULDRON, target);
      BuilderBlockEntity builder = TestBlocks.be(helper, new BlockPos(1, 2, 1), BuilderBlockEntity.class);
      builder.getBattery().setEnergy(builder.getBattery().getMaxEnergyStored());
      builder.setItem(3, new ItemStack(Items.LAVA_BUCKET));
    });
 }

  /** What the state of a block holds is asked for, also where the schematic has its own list of materials. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void contentsOfBlockStatesAreMaterials(GameTestHelper helper) {
    BlockState stairs = Blocks.OAK_STAIRS.defaultBlockState();
    expect(helper, stairs);
    expect(helper, stairs.setValue(BlockStateProperties.WATERLOGGED, true), new ItemStack(Items.WATER_BUCKET));
    expect(helper, Blocks.WATER.defaultBlockState());
    expect(helper, Blocks.CAULDRON.defaultBlockState());
    expect(helper, Blocks.POWDER_SNOW_CAULDRON.defaultBlockState(), new ItemStack(Items.POWDER_SNOW_BUCKET));
    expect(helper, Blocks.TURTLE_EGG.defaultBlockState());
    expect(helper, Blocks.TURTLE_EGG.defaultBlockState().setValue(BlockStateProperties.EGGS, 4), new ItemStack(Items.TURTLE_EGG, 3));
    expect(helper, Blocks.RESPAWN_ANCHOR.defaultBlockState().setValue(BlockStateProperties.RESPAWN_ANCHOR_CHARGES, 2), new ItemStack(Items.GLOWSTONE, 2));
    expect(helper, Blocks.CANDLE_CAKE.defaultBlockState(), new ItemStack(Items.CAKE));

    com.peco2282.bcreborn.common.builder.BuildingSlotBlock slot = new com.peco2282.bcreborn.common.builder.BuildingSlotBlock();
    slot.schematic = schematic(stairs.setValue(BlockStateProperties.WATERLOGGED, true));
    var needed = slot.getRequirements(context(helper, helper.absolutePos(new BlockPos(1, 2, 1))));
    helper.assertTrue(needed.size() == 2 && needed.get(0).is(Items.OAK_STAIRS) && needed.get(1).is(Items.WATER_BUCKET),
      "Waterlogged stairs need stairs and water, got " + needed);
    helper.succeed();
  }

  private static void expect(GameTestHelper helper, BlockState state, ItemStack... contents) {
    var found = com.peco2282.bcreborn.api.blueprints.BlockStateContents.get(state);
    boolean same = found.size() == contents.length;
    for (int i = 0; same && i < contents.length; i++) same = ItemStack.matches(found.get(i), contents[i]);
    helper.assertTrue(same, state + " must hold " + java.util.Arrays.toString(contents) + ", got " + found);
  }

  /** A slot a robot cannot reach is given back: the others come first, and its materials survive a save. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "quarry_13x8x13", templateNamespace = BCRebornTransport.MODID)
  public void unreachableSlotsComeLast(GameTestHelper helper) {
    BlockPos source = new BlockPos(8, 2, 8);
    helper.setBlock(source, Blocks.GOLD_BLOCK);
    helper.setBlock(source.east(), Blocks.GOLD_BLOCK);
    BlockPos min = helper.absolutePos(source);
    helper.setBlock(new BlockPos(1, 2, 1), BuildersBlock.BUILDER.get());
    BuilderBlockEntity builder = TestBlocks.be(helper, new BlockPos(1, 2, 1), BuilderBlockEntity.class);
    Blueprint bpt = new Blueprint(2, 1, 1);
    BptContext context = bpt.getContext(helper.getLevel(), new Box(min, min.east()));
    bpt.readFromWorld(context, builder, min.getX(), min.getY(), min.getZ());
    bpt.readFromWorld(context, builder, min.getX() + 1, min.getY(), min.getZ());
    BlockPos to = helper.absolutePos(new BlockPos(3, 2, 3));
    var first = new com.peco2282.bcreborn.common.blueprint.BptBuilderBlueprint(bpt, helper.getLevel(), to.getX(), to.getY(), to.getZ());
    var slot = TestBlocks.req(first.reserveNextSlot(helper.getLevel()));
    slot.addStackConsumed(new ItemStack(Items.GOLD_BLOCK));
    first.postponeSlot(slot);
    var next = TestBlocks.req(first.reserveNextSlot(helper.getLevel()));
    helper.assertTrue(next != slot, "Another slot must come first");
    // The end of the list gives null once, then it starts over.
    var again = first.reserveNextSlot(helper.getLevel());
    if (again == null) again = first.reserveNextSlot(helper.getLevel());
    helper.assertTrue(again == slot, "The postponed slot comes after it");
    helper.assertTrue(slot.postponed && slot.stackConsumed.size() == 1, "It must still be paid for");

    first.postponeSlot(slot);
    net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
    first.saveBuildStateToNBT(saved, builder);
    var loaded = new com.peco2282.bcreborn.common.blueprint.BptBuilderBlueprint(bpt, helper.getLevel(), to.getX(), to.getY(), to.getZ());
    loaded.loadBuildStateToNBT(saved, builder);
    int paid = 0;
    for (int i = 0; i < 5; i++) {
      var reserved = loaded.reserveNextSlot(helper.getLevel());
      if (reserved != null && reserved.stackConsumed != null) paid++;
    }
    helper.assertTrue(paid == 1, "One slot must be paid for after loading, found " + paid);
    helper.succeed();
  }
}
