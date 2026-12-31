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

import com.peco2282.bcreborn.api.IToolWrench;
import com.peco2282.bcreborn.common.block.BuildCraftBlock;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.factory.FactoryBlockEntityTypes;
import com.peco2282.bcreborn.factory.block.entity.RefineryBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

public class RefineryBlock extends BuildCraftBlock {
  public RefineryBlock() {
    super(Properties.of()
      .mapColor(MapColor.METAL)
      .sound(SoundType.METAL)
      .strength(5.0F)
      .requiresCorrectToolForDrops()
      .noOcclusion());
    this.registerDefaultState(this.getStateDefinition().any().setValue(HORIZONTAL_FACING, Direction.NORTH));
  }

  @Override
  public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new RefineryBlockEntity(pos, state);
  }

  @Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
    return createTickerHelper(type, FactoryBlockEntityTypes.REFINERY.get(), BuildCraftBlockEntity.ticker());
  }

  @Override
  public RenderShape getRenderShape(BlockState state) {
    return RenderShape.ENTITYBLOCK_ANIMATED;
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    InteractionResult result = super.use(state, level, pos, player, hand, hit);
    if (result.consumesAction()) {
      return result;
    }
    ItemStack held = player.getItemInHand(hand);
    if (!held.isEmpty()) {
      Item equipped = held.getItem();
      if (player.isShiftKeyDown() && com.peco2282.bcreborn.common.utils.Wrenches.asWrench(held) instanceof IToolWrench wrench && wrench.canWrench(player, pos)) {
        // Original BlockRefinery.onBlockActivated(): sneak + wrench forgets the filters.
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof RefineryBlockEntity refinery) refinery.resetFilters();
        wrench.wrenchUsed(player, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
      }
    }
    if (!level.isClientSide) {
      BlockEntity entity = level.getBlockEntity(pos);
      if (entity instanceof RefineryBlockEntity provider) {
        // Original BlockRefinery.onBlockActivated(): a held fluid container fills the refinery.
        if (net.minecraftforge.fluids.FluidUtil.getFluidContained(held).isPresent()
          && com.peco2282.bcreborn.energy.fluids.TankUtils.handleRightClick(provider, hit.getDirection(), player, true, false)) {
          return InteractionResult.SUCCESS;
        }
        NetworkHooks.openScreen((ServerPlayer) player, provider, pos);
      }
    }
    return InteractionResult.sidedSuccess(level.isClientSide);
  }

  @Override
  public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(HORIZONTAL_FACING);
  }

  @Override
  public boolean isRotatable() {
    return false;
  }

  @Override
  public boolean isHorizontalRotatable() {
    return true;
  }
}
