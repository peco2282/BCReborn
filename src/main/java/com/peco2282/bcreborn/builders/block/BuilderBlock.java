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
import net.minecraft.world.level.material.MapColor;
import com.peco2282.bcreborn.builders.BuildersBlockEntityTypes;
import com.peco2282.bcreborn.builders.block.entity.BuilderBlockEntity;
import com.peco2282.bcreborn.builders.item.ConstructionMarkerBlockItem;
import com.peco2282.bcreborn.common.block.BuildCraftBlock;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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

public class BuilderBlock extends BuildCraftBlock {
  public BuilderBlock() {
    super(Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL).strength(5.0F).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> 1));
    this.registerDefaultState(this.getStateDefinition().any().setValue(HORIZONTAL_FACING, Direction.NORTH));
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

  @Override
  public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return BuildersBlockEntityTypes.BUILDER.get().create(pos, state);
  }

  @Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
    return createTickerHelper(type, BuildersBlockEntityTypes.BUILDER.get(), BuildCraftBlockEntity.ticker());
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    if (player.isShiftKeyDown()) {
      return InteractionResult.PASS;
    }
    ItemStack equipped = player.getItemInHand(hand);
    if (equipped.getItem() instanceof ConstructionMarkerBlockItem) {
      if (ConstructionMarkerBlockItem.linkStarted(equipped)) {
        ConstructionMarkerBlockItem.link(equipped, level, pos);
      }

      return InteractionResult.SUCCESS;
    }
    if (!level.isClientSide) {
      BlockEntity entity = level.getBlockEntity(pos);
      if (entity instanceof BuilderBlockEntity builder) {
        // Original: a held fluid container fills the tanks for the fluids of the blueprint.
        if (builder.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER)
          .map(tanks -> com.peco2282.bcreborn.energy.fluids.TankUtils.handleRightClick(tanks, hit.getDirection(), player, true, false)).orElse(false)) {
          return InteractionResult.SUCCESS;
        }
        NetworkHooks.openScreen((ServerPlayer) player, builder, buf -> buf.writeBlockPos(pos));
        return InteractionResult.SUCCESS;
      }
    }
    return InteractionResult.sidedSuccess(level.isClientSide);
  }

  /** Original {@code BlockBuildCraft.breakBlock}: the inventory drops when the block is broken. */
  @Override
  protected boolean dropsContainerOnRemove() {
    return true;
  }

  /** Original {@code isSideSolid()} is false on every side. */
  @Override
  protected boolean hasSolidSides() {
    return false;
  }
}
