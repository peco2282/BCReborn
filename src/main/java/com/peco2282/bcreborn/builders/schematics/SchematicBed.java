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
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.util.LinkedList;

public class SchematicBed extends SchematicBlock {

  @Override
  public void getRequirementsForPlacement(IBuilderContext context, LinkedList<ItemStack> requirements) {
    if (state.getValue(BedBlock.PART) == BedPart.FOOT) {
      // The bed of this colour.
      requirements.add(new ItemStack(state.getBlock().asItem()));
    }
  }

  @Override
  public void storeRequirements(IBuilderContext context, int x, int y, int z) {
    // cancel requirements reading
  }

  @Override
  public void rotateLeft(IBuilderContext context) {
    state = state.rotate(Rotation.COUNTERCLOCKWISE_90);
  }

  @Override
  public void placeInWorld(IBuilderContext context, int x, int y, int z, LinkedList<ItemStack> stacks) {
    // Original SchematicBed: the foot is built and places the head too (the head itself is never built).
    BlockPos foot = new BlockPos(x, y, z);
    context.world().setBlock(foot, state, 3);
    BlockPos head = foot.relative(state.getValue(BedBlock.FACING));
    context.world().setBlock(head, state.setValue(BedBlock.PART, BedPart.HEAD), 3);
  }

  @Override
  public boolean doNotBuild() {
    return state.getValue(BedBlock.PART) == BedPart.HEAD;
  }
}
