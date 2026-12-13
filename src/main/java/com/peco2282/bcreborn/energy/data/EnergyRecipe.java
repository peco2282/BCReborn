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
package com.peco2282.bcreborn.energy.data;

import com.peco2282.bcreborn.common.data.tag.CommonItemTags;
import net.minecraftforge.common.Tags;
import com.peco2282.bcreborn.common.data.BCRecipeHelper;
import com.peco2282.bcreborn.core.CoreItems;
import com.peco2282.bcreborn.energy.EnergyBlocks;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.world.item.Items;

import java.util.function.Consumer;

public class EnergyRecipe extends BCRecipeHelper {
  public static void build(Consumer<FinishedRecipe> p_251297_) {
    shaped(RecipeCategory.MISC, EnergyBlocks.STONE_ENGINE)
      .pattern("CCC")
      .pattern(" G ")
      .pattern("SPS")
      .define('C', Tags.Items.COBBLESTONE)
      .define('G', Tags.Items.GLASS)
      .define('S', CommonItemTags.GEARS_STONE)
      .define('P', Items.PISTON)
      .unlockedBy("has_cobblestone", inventoryTrigger(get(Items.COBBLESTONE)))
      .unlockedBy("has_glass", inventoryTrigger(get(Items.GLASS)))
      .unlockedBy("has_stone_gear", inventoryTrigger(get(CoreItems.STONE_GEAR.get())))
      .unlockedBy("has_piston", inventoryTrigger(get(Items.PISTON)))
      .save(p_251297_);

    shaped(RecipeCategory.MISC, EnergyBlocks.IRON_ENGINE)
      .pattern("CCC")
      .pattern(" G ")
      .pattern("SPS")
      .define('C', Tags.Items.INGOTS_IRON)
      .define('G', Tags.Items.GLASS)
      .define('S', CommonItemTags.GEARS_IRON)
      .define('P', Items.PISTON)
      .unlockedBy("has_iron_ingot", inventoryTrigger(get(Items.IRON_INGOT)))
      .unlockedBy("has_glass", inventoryTrigger(get(Items.GLASS)))
      .unlockedBy("has_iron_gear", inventoryTrigger(get(CoreItems.IRON_GEAR.get())))
      .unlockedBy("has_piston", inventoryTrigger(get(Items.PISTON)))
      .save(p_251297_);
  }
}
