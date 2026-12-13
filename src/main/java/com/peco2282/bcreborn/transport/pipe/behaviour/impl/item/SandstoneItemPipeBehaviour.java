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
package com.peco2282.bcreborn.transport.pipe.behaviour.impl.item;

import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.TravelingItem;
import com.peco2282.bcreborn.transport.pipe.behaviour.ItemPipeBehaviour;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 砂岩アイテムパイプの振る舞い
 * 他のパイプとは接続するが、チェストや機械などのインベントリには接続しない。
 * 配管だけを通したい場所に使う中継専用パイプ。
 */
public class SandstoneItemPipeBehaviour implements ItemPipeBehaviour {

  public static final SandstoneItemPipeBehaviour INSTANCE = new SandstoneItemPipeBehaviour();

  private SandstoneItemPipeBehaviour() {
  }

  @Override
  public boolean canConnectTo(PipeBlockEntity pipe, Direction dir, BlockState neighbor) {
    // パイプ同士の接続のみ許可。インベントリ（機械・チェスト等）には接続しない。
    return neighbor.getBlock() instanceof PipeBlock;
  }

  @Override
  public void adjustSpeed(PipeBlockEntity pipe, TravelingItem item) {
    // Original PipeItemsSandstone has no AdjustSpeed handler: the default slowdown of 0.01.
    com.peco2282.bcreborn.transport.pipe.transport.SpeedHelper.readjustSpeed(item,
      com.peco2282.bcreborn.transport.pipe.transport.SpeedHelper.SLOWDOWN);
  }

  /** Original {@code ignoreConnectionOverrides}: true on every side. */
  @Override
  public boolean ignoresConnectionOverrides() {
    return true;
  }
}
