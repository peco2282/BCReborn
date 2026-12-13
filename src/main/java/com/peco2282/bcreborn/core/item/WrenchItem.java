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
package com.peco2282.bcreborn.core.item;

import com.peco2282.bcreborn.api.IToolWrench;
import com.peco2282.bcreborn.api.blocks.IRotatable;
import com.peco2282.bcreborn.common.item.BuildCraftItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

public class WrenchItem extends BuildCraftItem implements IToolWrench {
  public WrenchItem(Item.Properties properties) {
    super(properties);
  }

  @Override
  public boolean canWrench(Player player, BlockPos pos) {
    return true;
  }

  @Override
  public InteractionResult useOn(UseOnContext p_41427_) {
    BlockState state = p_41427_.getLevel().getBlockState(p_41427_.getHitResult().getBlockPos());
    if (state.getBlock() instanceof IRotatable rotatable && (rotatable.isHorizontalRotatable() || rotatable.isRotatable())) {
      var prop = rotatable.getDirectionProperty();
      if (prop != null) {
        p_41427_.getLevel().setBlock(p_41427_.getHitResult().getBlockPos(), state.cycle(prop), 3);
      }
      return InteractionResult.sidedSuccess(p_41427_.getLevel().isClientSide);
    }
    return super.useOn(p_41427_);
  }

  @Override
  public void wrenchUsed(Player player, BlockPos pos) {
    // Original ItemWrench.wrenchUsed(): the player swings the wrench.
    player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
  }

  /**
   * Original {@code ItemWrench.onItemUseFirst()} (before the block is activated): any other block is turned with its
   * own rotation. Beds and double chests never; levers, buttons and chests only while sneaking, everything else
   * only while not sneaking. BuildCraft blocks handle the wrench themselves.
   */
  @Override
  public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
    var level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    BlockState state = level.getBlockState(pos);
    Player player = context.getPlayer();
    if (player == null || state.getBlock() instanceof IRotatable
      || state.getBlock() instanceof com.peco2282.bcreborn.common.block.BuildCraftBlock
      || state.getBlock() instanceof net.minecraft.world.level.block.BedBlock) {
      return InteractionResult.PASS;
    }
    if (state.hasProperty(net.minecraft.world.level.block.ChestBlock.TYPE)
      && state.getValue(net.minecraft.world.level.block.ChestBlock.TYPE) != net.minecraft.world.level.block.state.properties.ChestType.SINGLE) {
      return InteractionResult.PASS;
    }
    boolean sneakOnly = state.getBlock() instanceof net.minecraft.world.level.block.LeverBlock
      || state.getBlock() instanceof net.minecraft.world.level.block.ButtonBlock
      || state.getBlock() instanceof net.minecraft.world.level.block.ChestBlock;
    if (player.isShiftKeyDown() != sneakOnly) return InteractionResult.PASS;
    BlockState rotated = state.rotate(level, pos, net.minecraft.world.level.block.Rotation.CLOCKWISE_90);
    if (rotated == state) return InteractionResult.PASS;
    if (!level.isClientSide) {
      level.setBlock(pos, rotated, 3);
      wrenchUsed(player, pos);
    }
    return InteractionResult.sidedSuccess(level.isClientSide);
  }

  /** Original {@code ItemWrench.doesSneakBypassUse()}: sneak + wrench still activates the block. */
  @Override
  public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
    return true;
  }
}
