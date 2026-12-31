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
package com.peco2282.bcreborn.factory.block;

import com.peco2282.bcreborn.common.utils.ComparatorHelper;
import com.peco2282.bcreborn.common.block.BuildCraftBlock;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.factory.block.entity.HopperBlockEntity;
import com.peco2282.bcreborn.factory.FactoryBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

public class HopperBlock extends BuildCraftBlock {
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
    if (!state.is(replacement.getBlock()) && level.getBlockEntity(pos) instanceof HopperBlockEntity hopper) {
      if (!level.isClientSide) Containers.dropContents(level, pos, hopper);
    }
    super.onRemove(state, level, pos, replacement, moving);
  }
  public HopperBlock() {
    super(Properties.of()
      .mapColor(MapColor.METAL)
      .sound(SoundType.METAL)
      .strength(5.0F)
      .requiresCorrectToolForDrops()
      .noOcclusion());
  }

  @Override
  public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new HopperBlockEntity(pos, state);
  }

  @Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
    return createTickerHelper(type, FactoryBlockEntityTypes.HOPPER.get(), BuildCraftBlockEntity.ticker());
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    InteractionResult result = super.use(state, level, pos, player, hand, hit);
    if (result.consumesAction()) {
      return result;
    }
    if (player.isShiftKeyDown()) {
      return InteractionResult.PASS;
    }
    // Original: no screen with a pipe in the hand, so that it can be placed.
    if (player.getItemInHand(hand).getItem() instanceof com.peco2282.bcreborn.api.transport.IItemPipe) return InteractionResult.PASS;
    if (!level.isClientSide) {
      BlockEntity entity = level.getBlockEntity(pos);
      if (entity instanceof HopperBlockEntity provider) {
        NetworkHooks.openScreen((ServerPlayer) player, provider, pos);
      }
    }
    return InteractionResult.sidedSuccess(level.isClientSide);
  }

  @Override
  public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
  }

  @Override
  public boolean isRotatable() {
    return false;
  }

  @Override
  public RenderShape getRenderShape(BlockState p_49232_) {
    return RenderShape.ENTITYBLOCK_ANIMATED;
  }

  /** Original {@code BlockHopper implements IComparatorInventory}: every slot counts. */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
    return level.getBlockEntity(pos) instanceof HopperBlockEntity hopper ? ComparatorHelper.fromContainer(hopper, slot -> true) : 0;
  }
}
