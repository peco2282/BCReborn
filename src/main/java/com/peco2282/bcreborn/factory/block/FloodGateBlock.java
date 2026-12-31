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
import com.peco2282.bcreborn.factory.block.entity.FloodGateBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

public class FloodGateBlock extends BuildCraftBlock {
  /**
   * Which sides the wrench closed, for the model only: the entity holds the state. The top cannot be closed.
   */
  public static final Map<Direction, BooleanProperty> CLOSED = new EnumMap<>(Direction.class);

  static {
    for (Direction side : Direction.values()) {
      if (side != Direction.UP) CLOSED.put(side, BooleanProperty.create("closed_" + side.getSerializedName()));
    }
  }

  public FloodGateBlock() {
    super(Properties.of()
      .mapColor(MapColor.METAL)
      .sound(SoundType.METAL)
      .strength(5.0F)
      .requiresCorrectToolForDrops());
    BlockState state = this.getStateDefinition().any().setValue(HORIZONTAL_FACING, Direction.NORTH);
    for (BooleanProperty closed : CLOSED.values()) {
      state = state.setValue(closed, false);
    }
    this.registerDefaultState(state);
  }

  @Override
  public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new FloodGateBlockEntity(pos, state);
  }

  @Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
    return createTickerHelper(type, FactoryBlockEntityTypes.FLOOD_GATE.get(), BuildCraftBlockEntity.ticker());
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
    ItemStack held = player.getItemInHand(hand);
    if (!held.isEmpty()) {
      Item equipped = held.getItem();
      if (com.peco2282.bcreborn.common.utils.Wrenches.asWrench(held) instanceof IToolWrench wrench && wrench.canWrench(player, pos)) {
        // Original BlockFloodGate: the top restarts the search, any other side is blocked or opened.
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FloodGateBlockEntity gate) {
          if (hit.getDirection() == Direction.UP) {
            gate.rebuildQueue();
          } else {
            gate.switchSide(hit.getDirection());
          }
        }
        wrench.wrenchUsed(player, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
      }
    }
    return InteractionResult.PASS;
  }

  /** Original onNeighborBlockChange(): a redstone signal stops the gate. */
  @Override
  @SuppressWarnings("deprecation")
  public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
    super.neighborChanged(state, level, pos, block, fromPos, isMoving);
    if (!level.isClientSide && level.getBlockEntity(pos) instanceof FloodGateBlockEntity gate) {
      gate.onNeighborBlockChange();
    }
  }

  @Override
  public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(HORIZONTAL_FACING);
    CLOSED.values().forEach(builder::add);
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
