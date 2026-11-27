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

public class SchematicSkull extends SchematicBlockEntity {

  @Override
  public void rotateLeft(IBuilderContext context) {
    // The original turned the tile's "Rot" by four sixteenths; 1.20 keeps the rotation (floor skulls) or the facing
    // (wall skulls) in the block state.
    state = state.rotate(net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90);
  }

}
