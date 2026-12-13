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
package com.peco2282.bcreborn.silicon.data;

import com.peco2282.bcreborn.common.data.BCRecipeHelper;
import com.peco2282.bcreborn.common.data.tag.CommonItemTags;
import com.peco2282.bcreborn.silicon.SiliconItems;
import com.peco2282.bcreborn.silicon.SiliconBlocks;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.Tags;

import java.util.function.Consumer;

public class SiliconRecipe extends BCRecipeHelper {
  /** Original BuildCraftSilicon.loadRecipes(): obsidian frames, and a Redstone Chipset for five of the six tables. */
  public static void build(Consumer<FinishedRecipe> consumer) {
    // The original registered the laser in all four orientations.
    String[][] laser = {{"ORR", "DDR", "ORR"}, {"RRO", "RDD", "RRO"}, {"RRR", "RDR", "ODO"}, {"ODO", "RDR", "RRR"}};
    String[] suffix = {"", "_west", "_up", "_down"};
    for (int i = 0; i < laser.length; i++) {
      var builder = shaped(RecipeCategory.REDSTONE, SiliconBlocks.LASER)
        .pattern(laser[i][0])
        .pattern(laser[i][1])
        .pattern(laser[i][2])
        .define('O', Tags.Items.OBSIDIAN)
        .define('R', Tags.Items.DUSTS_REDSTONE)
        .define('D', Tags.Items.GEMS_DIAMOND)
        .unlockedBy(getHasName(Items.DIAMOND), has(Items.DIAMOND));
      if (i == 0) builder.save(consumer);
      else builder.save(consumer, com.peco2282.bcreborn.BCRebornSilicon.location("laser" + suffix[i]));
    }

    shaped(RecipeCategory.REDSTONE, SiliconBlocks.ASSEMBLY_TABLE)
      .pattern("ODO")
      .pattern("ORO")
      .pattern("OGO")
      .define('O', Tags.Items.OBSIDIAN)
      .define('R', Tags.Items.DUSTS_REDSTONE)
      .define('D', Tags.Items.GEMS_DIAMOND)
      .define('G', CommonItemTags.GEARS_DIAMOND)
      .unlockedBy(getHasName(Items.OBSIDIAN), has(Items.OBSIDIAN))
      .save(consumer);

    shaped(RecipeCategory.REDSTONE, SiliconBlocks.ADVANCED_CRAFTING_TABLE)
      .pattern("OWO")
      .pattern("OCO")
      .pattern("ORO")
      .define('O', Tags.Items.OBSIDIAN)
      .define('W', Items.CRAFTING_TABLE)
      .define('C', Tags.Items.CHESTS_WOODEN)
      .define('R', SiliconItems.REDSTONE_CHIPSET.get())
      .unlockedBy(getHasName(SiliconItems.REDSTONE_CHIPSET.get()), has(SiliconItems.REDSTONE_CHIPSET.get()))
      .save(consumer);

    shaped(RecipeCategory.REDSTONE, SiliconBlocks.INTEGRATION_TABLE)
      .pattern("OIO")
      .pattern("OCO")
      .pattern("OGO")
      .define('O', Tags.Items.OBSIDIAN)
      .define('I', Tags.Items.INGOTS_GOLD)
      .define('C', SiliconItems.REDSTONE_CHIPSET.get())
      .define('G', CommonItemTags.GEARS_DIAMOND)
      .unlockedBy(getHasName(SiliconItems.REDSTONE_CHIPSET.get()), has(SiliconItems.REDSTONE_CHIPSET.get()))
      .save(consumer);

    shaped(RecipeCategory.REDSTONE, SiliconBlocks.CHARGING_TABLE)
      .pattern("OIO")
      .pattern("OCO")
      .pattern("OGO")
      .define('O', Tags.Items.OBSIDIAN)
      .define('I', Tags.Items.DUSTS_REDSTONE)
      .define('C', SiliconItems.REDSTONE_CHIPSET.get())
      .define('G', CommonItemTags.GEARS_GOLD)
      .unlockedBy(getHasName(SiliconItems.REDSTONE_CHIPSET.get()), has(SiliconItems.REDSTONE_CHIPSET.get()))
      .save(consumer);

    shaped(RecipeCategory.REDSTONE, SiliconBlocks.PROGRAMMING_TABLE)
      .pattern("OCO")
      .pattern("ORO")
      .pattern("OGO")
      .define('O', Tags.Items.OBSIDIAN)
      .define('C', Tags.Items.GEMS_EMERALD)
      .define('R', SiliconItems.REDSTONE_CHIPSET.get())
      .define('G', CommonItemTags.GEARS_DIAMOND)
      .unlockedBy(getHasName(SiliconItems.REDSTONE_CHIPSET.get()), has(SiliconItems.REDSTONE_CHIPSET.get()))
      .save(consumer);

    shaped(RecipeCategory.REDSTONE, SiliconBlocks.STAMPING_TABLE)
      .pattern("OWO")
      .pattern("ORO")
      .pattern("OGO")
      .define('O', Tags.Items.OBSIDIAN)
      .define('W', Items.CRAFTING_TABLE)
      .define('R', SiliconItems.REDSTONE_CHIPSET.get())
      .define('G', CommonItemTags.GEARS_GOLD)
      .unlockedBy(getHasName(SiliconItems.REDSTONE_CHIPSET.get()), has(SiliconItems.REDSTONE_CHIPSET.get()))
      .save(consumer);

    shaped(RecipeCategory.REDSTONE, SiliconBlocks.PACKAGER)
      .pattern(" I ")
      .pattern("ICI")
      .pattern(" P ")
      .define('I', Tags.Items.INGOTS_IRON)
      .define('C', Items.CRAFTING_TABLE)
      .define('P', Items.PISTON)
      .unlockedBy(getHasName(Items.PISTON), has(Items.PISTON))
      .save(consumer);
  }
}
