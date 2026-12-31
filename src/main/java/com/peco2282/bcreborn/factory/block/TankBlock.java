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

import com.peco2282.bcreborn.common.block.BuildCraftBlock;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.energy.fluids.TankUtils;
import com.peco2282.bcreborn.factory.FactoryBlockEntityTypes;
import com.peco2282.bcreborn.factory.block.entity.TankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class TankBlock extends BuildCraftBlock {
  public static final BooleanProperty IS_STACKED = BooleanProperty.create("is_stacked");
  /**
   * Original BlockTank.getLightValue(): the light of the fluid inside. Light is computed off the main thread from
   * the block state, so the tank keeps it there (an appearance value, set by TankBlockEntity).
   */
  public static final net.minecraft.world.level.block.state.properties.IntegerProperty LIGHT =
    net.minecraft.world.level.block.state.properties.IntegerProperty.create("light", 0, 15);

  public TankBlock() {
    super(Properties.of()
      .mapColor(MapColor.NONE)
      .sound(SoundType.GLASS)
      .strength(0.5F)
      .lightLevel(state -> state.getValue(LIGHT))
      .noOcclusion());
    this.registerDefaultState(this.getStateDefinition().any().setValue(IS_STACKED, false).setValue(LIGHT, 0));
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public VoxelShape getShape(BlockState p_60555_, BlockGetter p_60556_, BlockPos p_60557_, CollisionContext p_60558_) {
    return box(2, 0, 2, 14, 16, 14);
  }

  @Override
  public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new TankBlockEntity(pos, state);
  }

  @Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
    return createTickerHelper(type, FactoryBlockEntityTypes.TANK.get(), BuildCraftBlockEntity.ticker());
  }

  @Override
  public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(IS_STACKED, LIGHT);
  }

  /** Original {@code BlockTank.getIconAbsolute()}: the sides of a tank on another tank have no lower edge. */
  public static boolean isOnTank(BlockGetter level, BlockPos pos) {
    return level.getBlockState(pos.below()).getBlock() instanceof TankBlock;
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(IS_STACKED, isOnTank(context.getLevel(), context.getClickedPos()));
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
    BlockState updated = super.updateShape(state, side, neighbor, level, pos, neighborPos);
    return side == Direction.DOWN && updated.is(this)
      ? updated.setValue(IS_STACKED, neighbor.getBlock() instanceof TankBlock)
      : updated;
  }

  /** Original {@code BlockTank.shouldSideBeRendered()}: nothing is drawn between two tanks of a column. */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public boolean skipRendering(BlockState state, BlockState neighbor, Direction side) {
    return side.getAxis() == Direction.Axis.Y && neighbor.getBlock() instanceof TankBlock
      || super.skipRendering(state, neighbor, side);
  }

  @Override
  public boolean isRotatable() {
    return false;
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    ItemStack held = player.getItemInHand(hand);
    boolean container = net.minecraftforge.fluids.FluidUtil.getFluidHandler(held.copyWithCount(1)).isPresent();
    if (level.isClientSide) {
      // Anything but a container does its own work, e.g. a block that is placed on the tank.
      return container ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
    BlockEntity be = level.getBlockEntity(pos);
    if (be instanceof TankBlockEntity tank) {
      if (TankUtils.handleRightClick(tank, hit.getDirection(), player, true, true)) {
        return InteractionResult.CONSUME;
      }
      // Original: a full container never empties next to a tank that has no room.
      if (net.minecraftforge.fluids.FluidUtil.getFluidContained(held.copyWithCount(1)).isPresent()) return InteractionResult.CONSUME;
    }
    return super.use(state, level, pos, player, hand, hit);
  }

  /** Original {@code BlockTank}: the fluid level of the whole column of tanks. */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
    return level.getBlockEntity(pos) instanceof TankBlockEntity tank ? tank.getComparatorInputOverride() : 0;
  }

  /** Original {@code BlockTank.breakBlock()}: the columns above and below change. */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
    super.onRemove(state, level, pos, newState, isMoving);
    if (!level.isClientSide && !state.is(newState.getBlock())) {
      if (level.getBlockEntity(pos.above()) instanceof TankBlockEntity above) above.updateComparators();
      if (level.getBlockEntity(pos.below()) instanceof TankBlockEntity below) below.updateComparators();
    }
  }
}
