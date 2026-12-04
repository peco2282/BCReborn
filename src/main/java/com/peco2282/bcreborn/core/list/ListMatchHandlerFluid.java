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
package com.peco2282.bcreborn.core.list;


import com.peco2282.bcreborn.api.lists.ListMatchHandler;
import com.peco2282.bcreborn.common.utils.FluidUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;

/**
 * Original {@code ListMatchHandlerFluid}: TYPE matches fluid containers that are the same once emptied (a water
 * bucket and a lava bucket), MATERIAL items holding the same fluid.
 */
public class ListMatchHandlerFluid extends ListMatchHandler {

  /** Original {@code drainFluidContainer()}: the container left after emptying it, or empty if it holds no fluid. */
  private static ItemStack emptied(ItemStack stack) {
    return net.minecraftforge.fluids.FluidUtil.getFluidHandler(stack.copyWithCount(1)).map(handler -> {
      handler.drain(Integer.MAX_VALUE, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
      return handler.getContainer();
    }).orElse(ItemStack.EMPTY);
  }

  @Override
  public boolean matches(Type type, ItemStack stack, ItemStack target, boolean precise) {
    if (type == Type.TYPE) {
      if (FluidUtils.isFluidContainer(stack) && FluidUtils.isFluidContainer(target)) {
        ItemStack a = emptied(stack);
        ItemStack b = emptied(target);
        return !a.isEmpty() && ItemStack.isSameItemSameTags(a, b);
      }
    } else if (type == Type.MATERIAL) {
      FluidStack fStack = FluidUtils.getFluidStackFromItemStack(stack);
      FluidStack fTarget = FluidUtils.getFluidStackFromItemStack(target);
      if (!fStack.isEmpty() && !fTarget.isEmpty()) {
        return fStack.isFluidEqual(fTarget);
      }
    }
    return false;
  }

  @Override
  public boolean isValidSource(Type type, ItemStack stack) {
    if (type == Type.TYPE) {
      return FluidUtils.isFluidContainer(stack);
    } else if (type == Type.MATERIAL) {
      return !FluidUtils.getFluidStackFromItemStack(stack).isEmpty();
    }
    return false;
  }

  /**
   * Original: MATERIAL shows the containers filled with that fluid, TYPE the container itself, empty, and filled
   * with every fluid it can hold (1.20 has no registry of filled containers, so they are found by filling).
   */
  @Override
  public List<ItemStack> getClientExamples(Type type, ItemStack stack) {
    List<ItemStack> examples = new java.util.ArrayList<>();
    if (type == Type.MATERIAL) {
      FluidStack fluid = FluidUtils.getFluidStackFromItemStack(stack);
      if (fluid.isEmpty()) return examples;
      for (net.minecraft.world.item.Item item : net.minecraftforge.registries.ForgeRegistries.ITEMS) {
        ItemStack candidate = new ItemStack(item);
        if (!FluidUtils.getFluidStackFromItemStack(candidate).isEmpty() && FluidUtils.getFluidStackFromItemStack(candidate).isFluidEqual(fluid)) {
          examples.add(candidate);
        }
      }
    } else if (type == Type.TYPE && FluidUtils.isFluidContainer(stack)) {
      ItemStack empty = emptied(stack);
      examples.add(stack.copyWithCount(1));
      if (empty.isEmpty()) return examples;
      examples.add(empty);
      for (net.minecraft.world.level.material.Fluid fluid : net.minecraftforge.registries.ForgeRegistries.FLUIDS) {
        if (!fluid.isSource(fluid.defaultFluidState())) continue;
        net.minecraftforge.fluids.FluidUtil.getFluidHandler(empty.copy()).ifPresent(handler -> {
          if (handler.fill(new FluidStack(fluid, Integer.MAX_VALUE), net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE) > 0) {
            ItemStack filled = handler.getContainer();
            if (examples.stream().noneMatch(existing -> ItemStack.isSameItemSameTags(existing, filled))) examples.add(filled);
          }
        });
      }
    }
    return examples;
  }
}
