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
package com.peco2282.bcreborn.common.block;

import com.peco2282.bcreborn.api.blocks.IRotatable;
import com.peco2282.bcreborn.common.internal.IDropControlInventory;
import com.peco2282.bcreborn.common.utils.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import org.jetbrains.annotations.Nullable;

public abstract class BuildCraftBlock extends BaseEntityBlock implements IRotatable {
  public static final DirectionProperty FACING = BlockStateProperties.FACING;
  public static final DirectionProperty HORIZONTAL_FACING = BlockStateProperties.HORIZONTAL_FACING;

  public BuildCraftBlock(Properties p_49795_) {
    super(p_49795_);
  }

  /** Original {@code isSideSolid()}: machines that answer false here hold no torches, levers and the like. */
  protected boolean hasSolidSides() {
    return true;
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public net.minecraft.world.phys.shapes.VoxelShape getBlockSupportShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
    return hasSolidSides() ? super.getBlockSupportShape(state, level, pos) : net.minecraft.world.phys.shapes.Shapes.empty();
  }

  public abstract void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> p_49915_);

  @Override
  public @Nullable BlockState getStateForPlacement(BlockPlaceContext p_49820_) {
    var state = super.getStateForPlacement(p_49820_);
    if (state == null) return null;
    if (this.isHorizontalRotatable()) {
      return state.setValue(HORIZONTAL_FACING, p_49820_.getHorizontalDirection().getOpposite());
    }
    if (this.isRotatable()) {
      return state.setValue(FACING, p_49820_.getNearestLookingDirection().getOpposite());
    }
    return state;
  }

  /**
   * Whether breaking this block drops the contents of its block entity's {@code Container}. The original
   * {@code BlockBuildCraft.breakBlock} calls {@code Utils.preDestroyBlock} for every block; here it is opt-in,
   * because pipes, laser tables and other blocks drop their contents themselves (and some containers hold
   * ghost slots that must not drop).
   */
  protected boolean dropsContainerOnRemove() {
    return false;
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
    if (dropsContainerOnRemove() && !level.isClientSide && !state.is(newState.getBlock())
      && !(level.getBlockEntity(pos) instanceof IDropControlInventory control && !control.doDrop())) {
      Utils.preDestroyBlock(level, pos);
    }
    super.onRemove(state, level, pos, newState, isMoving);
  }

  /**
   * Vanilla opens this menu when a spectator uses the block, without the position the client menus read
   * ({@code BuildCraftMenu.getBlockEntity}), which crashed them. The blocks open their screens in {@code use} instead,
   * so spectators get none.
   */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public @Nullable MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
    return null;
  }

  @Override
  public RenderShape getRenderShape(BlockState p_49232_) {
    return RenderShape.MODEL;
  }

  @Override
  public boolean isRotatable() {
    return true;
  }

  @Override
  public boolean isHorizontalRotatable() {
    return false;
  }

  @Override
  public @Nullable DirectionProperty getDirectionProperty() {
    return isHorizontalRotatable() ? HORIZONTAL_FACING : isRotatable() ? FACING : null;
  }
}
