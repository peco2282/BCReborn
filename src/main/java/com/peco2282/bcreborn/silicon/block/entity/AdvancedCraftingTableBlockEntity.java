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

import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import com.peco2282.bcreborn.silicon.menu.AdvancedCraftingTableMenu;
import com.peco2282.bcreborn.silicon.SiliconBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class AdvancedCraftingTableBlockEntity extends LaserTableBaseBlockEntity {
  public static final int ENERGY_PER_CRAFT = 5000;
  public static final int PATTERN_START = 24;
  public static final int PREVIEW = 33;

  @Override
  protected boolean isMachineInput(int slot) { return slot >= 0 && slot < 15; }

  @Override
  protected boolean isMachineOutput(int slot) { return slot >= 15 && slot < 24; }

  private CraftingContainer patternGrid() {
    var grid = new TransientCraftingContainer(
      new AbstractContainerMenu(null, -1) {
        @Override public boolean stillValid(Player player) { return false; }
        @Override public ItemStack quickMoveStack(Player player, int slot) {
          return ItemStack.EMPTY;
        }
      }, 3, 3);
    for (int i = 0; i < 9; i++) {
      var pattern = getItem(PATTERN_START + i);
      if (!pattern.isEmpty()) grid.setItem(i, pattern.copyWithCount(1));
    }
    return grid;
  }

  @org.jetbrains.annotations.Nullable
  private CraftingContainer bindIngredients(CraftingRecipe recipe, int[] used) {
    var grid = patternGrid();
    for (int i = 0; i < grid.getContainerSize(); i++) grid.setItem(i, ItemStack.EMPTY);
    return bindIngredient(recipe, grid, used, 0) ? grid : null;
  }

  private boolean bindIngredient(CraftingRecipe recipe, CraftingContainer grid, int[] used, int gridSlot) {
    if (gridSlot == 9) return recipe.matches(grid, getLevel());
    if (getItem(PATTERN_START + gridSlot).isEmpty()) {
      grid.setItem(gridSlot, ItemStack.EMPTY);
      return bindIngredient(recipe, grid, used, gridSlot + 1);
    }

    for (int slot = 0; slot < 15; slot++) {
      ItemStack candidate = getItem(slot);
      if (candidate.isEmpty() || used[slot] >= candidate.getCount()
        || recipe.getIngredients().stream().noneMatch(ingredient -> ingredient.test(candidate))) continue;
      used[slot]++;
      grid.setItem(gridSlot, candidate.copyWithCount(1));
      if (bindIngredient(recipe, grid, used, gridSlot + 1)) return true;
      used[slot]--;
    }
    grid.setItem(gridSlot, ItemStack.EMPTY);
    return false;
  }

  private ItemStack @org.jetbrains.annotations.Nullable [] plan(java.util.List<ItemStack> leftovers) {
    if (level == null) return null;
    int[] used = new int[15];
    var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, patternGrid(), level).orElse(null);
    if (recipe == null) return null;
    var grid = bindIngredients(recipe, used);
    if (grid == null) return null;
    var result = recipe.assemble(grid, level.registryAccess());
    if (result.isEmpty()) return null;
    var next = MachineInventory.copy(this);
    for (int i = 0; i < used.length; i++) next[i].shrink(used[i]);
    if (!MachineInventory.insert(next, 15, 24, result)) return null;
    for (var remainder : recipe.getRemainingItems(grid)) {
      // Original: only the result needs room; what is left of the ingredients may go elsewhere.
      for (int i = 0; i < remainder.getCount(); i++) {
        ItemStack one = remainder.copyWithCount(1);
        if (!MachineInventory.insert(next, 15, 24, one)) leftovers.add(one);
      }
    }
    return next;
  }

  @Override
  protected void tick(Level level, BlockPos pos, BlockState state) {
    super.tick(level, pos, state);
    if (level.isClientSide) return;
    var grid = patternGrid();
    var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).orElse(null);
    var preview = recipe == null ? ItemStack.EMPTY : recipe.assemble(grid, level.registryAccess());
    if (!ItemStack.matches(getItem(PREVIEW), preview)) setItem(PREVIEW, preview);
    clientRequiredEnergy = preview.isEmpty() ? 0 : ENERGY_PER_CRAFT;
    if (recipe != null) searchNeighborsForIngredients(recipe);
    var leftovers = new java.util.ArrayList<ItemStack>();
    var next = plan(leftovers);
    // Original TileAdvancedCraftingTable: when it cannot craft and output, the laser energy is lost.
    if (next == null) {
      if (getEnergy() > 0) setEnergy(0);
      return;
    }
    if (getEnergy() < ENERGY_PER_CRAFT) return;
    MachineInventory.commit(this, next);
    for (ItemStack leftover : leftovers) {
      leftover.shrink(com.peco2282.bcreborn.common.utils.Utils.addToRandomInventoryAround(level, pos, leftover));
      if (!leftover.isEmpty()) net.minecraft.world.level.block.Block.popResource(level, pos.above(), leftover);
    }
    subtractEnergy(ENERGY_PER_CRAFT);
    setChanged();
  }
  /** Original {@code SEARCH_SIDES}: every side but the top. */
  private static final Direction[] SEARCH_SIDES = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

  /**
   * Original {@code CraftingFilter}: the same item, or an item the recipe accepts in the same place (the original
   * used the ore dictionary; here the recipe's ingredient, which covers tags).
   */
  private static boolean craftingEquivalent(CraftingRecipe recipe, ItemStack pattern, ItemStack candidate) {
    if (candidate.isEmpty()) return false;
    if (ItemStack.isSameItem(pattern, candidate)) return true;
    for (var ingredient : recipe.getIngredients()) {
      if (ingredient.test(pattern) && ingredient.test(candidate)) return true;
    }
    return false;
  }

  /**
   * Original {@code searchNeighborsForIngredients()}: when the input slots hold fewer of a pattern ingredient than
   * the pattern uses, one item is pulled from an inventory below or beside the table (at most one per tick).
   */
  private void searchNeighborsForIngredients(CraftingRecipe recipe) {
    if (level == null) return;
    for (int p = 0; p < 9; p++) {
      ItemStack pattern = getItem(PATTERN_START + p);
      if (pattern.isEmpty()) continue;
      int needed = 0;
      for (int i = 0; i < 9; i++) {
        if (craftingEquivalent(recipe, pattern, getItem(PATTERN_START + i))) needed++;
      }
      int have = 0;
      for (int slot = 0; slot < 15; slot++) {
        ItemStack stack = getItem(slot);
        if (craftingEquivalent(recipe, pattern, stack)) have += stack.getCount();
      }
      if (have >= needed) continue;
      for (Direction side : SEARCH_SIDES) {
        BlockEntity neighbour = level.getBlockEntity(worldPosition.relative(side));
        if (neighbour == null) continue;
        IItemHandler handler = neighbour.getCapability(ForgeCapabilities.ITEM_HANDLER, side.getOpposite()).resolve().orElse(null);
        if (handler == null) continue;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
          if (!craftingEquivalent(recipe, pattern, handler.getStackInSlot(slot))) continue;
          ItemStack one = handler.extractItem(slot, 1, true);
          if (one.isEmpty() || !insertInput(one, true)) continue;
          insertInput(handler.extractItem(slot, 1, false), false);
          return;
        }
      }
    }
  }

  /** Puts a stack into the input slots (0-14), merging first. */
  private boolean insertInput(ItemStack stack, boolean simulate) {
    for (int pass = 0; pass < 2; pass++) {
      for (int slot = 0; slot < 15; slot++) {
        ItemStack current = getItem(slot);
        boolean fits = pass == 0
          ? !current.isEmpty() && ItemStack.isSameItemSameTags(current, stack) && current.getCount() + stack.getCount() <= current.getMaxStackSize()
          : current.isEmpty();
        if (!fits) continue;
        if (!simulate) {
          setItem(slot, pass == 0 ? current.copyWithCount(current.getCount() + stack.getCount()) : stack.copy());
        }
        return true;
      }
    }
    return false;
  }

  public AdvancedCraftingTableBlockEntity(BlockPos pos, BlockState state) {
    super(SiliconBlockEntityTypes.ADVANCED_CRAFTING_TABLE.get(), pos, state);
  }

  @Override
  public int getRequiredEnergy() {
    return canCraft() ? ENERGY_PER_CRAFT : 0;
  }

  @Override
  public boolean canCraft() {
    return plan(new java.util.ArrayList<>()) != null;
  }

  @Override
  public int getContainerSize() {
    return 40; // 1.7.10 had 40 slots
  }

  @Override
  public boolean hasWork() {
    return canCraft();
  }

  @Override
  public Component getDisplayName() {
    return Component.translatable("menu.bcrebornsilicon.advanced_crafting_table");
  }

  @Override
  public @Nullable AbstractContainerMenu createMenu(int p_39954_, Inventory p_39955_, Player p_39956_) {
    return new AdvancedCraftingTableMenu(p_39954_, p_39955_, this);
  }
}
