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
package com.peco2282.bcreborn.common.block.entity;

import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Creates the block entity types of every module. Mod block entities have no data fixer type, so the type is
 * created with none, as {@code BlockEntityType.Builder.build(null)} does.
 */
public final class BlockEntityTypeFactory {
  private BlockEntityTypeFactory() {
  }

  public static <T extends BlockEntity> BlockEntityType<T> create(BlockEntityType.BlockEntitySupplier<T> supplier,
                                                                  Set<Block> validBlocks) {
    // Vanilla's package default marks the data fixer type non-null, but the constructor accepts null for blocks
    // without a fixer (every mod block entity), which is how vanilla's own Builder is used by mods.
    //noinspection DataFlowIssue
    return new BlockEntityType<>(supplier, validBlocks, null);
  }

  public static <T extends BlockEntity> BlockEntityType<T> create(BlockEntityType.BlockEntitySupplier<T> supplier,
                                                                  Block... validBlocks) {
    return create(supplier, Set.copyOf(java.util.Arrays.asList(validBlocks)));
  }
}
