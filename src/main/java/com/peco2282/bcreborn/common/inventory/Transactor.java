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

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

public abstract class Transactor implements ITransactor {

  /** A container always has a transactor. */
  public static ITransactor getTransactorFor(Container container) {
    return container instanceof WorldlyContainer worldly ? new TransactorSimple(worldly) : new TransactorSimple(container);
  }

  @Nullable
  public static ITransactor getTransactorFor(@Nullable Object object) {
    if (object instanceof ItemHandlerContainer handler) {
      return new TransactorItemHandler(handler);
    } else if (object instanceof WorldlyContainer) {
      return new TransactorSimple((WorldlyContainer) object);
    } else if (object instanceof Container) {
      return new TransactorSimple((Container) object);
    }

    return null;
  }

  @Override
  public ItemStack add(ItemStack stack, Direction orientation, boolean doAdd) {
    ItemStack added = stack.copy();
    added.setCount(inject(stack, orientation, doAdd));
    return added;
  }

  /** Like {@link #getTransactorFor(Object)}, but also for a block that only has the Forge item capability. */
  @Nullable
  public static ITransactor getTransactorFor(@Nullable BlockEntity tile, Direction side) {
    return getTransactorFor((Object) ItemHandlerContainer.find(tile, side));
  }

  public abstract int inject(ItemStack stack, Direction orientation, boolean doAdd);
}
