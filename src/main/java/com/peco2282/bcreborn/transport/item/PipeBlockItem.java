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
package com.peco2282.bcreborn.transport.item;

import com.peco2282.bcreborn.api.transport.IItemPipe;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

/** The item of a pipe (original {@code ItemPipe}): machines open no screen for it, so the pipe goes next to them. */
public class PipeBlockItem extends BlockItem implements IItemPipe {
  public PipeBlockItem(Block block, Properties properties) {
    super(block, properties);
  }
}
