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
package com.peco2282.bcreborn.builders.block;

import net.minecraft.world.level.block.SoundType;
import com.peco2282.bcreborn.builders.BuildersBlockEntityTypes;
import com.peco2282.bcreborn.builders.block.entity.BlueprintLibraryBlockEntity;
import com.peco2282.bcreborn.common.block.BuildCraftBlock;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

public class BlueprintLibraryBlock extends BuildCraftBlock {
  public BlueprintLibraryBlock() {
    super(Properties.of().mapColor(net.minecraft.world.level.material.MapColor.METAL).sound(SoundType.METAL).noOcclusion().lightLevel(state -> 0).strength(5.0F).requiresCorrectToolForDrops());
    this.registerDefaultState(this.getStateDefinition().any().setValue(HORIZONTAL_FACING, Direction.NORTH));
  }

  @Override
  public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(HORIZONTAL_FACING);
  }

  @Override
  public boolean isHorizontalRotatable() {
    return true;
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public InteractionResult use(BlockState p_60503_, Level p_60504_, BlockPos p_60505_, Player p_60506_, InteractionHand p_60507_, BlockHitResult p_60508_) {
    if (p_60506_.isShiftKeyDown())
      return InteractionResult.PASS;
    BlockEntity entity = p_60504_.getBlockEntity(p_60505_);
    if (entity instanceof BlueprintLibraryBlockEntity library) {
      if (!p_60504_.isClientSide()) {
        NetworkHooks.openScreen((ServerPlayer) p_60506_, library, p_60505_);
      }
    }
    return InteractionResult.SUCCESS;
  }

  @Override
  public @Nullable BlockEntity newBlockEntity(BlockPos p_153215_, BlockState p_153216_) {
    return BuildersBlockEntityTypes.BLUEPRINT_LIBRARY.get().create(p_153215_, p_153216_);
  }

  @Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
    return createTickerHelper(type, BuildersBlockEntityTypes.BLUEPRINT_LIBRARY.get(), BuildCraftBlockEntity.ticker());
  }

  /** Original {@code BlockBuildCraft.breakBlock}: the inventory drops when the block is broken. */
  @Override
  protected boolean dropsContainerOnRemove() {
    return true;
  }
}
