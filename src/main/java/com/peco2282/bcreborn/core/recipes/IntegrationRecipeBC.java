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
package com.peco2282.bcreborn.core.recipes;

import com.peco2282.bcreborn.api.recipes.IIntegrationRecipe;
import net.minecraft.world.item.ItemStack;

import java.lang.ref.SoftReference;
import java.util.List;

/** Base class of the built-in dynamic integration recipes (original {@code IntegrationRecipeBC}). */
public abstract class IntegrationRecipeBC implements IIntegrationRecipe {
  private final int energyCost;
  private final int maxExpansionCount;
  private SoftReference<List<ItemStack>> exampleInputs;
  private SoftReference<List<List<ItemStack>>> exampleExpansions;
  private SoftReference<List<ItemStack>> exampleOutputs;

  public IntegrationRecipeBC(int energyCost) {
    this(energyCost, -1);
  }

  public IntegrationRecipeBC(int energyCost, int maxExpansionCount) {
    this.energyCost = energyCost;
    this.maxExpansionCount = maxExpansionCount;
  }

  public abstract List<ItemStack> generateExampleInput();

  public abstract List<ItemStack> generateExampleOutput();

  public abstract List<List<ItemStack>> generateExampleExpansions();

  @Override
  public int getEnergyCost() {
    return energyCost;
  }

  @Override
  public List<ItemStack> getExampleInput() {
    // Read the soft reference once: a second get() may already see it cleared.
    List<ItemStack> cached = exampleInputs == null ? null : exampleInputs.get();
    if (cached != null) {
      return cached;
    }
    List<ItemStack> list = generateExampleInput();
    exampleInputs = new SoftReference<>(list);
    return list;
  }

  @Override
  public List<List<ItemStack>> getExampleExpansions() {
    // Read the soft reference once: a second get() may already see it cleared.
    List<List<ItemStack>> cached = exampleExpansions == null ? null : exampleExpansions.get();
    if (cached != null) {
      return cached;
    }
    List<List<ItemStack>> list = generateExampleExpansions();
    exampleExpansions = new SoftReference<>(list);
    return list;
  }

  @Override
  public List<ItemStack> getExampleOutput() {
    // Read the soft reference once: a second get() may already see it cleared.
    List<ItemStack> cached = exampleOutputs == null ? null : exampleOutputs.get();
    if (cached != null) {
      return cached;
    }
    List<ItemStack> list = generateExampleOutput();
    exampleOutputs = new SoftReference<>(list);
    return list;
  }

  @Override
  public int getMaximumExpansionCount(ItemStack input) {
    return maxExpansionCount;
  }
}
