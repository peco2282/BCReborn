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

import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/**
 * パイプのアイテムCapabilityハンドラー。
 * 外部からのアイテム挿入を受け付け、パイプ内に注入する。
 */
public class PipeItemHandler implements IItemHandler {
  private final PipeBlockEntity pipe;
  @org.jetbrains.annotations.Nullable
  private final Direction side;

  public PipeItemHandler(PipeBlockEntity pipe, @org.jetbrains.annotations.Nullable Direction side) {
    this.pipe = pipe;
    this.side = side;
  }

  @Override
  public int getSlots() {
    return 1;
  }

  @Override
  public ItemStack getStackInSlot(int slot) {
    return ItemStack.EMPTY;
  }

  @Override
  public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
    if (pipe.getTransportType() != PipeType.ITEM) return stack;
    PipeMaterial mat = pipe.getPipeMaterial();
    if (mat == PipeMaterial.WOOD || mat == PipeMaterial.EMERALD) return stack;
    if (side != null && !(pipe.canInjectItems(side) && pipe.isInputOpen(side))) return stack;
    if (!simulate) {
      pipe.injectItem(stack.copy(), side != null ? side : Direction.UP);
    }
    return ItemStack.EMPTY;
  }

  @Override
  public ItemStack extractItem(int slot, int amount, boolean simulate) {
    return ItemStack.EMPTY;
  }

  @Override
  public int getSlotLimit(int slot) {
    return 64;
  }

  @Override
  public boolean isItemValid(int slot, ItemStack stack) {
    return pipe.getTransportType() == PipeType.ITEM;
  }
}
