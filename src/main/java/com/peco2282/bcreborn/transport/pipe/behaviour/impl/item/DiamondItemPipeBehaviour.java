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
import com.peco2282.bcreborn.transport.menu.DiamondPipeMenu;
import com.peco2282.bcreborn.transport.pipe.TravelingItem;
import com.peco2282.bcreborn.transport.pipe.behaviour.ItemPipeBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Diamond Pipe: フィルターに一致するアイテムを対応する方向へ振り分ける。
 * フィルターに一致しない場合は null を返してデフォルトルーティングに委ねる。
 * <p>
 * originalの PipeItemsDiamond と同様に usedFilters bitmask でラウンドロビン追跡を行う。
 * 各方向9スロット × 6方向 = 54ビット。long で管理する。
 */
public class DiamondItemPipeBehaviour implements ItemPipeBehaviour {

  public static final DiamondItemPipeBehaviour INSTANCE = new DiamondItemPipeBehaviour();

  // 使用済みフィルタースロットのbitmask（方向ordinal * 9 + slotIndex）
  // PipeBlockEntityごとに状態を持つ必要があるため、インスタンスではなくPipeBlockEntityに委譲する
  // ここではステートレスに実装し、PipeBlockEntityのusedFiltersフィールドを参照する

  private DiamondItemPipeBehaviour() {
  }

  @org.jetbrains.annotations.Nullable
  @Override
  public Direction chooseNextDirection(PipeBlockEntity pipe, TravelingItem item) {
    ItemStack stack = item.getStack();

    // Pass 1: usedFiltersを考慮してフィルター一致方向を探す（originalのfindDest相当）
    Direction found = findMatchingDirection(pipe, item, stack);
    if (found != null) return found;

    // Pass 2: originalのclearDest→findDestと同様に、一致スロットのみusedFiltersをクリアして再探索
    if (pipe.getUsedFilters() != 0) {
      clearUsedFilters(pipe, item, stack);
      found = findMatchingDirection(pipe, item, stack);
      if (found != null) return found;
    }

    // フィルターに一致しない場合、フィルターが設定されていない接続方向（catch-all）を除いて
    // フィルター設定済み方向を除外する（originalのIterator<Direction> i.remove()相当）
    for (Direction dir : Direction.values()) {
      if (dir == item.getEntryDirection()) continue;
      if (!pipe.getBlockState().getValue(PipeBlock.PROPERTY_MAP.get(dir))) continue;
      if (!hasFilter(pipe, dir)) return dir;
    }

    // フィルター未設定方向もない場合はデフォルトルーティングに委ねる
    return null;
  }

  /**
   * originalのfindDest()に相当。
   * usedFiltersを考慮してフィルター一致方向を探す。
   */
  @org.jetbrains.annotations.Nullable
  private Direction findMatchingDirection(PipeBlockEntity pipe, TravelingItem item, ItemStack stack) {
    long usedFilters = pipe.getUsedFilters();
    for (Direction dir : Direction.values()) {
      if (dir == item.getEntryDirection()) continue;
      if (!pipe.getBlockState().getValue(PipeBlock.PROPERTY_MAP.get(dir))) continue;
      if (!hasFilter(pipe, dir)) continue;

      var filter = pipe.getFilter(dir);
      int dirOrdinal = dir.get3DDataValue();
      for (int slot = 0; slot < filter.getContainerSize(); slot++) {
        int bitIndex = dirOrdinal * 9 + slot;
        if ((usedFilters & (1L << bitIndex)) != 0) continue;
        ItemStack filterStack = filter.getItem(slot);
        if (!filterStack.isEmpty() && ItemStack.isSameItemSameTags(stack, filterStack)) {
          pipe.setUsedFilters(usedFilters | (1L << bitIndex));
          return dir;
        }
      }
    }
    return null;
  }

  /**
   * originalのclearDest()に相当。
   * 一致するスロットのみusedFiltersをXORでクリアする（全リセットではない）。
   */
  private void clearUsedFilters(PipeBlockEntity pipe, TravelingItem item, ItemStack stack) {
    long usedFilters = pipe.getUsedFilters();
    for (Direction dir : Direction.values()) {
      if (dir == item.getEntryDirection()) continue;
      if (!pipe.getBlockState().getValue(PipeBlock.PROPERTY_MAP.get(dir))) continue;
      if (!hasFilter(pipe, dir)) continue;

      var filter = pipe.getFilter(dir);
      int dirOrdinal = dir.get3DDataValue();
      for (int slot = 0; slot < filter.getContainerSize(); slot++) {
        int bitIndex = dirOrdinal * 9 + slot;
        if ((usedFilters & (1L << bitIndex)) == 0) continue;
        ItemStack filterStack = filter.getItem(slot);
        if (!filterStack.isEmpty() && ItemStack.isSameItemSameTags(stack, filterStack)) {
          usedFilters ^= (1L << bitIndex);
        }
      }
    }
    pipe.setUsedFilters(usedFilters);
  }

  /**
   * 指定方向にフィルターが1つ以上設定されているか確認する。
   * originalのfilterCounts[dir.ordinal()] > 0 に相当。
   */
  private boolean hasFilter(PipeBlockEntity pipe, Direction dir) {
    var filter = pipe.getFilter(dir);
    for (int i = 0; i < filter.getContainerSize(); i++) {
      if (!filter.getItem(i).isEmpty()) return true;
    }
    return false;
  }

  /**
   * Equivalent to the original {@code PipeItemsDiamond.blockActivated()}.
   * Placement takes priority when holding a pipe; otherwise (empty hand or wrench included) the filter GUI opens.
   */
  @Override
  public InteractionResult onUse(PipeBlockEntity pipe, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    return openFilterGui(pipe, level, pos, player, hand);
  }

  @Override
  public InteractionResult onWrenchUse(PipeBlockEntity pipe, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    return openFilterGui(pipe, level, pos, player, hand);
  }

  private InteractionResult openFilterGui(PipeBlockEntity pipe, Level level, BlockPos pos, Player player, InteractionHand hand) {
    ItemStack held = player.getItemInHand(hand);
    if (held.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof PipeBlock) {
      return InteractionResult.PASS;
    }
    if (player instanceof ServerPlayer serverPlayer) {
      NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
          (id, inv, user) -> new DiamondPipeMenu(id, inv, pipe),
          Component.translatable("menu.bcreborntransport.diamond_pipe_menu")
        ), buf -> buf.writeBlockPos(pos)
      );
    }
    return InteractionResult.sidedSuccess(level.isClientSide);
  }
}
