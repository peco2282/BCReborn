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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SnowLayerBlock;

/** Snow layers cost one item each (they drop nothing without a shovel). */
public class SchematicSnowLayer extends SchematicBlockFloored {
  @Override
  public void storeRequirements(IBuilderContext context, int x, int y, int z) {
    storedRequirements = new ItemStack[]{new ItemStack(state.getBlock(), state.getValue(SnowLayerBlock.LAYERS))};
  }
}
