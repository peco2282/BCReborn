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

import com.peco2282.bcreborn.api.transport.IInjectable;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Lets the code written for {@link Container}s use an inventory that only has the Forge item capability, as most
 * storage blocks of other mods do. 1.7.10 had no such inventories.
 * <p>
 * Items go in and out through {@link #insert} and {@link #removeItem} only; the slots cannot be overwritten.
 */
public final class ItemHandlerContainer implements Container {
  private final IItemHandler handler;

  public ItemHandlerContainer(IItemHandler handler) {
    this.handler = handler;
  }

  /**
   * The inventory of a block: the block entity itself if it is a {@link Container}, otherwise its item capability on
   * that side. Pipes have none here, they take items with {@link IInjectable}.
   */
  @Nullable
  public static Container find(@Nullable BlockEntity tile, Direction side) {
    if (tile instanceof Container container) return container;
    if (tile == null || tile instanceof IInjectable) return null;
    return tile.getCapability(ForgeCapabilities.ITEM_HANDLER, side).resolve().map(ItemHandlerContainer::new).orElse(null);
  }

  /** @return how many of the items fit (and were put in, if {@code doAdd}) */
  public int insert(ItemStack stack, boolean doAdd) {
    return stack.getCount() - ItemHandlerHelper.insertItemStacked(handler, stack.copy(), !doAdd).getCount();
  }

  @Override
  public int getContainerSize() {
    return handler.getSlots();
  }

  @Override
  public boolean isEmpty() {
    for (int i = 0; i < handler.getSlots(); i++) {
      if (!handler.getStackInSlot(i).isEmpty()) return false;
    }
    return true;
  }

  /** What can be taken out of the slot, as a copy. */
  @Override
  public ItemStack getItem(int slot) {
    return handler.extractItem(slot, Integer.MAX_VALUE, true).copy();
  }

  @Override
  public ItemStack removeItem(int slot, int amount) {
    return handler.extractItem(slot, amount, false);
  }

  @Override
  public ItemStack removeItemNoUpdate(int slot) {
    return removeItem(slot, Integer.MAX_VALUE);
  }

  @Override
  public boolean canPlaceItem(int slot, ItemStack stack) {
    return handler.insertItem(slot, stack.copy(), true).getCount() < stack.getCount();
  }

  @Override
  public void setItem(int slot, ItemStack stack) {
    throw new UnsupportedOperationException("The slots of an item handler cannot be overwritten");
  }

  @Override
  public void clearContent() {
    throw new UnsupportedOperationException("An item handler cannot be cleared");
  }

  @Override
  public void setChanged() {
  }

  @Override
  public boolean stillValid(Player player) {
    return true;
  }
}
