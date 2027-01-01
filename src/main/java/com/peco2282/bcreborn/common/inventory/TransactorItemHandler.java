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
package com.peco2282.bcreborn.common.inventory;

import com.peco2282.bcreborn.common.inventory.filters.IStackFilter;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

/** Moves items into and out of an inventory that only has the Forge item capability. */
final class TransactorItemHandler extends Transactor {
  private final ItemHandlerContainer inventory;

  TransactorItemHandler(ItemHandlerContainer inventory) {
    this.inventory = inventory;
  }

  @Override
  public int inject(ItemStack stack, Direction orientation, boolean doAdd) {
    return inventory.insert(stack, doAdd);
  }

  @Override
  public ItemStack remove(IStackFilter filter, Direction orientation, boolean doRemove) {
    for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
      ItemStack stack = inventory.getItem(slot);
      if (!stack.isEmpty() && filter.matches(stack)) {
        return doRemove ? inventory.removeItem(slot, 1) : stack.copyWithCount(1);
      }
    }
    return ItemStack.EMPTY;
  }
}
