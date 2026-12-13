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
package com.peco2282.bcreborn.core.block;

import com.peco2282.bcreborn.common.block.MarkerBlock;
import com.peco2282.bcreborn.core.block.entity.PathMarkerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;


public class PathMarkerBlock extends MarkerBlock {
  public PathMarkerBlock() {
    super(Properties.of());
  }

  @Override
  public boolean isRotatable() {
    return false;
  }

  /** Original TilePathMarker.updateEntity(): a marker that was clicked links to the nearest free marker. */
  @Nullable
  @Override
  public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
    net.minecraft.world.level.Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
    return createTickerHelper(type, com.peco2282.bcreborn.core.CoreBlockEntityTypes.PATH_MARKER.get(),
      com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity.ticker());
  }

  /** Original BlockMarker.onBlockActivated(): a click makes the path marker look for the nearest free one. */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public net.minecraft.world.InteractionResult use(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
                                                   net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand,
                                                   net.minecraft.world.phys.BlockHitResult hit) {
    // Original BlockMarker.onBlockActivated(): a Map Location records the path instead (its own useOn).
    if (player.isShiftKeyDown() || player.getItemInHand(hand).getItem() instanceof com.peco2282.bcreborn.api.items.IMapLocation) {
      return net.minecraft.world.InteractionResult.PASS;
    }
    if (level.getBlockEntity(pos) instanceof PathMarkerBlockEntity marker) {
      marker.tryConnection();
      return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }
    return net.minecraft.world.InteractionResult.PASS;
  }

  @Override
  public @Nullable BlockEntity newBlockEntity(BlockPos p_153215_, BlockState p_153216_) {
    return new PathMarkerBlockEntity(p_153215_, p_153216_);
  }
}
