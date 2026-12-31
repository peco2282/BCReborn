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
package com.peco2282.bcreborn.builders.schematics;

import com.peco2282.bcreborn.api.blueprints.IBuilderContext;
import com.peco2282.bcreborn.common.builder.schematics.SchematicBlockFloored;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedList;

public class SchematicSeeds extends SchematicBlockFloored {
  public Item seeds;

  public SchematicSeeds(Item seeds) {
    this.seeds = seeds;
  }

  @Override
  public void getRequirementsForPlacement(IBuilderContext context, LinkedList<ItemStack> requirements) {
    requirements.add(new ItemStack(seeds));
  }

  @Override
  public void storeRequirements(IBuilderContext context, int x, int y, int z) {

  }

  @Override
  public void placeInWorld(IBuilderContext context, int x, int y, int z, LinkedList<ItemStack> stacks) {
    context.world().setBlock(new BlockPos(x, y, z), state.getBlock().defaultBlockState(), 3);
  }

  /** Original: any state of the block counts as built; its state changes on its own (age). */
  @Override
  public boolean isAlreadyBuilt(IBuilderContext context, int x, int y, int z) {
    return isBlock(context, x, y, z, state.getBlock());
  }
}
