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
import net.minecraft.world.item.ItemStack;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class SchematicMetadataMask extends SchematicBlock {

  public SchematicMetadataMask(int mask) {
  }

  @Override
  public void storeRequirements(IBuilderContext context, int x, int y, int z) {
    storedRequirements = new ItemStack[1];
    storedRequirements[0] = new ItemStack(state.getBlock());
  }

  /** Original {@code meta &= 3} clears the decay bit: the leaves stay, also where the trunk is not built (yet). */
  @Override
  protected void setBlockInWorld(IBuilderContext context, int x, int y, int z) {
    BlockState placed = state.hasProperty(BlockStateProperties.PERSISTENT)
      ? state.setValue(BlockStateProperties.PERSISTENT, true) : state;
    context.world().setBlock(new BlockPos(x, y, z), placed, 3);
  }

  @Override
  public boolean isAlreadyBuilt(IBuilderContext context, int x, int y, int z) {
    BlockState worldState = context.world().getBlockState(new BlockPos(x, y, z));
    return state.getBlock() == worldState.getBlock();
  }
}
