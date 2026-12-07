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
package com.peco2282.bcreborn.transport.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Lookups shared by the GameTests. */
public final class TestBlocks {
  private TestBlocks() {
  }

  /**
   * The block entity of {@code type} at {@code pos} (relative to the test). A missing or different one fails the
   * test instead of handing a null to it.
   */
  public static <T> T be(GameTestHelper helper, BlockPos pos, Class<T> type) {
    BlockEntity blockEntity = helper.getBlockEntity(pos);
    if (!type.isInstance(blockEntity)) {
      throw new GameTestAssertException("Expected a " + type.getSimpleName() + " at " + pos + ", found " + blockEntity);
    }
    return type.cast(blockEntity);
  }

  /**
   * A value the test needs, such as the energy module of an energy pipe. A missing one fails the test instead of
   * throwing a NullPointerException.
   */
  public static <T> T req(@org.jetbrains.annotations.Nullable T value) {
    if (value == null) throw new GameTestAssertException("A value the test needs is missing");
    return value;
  }
}
