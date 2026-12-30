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
package com.peco2282.bcreborn.common.fluids;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of the original {@code SingleUseTank}: takes one fluid only, the one set as the filter or else the first one
 * filled in, also after it has run empty.
 */
public class SingleUseTank extends FluidTank {
  private Fluid acceptedFluid = Fluids.EMPTY;

  public SingleUseTank(int capacity) {
    super(capacity);
  }

  /** The fluid this tank is bound to, {@link Fluids#EMPTY} for none. */
  public Fluid getAcceptedFluid() {
    return acceptedFluid;
  }

  public void setAcceptedFluid(Fluid fluid) {
    acceptedFluid = fluid;
  }

  @Override
  public boolean isFluidValid(FluidStack stack) {
    return (acceptedFluid == Fluids.EMPTY || acceptedFluid == stack.getFluid()) && super.isFluidValid(stack);
  }

  @Override
  public int fill(FluidStack resource, FluidAction action) {
    int filled = super.fill(resource, action);
    if (filled > 0 && action.execute() && acceptedFluid == Fluids.EMPTY) acceptedFluid = resource.getFluid();
    return filled;
  }

  @Override
  public CompoundTag writeToNBT(CompoundTag nbt) {
    super.writeToNBT(nbt);
    ResourceLocation id = acceptedFluid == Fluids.EMPTY ? null : ForgeRegistries.FLUIDS.getKey(acceptedFluid);
    if (id != null) nbt.putString("acceptedFluid", id.toString());
    return nbt;
  }

  @Override
  public FluidTank readFromNBT(CompoundTag nbt) {
    super.readFromNBT(nbt);
    ResourceLocation id = ResourceLocation.tryParse(nbt.getString("acceptedFluid"));
    Fluid fluid = nbt.contains("acceptedFluid") && id != null ? ForgeRegistries.FLUIDS.getValue(id) : null;
    acceptedFluid = fluid == null ? Fluids.EMPTY : fluid;
    return this;
  }
}
