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

public class SchematicTripWireHook extends SchematicBlock {

  /** Original: any state of the block counts as built; its state changes on its own (attached and powered). */
  @Override
  public boolean isAlreadyBuilt(IBuilderContext context, int x, int y, int z) {
    return isBlock(context, x, y, z, state.getBlock());
  }
}
