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
package com.peco2282.bcreborn.transport.pipe.behaviour.impl.energy;

import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.behaviour.EnergyPipeBehaviour;
import com.peco2282.bcreborn.transport.pipe.transport.EnergyTransportModule;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Original {@code PipePowerWood} / {@code PipePowerEmerald}: the input stage of a kinesis network. It connects to
 * pipes and to power sources only ({@code PipeTransportPower.canPipeConnect}); its battery and the hand-over to the
 * network live in {@link EnergyTransportModule} ({@code isSource()}).
 */
public class WoodenEnergyPipeBehaviour implements EnergyPipeBehaviour {
  public static final WoodenEnergyPipeBehaviour INSTANCE = new WoodenEnergyPipeBehaviour();

  private WoodenEnergyPipeBehaviour() {
  }

  @Override
  public boolean canConnectTo(PipeBlockEntity pipe, Direction dir, BlockState neighbor) {
    if (neighbor.getBlock() instanceof PipeBlock) return true;
    var level = pipe.getLevel();
    return level != null && EnergyTransportModule.isPowerSource(level.getBlockEntity(pipe.getBlockPos().relative(dir)), dir);
  }
}
