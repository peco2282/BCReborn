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
package com.peco2282.bcreborn.silicon.block.entity;

import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.common.inventory.MachineItemHandler;
import com.peco2282.bcreborn.common.SimpleInventory;
import com.peco2282.bcreborn.silicon.item.PackageItem;
import com.peco2282.bcreborn.silicon.menu.PackagerMenu;
import com.peco2282.bcreborn.silicon.SiliconBlockEntityTypes;
import com.peco2282.bcreborn.silicon.SiliconItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PackagerBlockEntity extends BuildCraftBlockEntity implements MenuProvider, WorldlyContainer {
  protected SimpleInventory inv = new SimpleInventory(12, "inv", 64);
  public final SimpleInventory pattern = new SimpleInventory(9, "pattern", 1) {
    @Override public void setChanged() { PackagerBlockEntity.this.setChanged(); }
  };
  private LazyOptional<IItemHandler> itemCapability =
    LazyOptional.of(() -> new MachineItemHandler(
      this, slot -> slot >= 0 && slot <= 9, slot -> slot == 11));

  @Override
  public <T> LazyOptional<T> getCapability(
      Capability<T> cap, @org.jetbrains.annotations.Nullable Direction side) {
    if (cap == ForgeCapabilities.ITEM_HANDLER) {
      // Original canInsertItem / canExtractItem: pipes and hoppers on a side follow the face rules.
      if (side != null) return sidedCapabilities[side.ordinal()].cast();
      return itemCapability.cast();
    }
    return super.getCapability(cap, side);
  }

  private LazyOptional<? extends IItemHandler>[] sidedCapabilities =
    net.minecraftforge.items.wrapper.SidedInvWrapper.create(this, Direction.values());

  @Override public void invalidateCaps() {
    super.invalidateCaps();
    itemCapability.invalidate();
    for (var capability : sidedCapabilities) capability.invalidate();
  }
  @Override public void reviveCaps() {
    super.reviveCaps();
    sidedCapabilities = net.minecraftforge.items.wrapper.SidedInvWrapper.create(this, Direction.values());
    itemCapability = LazyOptional.of(() ->
      new MachineItemHandler(this, slot -> slot >= 0 && slot <= 9, slot -> slot == 11));
  }

  public PackagerBlockEntity(BlockPos pos, BlockState state) {
    super(SiliconBlockEntityTypes.PACKAGER.get(), pos, state);
  }

  /** Original {@code patternsSet}: which pattern slots are used; a used slot without an item takes any item. */
  private int patternsSet;
  private int updateTime;

  public boolean isPatternSlotSet(int slot) {
    return (patternsSet & (1 << slot)) != 0;
  }

  public void setPatternSlot(int slot, boolean set) {
    if (set) {
      patternsSet |= 1 << slot;
    } else {
      patternsSet &= ~(1 << slot);
    }
    setChanged();
  }

  public int getPatternsSet() {
    return patternsSet;
  }

  public void setPatternsSet(int patternsSet) {
    this.patternsSet = patternsSet;
  }

  /** One slot that can give items: this packager's slots 0-8 or a neighbour's inventory. */
  private record Source(IItemHandler handler, int slot) {
    ItemStack stack() {
      return handler.getStackInSlot(slot);
    }
  }

  /** The inventories next to the packager on the four horizontal sides (original: sides 2 to 5). */
  private List<IItemHandler> neighbours() {
    List<IItemHandler> list = new ArrayList<>();
    if (level == null) return list;
    for (Direction side : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
      BlockEntity neighbour = level.getBlockEntity(worldPosition.relative(side));
      if (neighbour != null) {
        neighbour.getCapability(ForgeCapabilities.ITEM_HANDLER, side.getOpposite()).ifPresent(list::add);
      }
    }
    return list;
  }

  private List<Source> sources(IItemHandler local, List<IItemHandler> neighbours) {
    List<Source> list = new ArrayList<>();
    for (int slot = 0; slot < 9; slot++) list.add(new Source(local, slot));
    for (IItemHandler handler : neighbours) {
      for (int slot = 0; slot < handler.getSlots(); slot++) {
        ItemStack stack = handler.getStackInSlot(slot);
        if (!stack.isEmpty() && !handler.extractItem(slot, 1, true).isEmpty()) list.add(new Source(handler, slot));
      }
    }
    return list;
  }

  /** Original {@code validMissing()}: enough of an item that no filtered pattern slot asks for. */
  private boolean validMissing(ItemStack stack, int missing) {
    if (stack.isEmpty() || stack.getCount() < missing) return false;
    for (int i = 0; i < 9; i++) {
      if (isPatternSlotSet(i) && !pattern.getItem(i).isEmpty() && ItemStack.isSameItem(stack, pattern.getItem(i))) return false;
    }
    return true;
  }

  @Override
  protected void tick(Level level, BlockPos pos, BlockState state) {
    if (level.isClientSide || updateTime++ % 5 != 0 || patternsSet == 0) return;
    attemptCrafting();
  }

  /**
   * Original {@code attemptCrafting()}: fills every used pattern slot from this packager's slots or the
   * inventories next to it. A slot with an item takes that item; the empty used slots all take one item that no
   * other slot asks for, from a single stack with enough of it. Paper makes a new package, a package gets the
   * missing slots added.
   */
  public boolean attemptCrafting() {
    ItemStack input = getItem(9);
    if (!getItem(11).isEmpty() || input.isEmpty()) return false;
    boolean extending = input.getItem() instanceof PackageItem;
    if (!extending && !input.is(Items.PAPER)) return false;
    if (extending) {
      CompoundTag tag = input.getTag();
      for (int i = 0; i < 9; i++) {
        if (isPatternSlotSet(i) && tag != null && tag.contains("item" + i)) return false;
      }
    }

    IItemHandler local = new net.minecraftforge.items.wrapper.InvWrapper(this);
    List<Source> sources = sources(local, neighbours());
    Map<Source, Integer> used = new HashMap<>();
    Source[] requirements = new Source[9];
    int missing = 0;
    for (int i = 0; i < 9; i++) {
      if (!isPatternSlotSet(i)) continue;
      ItemStack wanted = pattern.getItem(i);
      if (wanted.isEmpty()) {
        missing++;
        continue;
      }
      for (Source source : sources) {
        ItemStack stack = source.stack();
        if (!stack.isEmpty() && stack.getCount() > used.getOrDefault(source, 0) && ItemStack.isSameItem(wanted, stack)) {
          requirements[i] = source;
          used.merge(source, 1, Integer::sum);
          break;
        }
      }
      if (requirements[i] == null) return false;
    }
    if (missing > 0) {
      Source any = null;
      for (Source source : sources) {
        if (!used.containsKey(source) && validMissing(source.stack(), missing)) {
          any = source;
          break;
        }
      }
      if (any == null) return false;
      for (int i = 0; i < 9; i++) {
        if (isPatternSlotSet(i) && pattern.getItem(i).isEmpty()) requirements[i] = any;
      }
    }

    ItemStack result = extending ? input.copyWithCount(1) : new ItemStack(SiliconItems.PACKAGE_ITEM.get());
    CompoundTag tag = result.getOrCreateTag();
    for (int i = 0; i < 9; i++) {
      if (requirements[i] == null) continue;
      ItemStack taken = requirements[i].handler().extractItem(requirements[i].slot(), 1, false);
      if (taken.isEmpty()) return false;
      tag.put("item" + i, taken.save(new CompoundTag()));
    }
    removeItem(9, 1);
    setItem(11, result);
    return true;
  }

  @Override
  public int[] getSlotsForFace(Direction side) {
    return new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 11};
  }

  /**
   * Original {@code canInsertItem()}: from the top and bottom only the paper / package slot; from the sides an item
   * that is already in the slot or that a used pattern slot takes.
   */
  @Override
  public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
    if (side == null || side.getAxis() == Direction.Axis.Y) {
      return slot == 9 && canPlaceItem(slot, stack);
    }
    if (slot >= 9) return false;
    ItemStack slotStack = getItem(slot);
    if (!slotStack.isEmpty() && ItemStack.isSameItemSameTags(stack, slotStack)) return true;
    for (int i = 0; i < 9; i++) {
      if (isPatternSlotSet(i) && (pattern.getItem(i).isEmpty() || ItemStack.isSameItem(pattern.getItem(i), stack))) return true;
    }
    return false;
  }

  @Override
  public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
    return slot == 11;
  }

  @Override
  public boolean canPlaceItem(int slot, ItemStack stack) {
    return slot >= 0 && slot < 9 || slot == 9 && (stack.is(Items.PAPER)
      || stack.getItem() instanceof PackageItem);
  }

  @Override
  public int getContainerSize() {
    return inv.getContainerSize();
  }

  @Override
  public boolean isEmpty() {
    return inv.isEmpty();
  }

  @Override
  public ItemStack getItem(int slot) {
    return inv.getItem(slot);
  }

  @Override
  public ItemStack removeItem(int slot, int amount) {
    ItemStack result = inv.removeItem(slot, amount);
    if (!result.isEmpty()) setChanged();
    return result;
  }

  @Override
  public ItemStack removeItemNoUpdate(int slot) {
    return inv.removeItemNoUpdate(slot);
  }

  @Override
  public void setItem(int slot, ItemStack stack) {
    inv.setItem(slot, stack);
    setChanged();
  }

  @Override
  public void clearContent() {
    inv.clearContent();
  }

  @Override
  public void load(CompoundTag nbt) {
    super.load(nbt);
    inv.readTag(nbt);
    pattern.readTag(nbt.getCompound("pattern"));
    patternsSet = nbt.contains("patternSet") ? nbt.getShort("patternSet") : legacyPatternsSet();
  }

  @Override
  public void saveAdditional(CompoundTag nbt) {
    super.saveAdditional(nbt);
    inv.writeTag(nbt);
    CompoundTag savedPattern = new CompoundTag();
    pattern.writeTag(savedPattern);
    nbt.put("pattern", savedPattern);
    nbt.putShort("patternSet", (short) patternsSet);
  }

  /** Packagers saved before the pattern set existed used every slot that held an item. */
  private int legacyPatternsSet() {
    int set = 0;
    for (int i = 0; i < 9; i++) {
      if (!pattern.getItem(i).isEmpty()) set |= 1 << i;
    }
    return set;
  }

  @Override
  public Component getDisplayName() {
    return Component.translatable("menu.bcrebornsilicon.packager");
  }

  @Override
  public @Nullable AbstractContainerMenu createMenu(int p_39954_, Inventory p_39955_, Player p_39956_) {
    return new PackagerMenu(p_39954_, p_39955_, this);
  }
}
