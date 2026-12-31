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
import net.minecraft.world.item.ItemStack;

import java.util.LinkedList;

public class SchematicGlassPane extends SchematicBlock {

  @Override
  public void getRequirementsForPlacement(IBuilderContext context, LinkedList<ItemStack> requirements) {
    requirements.add(new ItemStack(state.getBlock()));
  }

  @Override
  public void storeRequirements(IBuilderContext context, int x, int y, int z) {

  }

  @Override
  public BuildingStage getBuildStage() {
    return BuildingStage.STANDALONE;
  }

  /** Original: any state of the block counts as built; its state changes on its own (connections). */
  @Override
  public boolean isAlreadyBuilt(IBuilderContext context, int x, int y, int z) {
    return isBlock(context, x, y, z, state.getBlock());
  }
}
