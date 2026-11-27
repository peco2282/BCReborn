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
import com.peco2282.bcreborn.api.blueprints.SchematicBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;

import java.util.LinkedList;

public class SchematicSign extends SchematicBlockEntity {

  boolean isWall;

  public SchematicSign(boolean isWall) {
    this.isWall = isWall;
  }

  @Override
  public void getRequirementsForPlacement(IBuilderContext context, LinkedList<ItemStack> requirements) {
    // The sign item of this wood (the wall sign shares the item of its standing sign).
    requirements.add(new ItemStack(state.getBlock().asItem()));
  }

  @Override
  public void storeRequirements(IBuilderContext context, int x, int y, int z) {
    // cancel requirements reading
  }

  @Override
  public void rotateLeft(IBuilderContext context) {
    state = state.rotate(Rotation.COUNTERCLOCKWISE_90);
  }
}
