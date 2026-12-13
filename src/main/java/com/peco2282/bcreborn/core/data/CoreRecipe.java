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
package com.peco2282.bcreborn.core.data;

import com.peco2282.bcreborn.common.data.tag.CommonItemTags;
import net.minecraftforge.common.Tags;
import com.peco2282.bcreborn.common.data.BCRecipeHelper;
import com.peco2282.bcreborn.core.CoreBlocks;
import com.peco2282.bcreborn.core.CoreItems;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import java.util.Locale;
import java.util.function.Consumer;

public class CoreRecipe extends BCRecipeHelper {
  public static void build(Consumer<FinishedRecipe> p_251297_) {
    shaped(RecipeCategory.MISC, CoreItems.WOODEN_GEAR)
      .pattern(" S ")
      .pattern("S S")
      .pattern(" S ")
      .define('S', Tags.Items.RODS_WOODEN)
      .unlockedBy(getHasName(Items.STICK), has(Items.STICK))
      .save(p_251297_);

    shaped(RecipeCategory.MISC, CoreItems.STONE_GEAR)
      .pattern(" C ")
      .pattern("CGC")
      .pattern(" C ")
      .define('C', Tags.Items.COBBLESTONE)
      .define('G', CommonItemTags.GEARS_WOOD)
      .unlockedBy(getHasName(CoreItems.WOODEN_GEAR.get()), inventoryTrigger(get(Items.COBBLESTONE, CoreItems.WOODEN_GEAR.get())))
      .save(p_251297_);

    shaped(RecipeCategory.MISC, CoreItems.IRON_GEAR)
      .pattern(" I ")
      .pattern("IGI")
      .pattern(" I ")
      .define('I', Tags.Items.INGOTS_IRON)
      .define('G', CommonItemTags.GEARS_STONE)
      .unlockedBy(getHasName(CoreItems.STONE_GEAR.get()), inventoryTrigger(get(Items.IRON_INGOT, CoreItems.STONE_GEAR.get())))
      .save(p_251297_);

    shaped(RecipeCategory.MISC, CoreItems.GOLD_GEAR)
      .pattern(" G ")
      .pattern("GIG")
      .pattern(" G ")
      .define('G', Tags.Items.INGOTS_GOLD)
      .define('I', CommonItemTags.GEARS_IRON)
      .unlockedBy(getHasName(CoreItems.IRON_GEAR.get()), inventoryTrigger(get(Items.GOLD_INGOT, CoreItems.IRON_GEAR.get())))
      .save(p_251297_);

    shaped(RecipeCategory.MISC, CoreItems.DIAMOND_GEAR)
      .pattern(" D ")
      .pattern("DGD")
      .pattern(" D ")
      .define('D', Tags.Items.GEMS_DIAMOND)
      .define('G', CommonItemTags.GEARS_GOLD)
      .unlockedBy(getHasName(CoreItems.GOLD_GEAR.get()), inventoryTrigger(get(Items.DIAMOND, CoreItems.GOLD_GEAR.get())))
      .save(p_251297_);

    shaped(RecipeCategory.MISC, CoreItems.WRENCH)
      .pattern("I I")
      .pattern(" S ")
      .pattern(" I ")
      .define('I', Tags.Items.INGOTS_IRON)
      .define('S', CommonItemTags.GEARS_STONE)
      .unlockedBy(getHasName(CoreItems.STONE_GEAR.get()), inventoryTrigger(get(Items.IRON_INGOT, CoreItems.STONE_GEAR.get())))
      .save(p_251297_);

    shaped(RecipeCategory.MISC, CoreItems.MAP_LOCATION)
      .pattern("PPP")
      .pattern("PYP")
      .pattern("PPP")
      .define('P', Items.PAPER)
      .define('Y', Tags.Items.DYES_YELLOW)
      .unlockedBy("has_paper", inventoryTrigger(get(Items.PAPER)))
      .unlockedBy("has_yellow_dye", inventoryTrigger(get(Items.YELLOW_DYE)))
      .save(p_251297_);

    shaped(RecipeCategory.MISC, CoreBlocks.WOODEN_ENGINE)
      // Original: "www", " g ", "GpG" with a piston in the bottom middle.
      .pattern("PPP")
      .pattern(" G ")
      .pattern("WTW")
      .define('P', ItemTags.PLANKS)
      .define('G', Tags.Items.GLASS)
      .define('W', CommonItemTags.GEARS_WOOD)
      .define('T', Items.PISTON)
      .unlockedBy("has_plank", inventoryTrigger(get(ItemTags.PLANKS)))
      .unlockedBy("has_glass", inventoryTrigger(get(Items.GLASS)))
      .unlockedBy("has_wooden_gear", inventoryTrigger(get(CoreItems.WOODEN_GEAR.get())))
      .save(p_251297_);

    shaped(RecipeCategory.MISC, CoreBlocks.BLUE_MARKER)
      .pattern("B")
      .pattern("R")
      .define('B', Tags.Items.DYES_BLUE)
      .define('R', Items.REDSTONE_TORCH)
      .unlockedBy("has_blue_dye", inventoryTrigger(get(Items.BLUE_DYE)))
      .unlockedBy("has_redstone_torch", inventoryTrigger(get(Items.REDSTONE_TORCH)))
      .save(p_251297_);

    shaped(RecipeCategory.MISC, CoreBlocks.PATH_MARKER)
      .pattern("G")
      .pattern("R")
      .define('G', Tags.Items.DYES_GREEN)
      .define('R', Items.REDSTONE_TORCH)
      .unlockedBy("has_green_dye", inventoryTrigger(get(Items.GREEN_DYE)))
      .unlockedBy("has_redstone_torch", inventoryTrigger(get(Items.REDSTONE_TORCH)))
      .save(p_251297_);

    shaped(RecipeCategory.MISC, CoreItems.PAINTBRUSH)
      .pattern(" SW")
      .pattern(" GS")
      .pattern("T  ")
      .define('S', Items.STRING)
      .define('G', CommonItemTags.GEARS_WOOD)
      .define('W', ItemTags.WOOL)
      .define('T', Tags.Items.RODS_WOODEN)
      .unlockedBy("has_string", inventoryTrigger(get(Items.STRING)))
      .unlockedBy("has_wooden_gear", inventoryTrigger(get(CoreItems.WOODEN_GEAR.get())))
      .unlockedBy("has_wool", inventoryTrigger(get(ItemTags.WOOL)))
      .save(p_251297_);

    CoreItems.COLORED_PAINTBRUSH.forEach((key, value) -> {
      //noinspection DataFlowIssue
      // Original: any paintbrush (OreDictionary.WILDCARD_VALUE) and a dye make a fresh brush of that colour.
      shapeless(RecipeCategory.MISC, value)
        .requires(value.get().getColoredItem())
        .requires(net.minecraft.world.item.crafting.Ingredient.of(java.util.stream.Stream.concat(
          java.util.stream.Stream.of(CoreItems.PAINTBRUSH.get()),
          CoreItems.COLORED_PAINTBRUSH.values().stream().map(net.minecraftforge.registries.RegistryObject::get))
          .map(net.minecraft.world.item.ItemStack::new)))
        .unlockedBy("has_" + key.getSerializedName().toLowerCase(Locale.ROOT) + "_dye", inventoryTrigger(get(value.get().getColoredItem())))
        .unlockedBy("has_nocolor_brush", inventoryTrigger(get(CoreItems.PAINTBRUSH.get())))
        .save(p_251297_);
    });
  }


}
