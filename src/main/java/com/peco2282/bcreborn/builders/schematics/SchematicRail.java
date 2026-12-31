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

import net.minecraft.world.item.ItemStack;
import java.util.LinkedList;
import com.peco2282.bcreborn.api.blueprints.IBuilderContext;
import com.peco2282.bcreborn.common.builder.schematics.SchematicBlockFloored;
import net.minecraft.core.BlockPos;


public class SchematicRail extends SchematicBlockFloored {
  @Override
  public void postProcessing(IBuilderContext context, int x, int y, int z) {
    context.world().setBlock(new BlockPos(x, y, z), state, 3);
  }

  /** Original: any state of the block counts as built; its state changes on its own (shape and power). */
  @Override
  public boolean isAlreadyBuilt(IBuilderContext context, int x, int y, int z) {
    return isBlock(context, x, y, z, state.getBlock());
  }

  /** Original: a flat rail first; a slope would pop off while its neighbours are not there yet. */
  @Override
  public void placeInWorld(IBuilderContext context, int x, int y, int z, LinkedList<ItemStack> stacks) {
    context.world().setBlock(new BlockPos(x, y, z), state.getBlock().defaultBlockState(), 3);
  }
}
