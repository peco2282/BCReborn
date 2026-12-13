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
package com.peco2282.bcreborn.transport.pipe.behaviour;

import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import net.minecraft.core.Direction;
import net.minecraftforge.fluids.FluidStack;

/**
 * 流体パイプ固有の振る舞いを定義するインターフェース
 */
public interface FluidPipeBehaviour extends PipeBehaviour {
  /**
   * 流体がパイプを通過する時の処理
   */
  default void onFluidPassed(PipeBlockEntity pipe, FluidStack stack) {
  }

  /**
   * 指定方向への流体出力が許可されているか。
   * デフォルトは全方向許可。Iron Fluid Pipe などで方向制限に使用する。
   */
  default boolean canOutputFluid(PipeBlockEntity pipe, Direction dir) {
    return true;
  }

  /**
   * Original {@code PipeEventFluid.FindDest}: the output sides for {@code fluid} out of {@code candidates}, with a
   * weight each (a share of the flow). The default keeps every candidate with weight 1.
   */
  default java.util.Map<Direction, Integer> findDestinations(PipeBlockEntity pipe, FluidStack fluid, java.util.List<Direction> candidates) {
    java.util.Map<Direction, Integer> result = new java.util.EnumMap<>(Direction.class);
    for (Direction dir : candidates) result.put(dir, 1);
    return result;
  }
}
