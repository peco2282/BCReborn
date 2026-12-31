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
package com.peco2282.bcreborn.common.builder.schematics;

import com.google.common.collect.Sets;
import com.peco2282.bcreborn.api.blueprints.IBuilderContext;
import com.peco2282.bcreborn.api.blueprints.SchematicBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Set;

public class SchematicWallSide extends SchematicBlock {
  @Override
  public Set<BlockPos> getPrerequisiteBlocks(IBuilderContext context) {
    // Original metadata 5 / 6 and 0 / 7: on the floor or the ceiling. A torch on the floor has no direction at all.
    Direction side = Direction.DOWN;
    if (state.hasProperty(BlockStateProperties.ATTACH_FACE)
      && state.getValue(BlockStateProperties.ATTACH_FACE) != AttachFace.WALL) {
      side = state.getValue(BlockStateProperties.ATTACH_FACE) == AttachFace.CEILING ? Direction.UP : Direction.DOWN;
    } else if (state.hasProperty(BlockStateProperties.FACING)) {
      side = state.getValue(BlockStateProperties.FACING).getOpposite();
    } else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
      side = state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
    }

    return Sets.newHashSet(RELATIVE_INDEXES[side.get3DDataValue()]);
  }
}
