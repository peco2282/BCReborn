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

import com.peco2282.bcreborn.api.recipes.BuildcraftRecipeRegistry;
import com.peco2282.bcreborn.api.recipes.IProgrammingRecipe;
import com.peco2282.bcreborn.silicon.menu.ProgrammingTableMenu;
import com.peco2282.bcreborn.silicon.SiliconBlockEntityTypes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class ProgrammingTableBlockEntity extends LaserTableBaseBlockEntity {
  /** Size of the option grid (original {@code WIDTH} and {@code HEIGHT}). */
  public static final int OPTION_COLUMNS = 6;
  public static final int OPTION_ROWS = 4;

  private String selectedRecipe = "";
  private ItemStack selectedOption = ItemStack.EMPTY;
  private record Choice(IProgrammingRecipe recipe, ItemStack option) {}
  private record Plan(ItemStack[] items, int energy) {}

  @Override protected boolean isMachineInput(int slot) { return slot == 0; }
  @Override protected boolean isMachineOutput(int slot) { return slot == 1; }

  private List<Choice> choices() {
    var choices = new ArrayList<Choice>();
    var manager = BuildcraftRecipeRegistry.programming();
    if (getItem(0).isEmpty()) return choices;
    for (var recipe : manager.getRecipes().stream().sorted(Comparator.comparing(r -> r.getId().toString())).toList()) {
      if (!recipe.canCraft(getItem(0).copy())) continue;
      for (var option : recipe.getOptions(OPTION_COLUMNS, OPTION_ROWS)) {
        if (choices.size() >= OPTION_COLUMNS * OPTION_ROWS) return choices;
        if (!option.isEmpty()) choices.add(new Choice(recipe, option.copy()));
      }
    }
    return choices;
  }

  /** The options for the item in the input slot, in the order of the screen's grid. */
  public List<ItemStack> getOptions() {
    return choices().stream().map(Choice::option).toList();
  }

  /** Place of the selected option in {@link #getOptions()}, or -1 when none of them is selected. */
  public int getSelectedOption() {
    var choices = choices();
    for (int i = 0; i < choices.size(); i++) {
      if (isSelected(choices.get(i))) return i;
    }
    return -1;
  }

  /** Original {@code GuiProgrammingTable.slotClicked()}: selects an option, or deselects the selected one. */
  public void toggleOption(int index) {
    var choices = choices();
    if (index < 0 || index >= choices.size()) return;
    Choice choice = choices.get(index);
    boolean deselect = isSelected(choice);
    selectedRecipe = deselect ? "" : choice.recipe().getId().toString();
    selectedOption = deselect ? ItemStack.EMPTY : choice.option().copy();
    setChanged();
  }

  private boolean isSelected(Choice choice) {
    return selectedRecipe.equals(choice.recipe().getId().toString())
      && ItemStack.isSameItemSameTags(selectedOption, choice.option());
  }

  @org.jetbrains.annotations.Nullable
  private Plan plan() {
    for (Choice choice : choices()) {
      if (!isSelected(choice)) continue;
      int cost = choice.recipe().getEnergyCost(choice.option().copy());
      var result = choice.recipe().craft(getItem(0).copyWithCount(1), choice.option().copy());
      if (cost < 0 || result.isEmpty()) return null;
      var next = MachineInventory.copy(this);
      if (!MachineInventory.insert(next, 1, 2, result)) return null;
      next[0].shrink(1);
      return new Plan(next, cost);
    }
    return null;
  }

  @Override
  protected void tick(Level level, BlockPos pos, BlockState state) {
    super.tick(level, pos, state);
    if (level.isClientSide) return;
    Plan plan = plan();
    clientRequiredEnergy = plan == null ? 0 : plan.energy();
    if (plan == null || getEnergy() < plan.energy()) return;
    MachineInventory.commit(this, plan.items());
    // Original TileProgrammingTable: a craft empties the energy, surplus included.
    setEnergy(0);
    setChanged();
  }

  @Override public void saveAdditional(CompoundTag tag) {
    super.saveAdditional(tag);
    tag.putString("selectedRecipe", selectedRecipe);
    tag.put("selectedOption", selectedOption.save(new CompoundTag()));
  }

  @Override public void load(CompoundTag tag) {
    super.load(tag);
    selectedRecipe = tag.getString("selectedRecipe");
    selectedOption = ItemStack.of(tag.getCompound("selectedOption"));
  }
  public ProgrammingTableBlockEntity(BlockPos pos, BlockState state) {
    super(SiliconBlockEntityTypes.PROGRAMMING_TABLE.get(), pos, state);
  }

  @Override
  public int getRequiredEnergy() {
    Plan plan = plan();
    return plan == null ? 0 : plan.energy();
  }

  @Override
  public boolean canCraft() {
    return plan() != null;
  }

  @Override
  public int getContainerSize() {
    return 2; // Input and output.
  }

  @Override
  public boolean hasWork() {
    return canCraft();
  }

  @Override
  public Component getDisplayName() {
    return Component.translatable("menu.bcrebornsilicon.programming_table");
  }

  @Override
  public @Nullable AbstractContainerMenu createMenu(int p_39954_, Inventory p_39955_, Player p_39956_) {
    return new ProgrammingTableMenu(p_39954_, p_39955_, this);
  }
}
