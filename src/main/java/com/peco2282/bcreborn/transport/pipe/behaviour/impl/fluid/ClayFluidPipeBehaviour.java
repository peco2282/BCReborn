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

import java.util.EnumMap;
import java.util.Map;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.behaviour.FluidPipeBehaviour;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * 粘土液体パイプの挙動。
 * 接続しているパイプ以外のブロック（タンク等）を優先して転送する。
 * 複数の優先ターゲットがある場合はラウンドロビンで均等分配する。
 * 転送速度は40mB/tick。
 */
public class ClayFluidPipeBehaviour implements FluidPipeBehaviour {

  public static final ClayFluidPipeBehaviour INSTANCE = new ClayFluidPipeBehaviour();

  private ClayFluidPipeBehaviour() {
  }

  /** Original {@code PipeFluidsClay.eventHandler(FindDest)}: machines that take the fluid first, pipes after. */
  @Override
  public Map<Direction, Integer> findDestinations(PipeBlockEntity pipe, FluidStack fluid, List<Direction> candidates) {
    Map<Direction, Integer> machines = new EnumMap<>(Direction.class);
    Map<Direction, Integer> pipes = new EnumMap<>(Direction.class);
    for (Direction dir : candidates) {
      BlockEntity be = pipe.getLevel().getBlockEntity(pipe.getBlockPos().relative(dir));
      if (be == null) continue;
      boolean takes = be.getCapability(ForgeCapabilities.FLUID_HANDLER, dir.getOpposite())
        .map(h -> h.fill(fluid, IFluidHandler.FluidAction.SIMULATE) > 0).orElse(false);
      if (!takes) continue;
      (be instanceof PipeBlockEntity ? pipes : machines).put(dir, 1);
    }
    return machines.isEmpty() ? pipes : machines;
  }
}
