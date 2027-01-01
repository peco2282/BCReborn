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
package com.peco2282.bcreborn.api.blueprints;

import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.TurtleEggBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * What a block holds according to its state alone, on top of the block itself: the water of a waterlogged block, the
 * lava of a cauldron, more than one egg. A blueprint copies the whole state, so a Builder has to be given these items
 * too. 1.7.10 kept almost no contents in metadata, so the original has nothing like it.
 * <p>
 * Another mod can {@link #register} its own blocks. Items that the block drops are requirements already and must not
 * be listed again.
 */
public final class BlockStateContents {
  private static final Map<Block, Function<BlockState, List<ItemStack>>> CONTENTS = new ConcurrentHashMap<>();

  static {
    register(Blocks.LAVA_CAULDRON, state -> List.of(new ItemStack(Items.LAVA_BUCKET)));
    register(Blocks.WATER_CAULDRON, state -> cauldron(state, Items.WATER_BUCKET));
    register(Blocks.POWDER_SNOW_CAULDRON, state -> cauldron(state, Items.POWDER_SNOW_BUCKET));
    register(Blocks.TURTLE_EGG, state -> items(Items.TURTLE_EGG, state.getValue(TurtleEggBlock.EGGS) - 1));
    register(Blocks.RESPAWN_ANCHOR, state -> items(Items.GLOWSTONE, state.getValue(RespawnAnchorBlock.CHARGE)));
    register(Blocks.END_PORTAL_FRAME, state -> items(Items.ENDER_EYE, state.getValue(EndPortalFrameBlock.HAS_EYE) ? 1 : 0));
    register(Blocks.COMPOSTER, state -> items(Items.BONE_MEAL, state.getValue(ComposterBlock.LEVEL) == ComposterBlock.READY ? 1 : 0));
  }

  private BlockStateContents() {
  }

  /** Sets what a block holds in each of its states; an empty list for a state without contents. */
  public static void register(Block block, Function<BlockState, List<ItemStack>> contents) {
    CONTENTS.put(block, contents);
  }

  /** The items a Builder needs for the state, besides the block. */
  public static List<ItemStack> get(BlockState state) {
    List<ItemStack> contents = new ArrayList<>();
    Block block = state.getBlock();
    Function<BlockState, List<ItemStack>> registered = CONTENTS.get(block);
    if (registered != null) {
      for (ItemStack stack : registered.apply(state)) contents.add(stack.copy());
    } else if (block instanceof CandleCakeBlock) {
      contents.add(new ItemStack(Items.CAKE)); // the candle is its drop
    } else if (block instanceof BeehiveBlock) {
      contents.addAll(items(Items.HONEYCOMB, state.getValue(BeehiveBlock.HONEY_LEVEL) == BeehiveBlock.MAX_HONEY_LEVELS ? 3 : 0));
    } else if (block instanceof VineBlock || block instanceof MultifaceBlock) {
      int faces = 0;
      for (Direction side : Direction.values()) {
        var property = PipeBlock.PROPERTY_BY_DIRECTION.get(side);
        if (state.hasProperty(property) && state.getValue(property)) faces++;
      }
      contents.addAll(items(block.asItem(), faces - 1));
    }

    FluidState fluid = state.getFluidState();
    if (fluid.isSource() && !(block instanceof LiquidBlock)) {
      contents.addAll(items(fluid.getType().getBucket(), 1));
    }
    return contents;
  }

  /** A cauldron that is not full still costs the whole bucket: there is no item for a part of one. */
  private static List<ItemStack> cauldron(BlockState state, Item bucket) {
    return items(bucket, state.getValue(LayeredCauldronBlock.LEVEL) > 0 ? 1 : 0);
  }

  private static List<ItemStack> items(Item item, int count) {
    return count > 0 && item != Items.AIR ? List.of(new ItemStack(item, count)) : List.of();
  }
}
