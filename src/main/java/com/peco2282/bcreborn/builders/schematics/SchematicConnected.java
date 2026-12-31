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
import com.peco2282.bcreborn.api.blueprints.SchematicBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

/**
 * Fences, panes, bars and walls. In 1.7.10 their connections were not part of the metadata but followed the
 * neighbours: they are neither compared nor copied, but worked out where the block is put.
 */
public class SchematicConnected extends SchematicBlock {
  @Override
  protected void setBlockInWorld(IBuilderContext context, int x, int y, int z) {
    BlockPos pos = new BlockPos(x, y, z);
    context.world().setBlock(pos, Block.updateFromNeighbourShapes(state, context.world(), pos), 3);
  }

  @Override
  public boolean isAlreadyBuilt(IBuilderContext context, int x, int y, int z) {
    return isBlock(context, x, y, z, state.getBlock());
  }
}
