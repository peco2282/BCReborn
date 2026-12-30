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
package com.peco2282.bcreborn.factory.menu;

import com.peco2282.bcreborn.common.menu.BuildCraftMenu;
import com.peco2282.bcreborn.factory.FactoryMenuTypes;
import com.peco2282.bcreborn.factory.block.entity.RefineryBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;

public class RefineryMenu extends BuildCraftMenu<RefineryMenu> {
  /** Button ids are {@code action * 2 + tank}, for the two input tanks. */
  public static final int FILTER_FROM_CARRIED = 0, FILTER_CLEAR = 1, FILTER_FROM_TANK = 2;
  private final RefineryBlockEntity tile;

  public RefineryMenu(int id, Inventory playerInv, FriendlyByteBuf buf) {
    this(id, playerInv, getBlockEntity(playerInv, buf));
  }

  public RefineryMenu(int id, Inventory playerInv, RefineryBlockEntity tile) {
    super(FactoryMenuTypes.REFINERY.get(), id, playerInv);
    this.tile = tile;

    // Player inventory
    for (int i = 0; i < 3; i++) {
      for (int j = 0; j < 9; j++) {
        this.addSlot(new Slot(playerInv, j + i * 9 + 9, 8 + j * 18, 123 + i * 18));
      }
    }

    // Player hotbar
    for (int i = 0; i < 9; i++) {
      this.addSlot(new Slot(playerInv, i, 8 + i * 18, 181));
    }
  }

  public RefineryBlockEntity getRefinery() {
    return tile;
  }

  public static int buttonId(int action, int tank) {
    return action * 2 + tank;
  }

  /** Original {@code ContainerRefinery.setFilter()}; the server reads the held container itself. */
  @Override
  public boolean clickMenuButton(Player player, int id) {
    if (id < 0 || id >= 6) return false;
    int tank = id % 2;
    switch (id / 2) {
      case FILTER_FROM_CARRIED -> {
        FluidStack fluid = FluidUtil.getFluidContained(getCarried()).orElse(FluidStack.EMPTY);
        if (fluid.isEmpty()) return false;
        tile.setFilter(tank, fluid.getFluid());
      }
      case FILTER_CLEAR -> tile.setFilter(tank, Fluids.EMPTY);
      default -> tile.setFilter(tank, tile.tanks[tank].getFluid().getFluid());
    }
    return true;
  }

  @Override
  public boolean stillValid(Player player) {
    return tile.stillValid(player);
  }

  @Override
  public ItemStack quickMoveStack(Player player, int index) {
    ItemStack itemstack = ItemStack.EMPTY;
    Slot slot = this.slots.get(index);
    if (slot.hasItem()) {
      ItemStack itemstack1 = slot.getItem();
      itemstack = itemstack1.copy();
      if (index < 27) {
        if (!this.moveItemStackTo(itemstack1, 27, 36, false)) {
          return ItemStack.EMPTY;
        }
      } else {
        if (!this.moveItemStackTo(itemstack1, 0, 27, false)) {
          return ItemStack.EMPTY;
        }
      }

      if (itemstack1.isEmpty()) {
        slot.setByPlayer(ItemStack.EMPTY);
      } else {
        slot.setChanged();
      }
    }

    return itemstack;
  }
}
