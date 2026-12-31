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
package com.peco2282.bcreborn.energy.block;

import com.peco2282.bcreborn.common.block.EngineBlock;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import com.peco2282.bcreborn.energy.EnergyBlockEntityTypes;
import com.peco2282.bcreborn.energy.block.entity.IronEngineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

public class IronEngineBlock extends EngineBlock {
  @org.jetbrains.annotations.Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
    return createTickerHelper(type, EnergyBlockEntityTypes.IRON_ENGINE.get(), BuildCraftBlockEntity.ticker());
  }

  @org.jetbrains.annotations.Nullable
  @Override
  public IronEngineBlockEntity newBlockEntity(BlockPos p_153215_, BlockState p_153216_) {
    return EnergyBlockEntityTypes.IRON_ENGINE.get().create(p_153215_, p_153216_);
  }


  @Override
  public InteractionResult use(BlockState p_60503_, Level p_60504_, BlockPos p_60505_, Player p_60506_, InteractionHand p_60507_, BlockHitResult p_60508_) {
    // The wrench action of EngineBlock comes before the GUI.
    InteractionResult handled = super.use(p_60503_, p_60504_, p_60505_, p_60506_, p_60507_, p_60508_);
    if (handled != InteractionResult.PASS) return handled;
    // Original: no screen with a pipe in the hand, so that it can be placed.
    if (p_60506_.getItemInHand(p_60507_).getItem() instanceof com.peco2282.bcreborn.api.transport.IItemPipe) return InteractionResult.PASS;
    if (!p_60504_.isClientSide) {
      BlockEntity entity = p_60504_.getBlockEntity(p_60505_);
      if (entity instanceof IronEngineBlockEntity engine) {
        // Original TileEngineIron.onBlockActivated(): a held fluid container fills the tanks, an empty one takes fuel out.
        if (com.peco2282.bcreborn.energy.fluids.TankUtils.handleRightClick(engine, p_60508_.getDirection(), p_60506_, true, true)) {
          return InteractionResult.SUCCESS;
        }
        NetworkHooks.openScreen((ServerPlayer) p_60506_, engine, p_60505_);
        return InteractionResult.SUCCESS;
      }
    }
    // SUCCESS on the client, as in the original: otherwise a held bucket also places its fluid in the world.
    return InteractionResult.sidedSuccess(p_60504_.isClientSide);
  }
}
