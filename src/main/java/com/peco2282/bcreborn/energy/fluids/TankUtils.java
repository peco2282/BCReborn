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
package com.peco2282.bcreborn.energy.fluids;

import com.peco2282.bcreborn.common.block.BlockEntityBuffer;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;

public final class TankUtils {

  /**
   * Deactivate constructor
   */
  private TankUtils() {
  }

  /**
   * Original {@code handleRightClick()}: a container with fluid only fills the tank, never the other way round, and
   * only an empty one takes fluid out.
   */
  public static boolean handleRightClick(IFluidHandler tank, Direction side, Player player, boolean fill, boolean drain) {
    ItemStack current = player.getItemInHand(InteractionHand.MAIN_HAND);
    if (current.isEmpty()) return false;
    var inventory = player.getCapability(ForgeCapabilities.ITEM_HANDLER).resolve();
    if (inventory.isEmpty()) return false;
    FluidActionResult result = FluidActionResult.FAILURE;
    if (fill && FluidUtil.getFluidContained(current.copyWithCount(1)).isPresent()) {
      result = FluidUtil.tryEmptyContainerAndStow(current, tank, inventory.get(), Integer.MAX_VALUE, player, true);
    } else if (drain) {
      result = FluidUtil.tryFillContainerAndStow(current, tank, inventory.get(), Integer.MAX_VALUE, player, true);
    }
    if (!result.isSuccess()) return false;
    player.setItemInHand(InteractionHand.MAIN_HAND, result.getResult());
    return true;
  }

  /** @param flowCap the most that all sides together take (original {@code amountToPush}) */
  public static void pushFluidToConsumers(IFluidTank tank, int flowCap, BlockEntityBuffer[] tileBuffer) {
    int amountToPush = flowCap;
    for (Direction side : Direction.values()) {
      FluidStack fluidStack = tank.drain(amountToPush, IFluidHandler.FluidAction.SIMULATE);
      if (fluidStack.isEmpty()) continue;
      BlockEntity tile = tileBuffer[side.ordinal()].getTile();
      if (tile == null) continue;
      int used = tile.getCapability(ForgeCapabilities.FLUID_HANDLER, side.getOpposite())
        .map(handler -> handler.fill(fluidStack, IFluidHandler.FluidAction.EXECUTE)).orElse(0);
      if (used > 0) {
        amountToPush -= used;
        tank.drain(used, IFluidHandler.FluidAction.EXECUTE);
        if (amountToPush <= 0) return;
      }
    }
  }
}
