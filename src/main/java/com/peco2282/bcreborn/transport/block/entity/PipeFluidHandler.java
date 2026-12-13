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
package com.peco2282.bcreborn.transport.block.entity;

import com.peco2282.bcreborn.transport.pipe.transport.FluidTransportModule;
import net.minecraft.core.Direction;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * 流体パイプの IFluidHandler ラッパー。
 * fill() 時に FluidTransportModule.onFluidFilled() を呼び出して逆流防止の TransferState を設定する。
 * また、異種流体の混入を防ぐ。
 */
public class PipeFluidHandler implements IFluidHandler {

  private final PipeBlockEntity pipe;
  private final FluidTank tank;
  @org.jetbrains.annotations.Nullable
  private final Direction fillDirection;

  public PipeFluidHandler(PipeBlockEntity pipe, FluidTank tank) {
    this(pipe, tank, null);
  }

  public PipeFluidHandler(PipeBlockEntity pipe, FluidTank tank, @org.jetbrains.annotations.Nullable Direction fillDirection) {
    this.pipe = pipe;
    this.tank = tank;
    this.fillDirection = fillDirection;
  }

  @Override
  public int getTanks() {
    return tank.getTanks();
  }

  @Override
  public FluidStack getFluidInTank(int tank) {
    return this.tank.getFluidInTank(tank);
  }

  @Override
  public int getTankCapacity(int tank) {
    return this.tank.getTankCapacity(tank);
  }

  @Override
  public boolean isFluidValid(int tank, FluidStack stack) {
    return this.tank.isFluidValid(tank, stack);
  }

  @Override
  public int fill(FluidStack resource, FluidAction action) {
    if (fillDirection != null && !pipe.isInputOpen(fillDirection)) return 0; // original valve
    if (resource.isEmpty()) return 0;
    FluidTransportModule transport = pipe.getFluidTransportModule();
    if (fillDirection != null) {
      // Original PipeFluidsSandstone.fill(): only fluid that comes from another pipe.
      if (pipe.getPipeMaterial() == com.peco2282.bcreborn.transport.pipe.PipeMaterial.SANDSTONE && pipe.getLevel() != null
        && !(pipe.getLevel().getBlockEntity(pipe.getBlockPos().relative(fillDirection)) instanceof PipeBlockEntity)) {
        return 0;
      }
      // Original PipeTransportFluids.fill(): a side takes at most the flow rate per tick.
      if (transport != null) {
        int space = transport.incomingSpace(fillDirection);
        if (space <= 0) return 0;
        if (resource.getAmount() > space) resource = new FluidStack(resource, space);
      }
    }
    // 異種流体混入防止: タンクに既に別の流体がある場合は拒否
    FluidStack existing = tank.getFluid();
    if (!existing.isEmpty() && !existing.isFluidEqual(resource)) {
      return 0;
    }

    int filled = tank.fill(resource, action);

    if (filled > 0 && action == FluidAction.EXECUTE) {
      // 流入方向を Input 状態にして逆流を防ぐ
      if (transport != null && fillDirection != null) {
        transport.onFluidFilled(fillDirection);
        transport.addIncoming(fillDirection, filled);
      }
      pipe.setChanged();
      // The client draws the fluid and the direction it came from.
      pipe.getLevel().sendBlockUpdated(pipe.getBlockPos(), pipe.getBlockState(), pipe.getBlockState(), 3);
    }

    return filled;
  }

  @Override
  public FluidStack drain(FluidStack resource, FluidAction action) {
    // Original PipeTransportFluids: canDrain is false, nothing pulls fluid out of a pipe.
    return FluidStack.EMPTY;
  }

  @Override
  public FluidStack drain(int maxDrain, FluidAction action) {
    return FluidStack.EMPTY;
  }
}
