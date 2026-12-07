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
package com.peco2282.bcreborn.common;

import com.peco2282.bcreborn.api.core.INBTSerializable;
import com.peco2282.bcreborn.api.serialization.NbtReader;
import com.peco2282.bcreborn.api.serialization.NbtWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public class SimpleInventory implements Container, INBTSerializable {
  private final ItemStack[] contents;
  private final String name;
  private final int stackLimit;
  private final LinkedList<BlockEntity> listener = new LinkedList<>();

  public SimpleInventory(int size, String invName, int invStackLimit) {
    contents = CodingUtils.fillArray(new ItemStack[size], ItemStack.EMPTY);
    name = invName;
    stackLimit = invStackLimit;
  }

  public static SimpleInventory sized(int size, String invName, int invStackLimit) {
    return new SimpleInventory(size, invName, invStackLimit);
  }

  @Override
  public void readTag(CompoundTag nbt) {
    Arrays.fill(contents, ItemStack.EMPTY);
    NbtReader.of(nbt)
      .readCollection("Items", new ArrayList<ItemStack>(), r -> {
        CompoundTag slot = r.getTag();
        int index;
        if (slot.contains("index")) {
          index = slot.getInt("index");
        } else {
          index = slot.getByte("Slot");
        }
        if (index >= 0 && index < contents.length) {
          setItem(index, ItemStack.of(slot));
        }
        return null;
      })
      .done();
  }

  @Override
  public void writeTag(CompoundTag nbt) {
    NbtWriter.of(nbt)
      .putList("Items", slots -> {
        for (byte index = 0; index < contents.length; ++index) {
          if (contents[index] != null && !contents[index].isEmpty()) {
            CompoundTag slot = new CompoundTag();
            slot.putByte("Slot", index);
            contents[index].save(slot);
            slots.add(slot);
          }
        }
      })
      .done();
  }

  public void addListener(BlockEntity listner) {
    listener.add(listner);
  }

  @Override
  public int getContainerSize() {
    return contents.length;
  }

  @Override
  public boolean isEmpty() {
    return Arrays.stream(contents).allMatch(s -> s == null || s.isEmpty());
  }

  @Override
  public ItemStack getItem(int i) {
    return contents[i];
  }

  @Override
  public ItemStack removeItem(int i, int i1) {
    if (i >= 0 && i < contents.length && i1 > 0 && contents[i] != null) {
      if (contents[i].getCount() > i1) {
        return contents[i].split(i1);
      }
      ItemStack stack = contents[i];
      setItem(i, ItemStack.EMPTY);
      return stack;
    }
    return ItemStack.EMPTY;
  }

  @Override
  public ItemStack removeItemNoUpdate(int i) {
    if (i < contents.length) {
      ItemStack stack = contents[i];
      contents[i] = ItemStack.EMPTY;
      return stack;
    }
    return ItemStack.EMPTY;
  }

  @Override
  public void setItem(int i, ItemStack itemStack) {
    if (i >= contents.length) {
      return;
    }
    contents[i] = itemStack;

    if (itemStack.getCount() > this.getMaxStackSize()) {
      itemStack.setCount(getMaxStackSize());
    }
  }

  /** Original {@code markDirty()}: the block entities that listen to this inventory are marked changed. */
  @Override
  public void setChanged() {
    for (BlockEntity handler : listener) {
      handler.setChanged();
    }
  }

  @Override
  public boolean stillValid(Player player) {
    return true;
  }

  @Override
  public void clearContent() {
    Arrays.fill(contents, ItemStack.EMPTY);
    setChanged();
  }

  @Override
  public int getMaxStackSize() { return stackLimit; }

  public String getName() {
    return name;
  }

  public int getStackLimit() {
    return stackLimit;
  }
}
