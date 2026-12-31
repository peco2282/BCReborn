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
package com.peco2282.bcreborn.transport.pipe.behaviour.impl.fluid;

import com.peco2282.bcreborn.transport.pipe.PipeType;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.Direction;
import com.peco2282.bcreborn.transport.pipe.behaviour.impl.WoodPipeLogic;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.behaviour.FluidPipeBehaviour;
import com.peco2282.bcreborn.transport.pipe.extraction.FluidExtractionModule;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 木製/エメラルド流体パイプの振る舞い（抽出ロジック）
 */
public class WoodenFluidPipeBehaviour implements FluidPipeBehaviour {

  public static final WoodenFluidPipeBehaviour INSTANCE = new WoodenFluidPipeBehaviour();

  private WoodenFluidPipeBehaviour() {
  }

  /** Original PipeConnectionBans: Wood and Emerald fluid pipes never connect to each other or to their own kind. */
  @Override
  public boolean canConnectTo(PipeBlockEntity pipe, Direction dir, BlockState neighbor) {
    if (neighbor.getBlock() instanceof PipeBlock otherPipe) {
      PipeMaterial otherMat = otherPipe.getPipeMaterial();
      return otherPipe.getTransportType() != PipeType.FLUID || (otherMat != PipeMaterial.WOOD && otherMat != PipeMaterial.EMERALD);
    }
    return true;
  }


  /** Original {@code PipeLogicWood}: the side faces a fluid handler and only the wrench turns it. */
  @Override
  public InteractionResult onWrenchUse(PipeBlockEntity pipe, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    if (!level.isClientSide) WoodPipeLogic.onWrench(pipe, player, hit);
    return InteractionResult.sidedSuccess(level.isClientSide);
  }

  @Override
  public void onPlace(PipeBlockEntity pipe, Level level, BlockState oldState, boolean isMoving) {
    WoodPipeLogic.switchSourceIfNeeded(pipe);
  }

  @Override
  public void updateShape(PipeBlockEntity entity, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos neighborPos) {
    WoodPipeLogic.chooseSourceIfNeeded(entity);
  }

  /** Original {@code PipeFluidsWood.outputOpen()}: never back into the block the pipe pulls from. */
  @Override
  public boolean canOutputFluid(PipeBlockEntity pipe, Direction dir) {
    return dir != pipe.getExtractionSide() || !WoodPipeLogic.hasSource(pipe);
  }

  @Override
  public void tick(PipeBlockEntity pipe, Level level, BlockPos pos, BlockState state) {
    if (level.isClientSide) return;
    FluidExtractionModule.INSTANCE.extract(pipe);
  }
}
