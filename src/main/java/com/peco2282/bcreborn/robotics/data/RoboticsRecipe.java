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
package com.peco2282.bcreborn.robotics.data;

import com.peco2282.bcreborn.common.data.BCRecipeHelper;
import com.peco2282.bcreborn.robotics.RoboticsBlocks;
import com.peco2282.bcreborn.robotics.RoboticsItems;
import com.peco2282.bcreborn.silicon.SiliconItems;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import com.peco2282.bcreborn.common.data.tag.CommonItemTags;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.Tags;

import java.util.function.Consumer;

public class RoboticsRecipe extends BCRecipeHelper {
  /** Original BuildCraftRobotics.loadRecipes(). */
  public static void build(Consumer<FinishedRecipe> consumer) {
    shaped(RecipeCategory.MISC, RoboticsItems.ROBOT)
      .pattern("PPP")
      .pattern("PRP")
      .pattern("C C")
      .define('P', Tags.Items.INGOTS_IRON)
      .define('R', SiliconItems.REDSTONE_CRYSTAL.get())
      .define('C', SiliconItems.DIAMOND_CHIPSET.get())
      .unlockedBy(getHasName(SiliconItems.DIAMOND_CHIPSET.get()), has(SiliconItems.DIAMOND_CHIPSET.get()))
      .save(consumer);

    shaped(RecipeCategory.MISC, () -> RoboticsItems.REDSTONE_BOARDS.get("clean").get())
      .pattern("PPP")
      .pattern("PRP")
      .pattern("PPP")
      .define('P', Items.PAPER)
      .define('R', Tags.Items.DUSTS_REDSTONE)
      .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
      .save(consumer);

    shaped(RecipeCategory.REDSTONE, RoboticsBlocks.ZONE_PLAN)
      .pattern("IRI")
      .pattern("GMG")
      .pattern("IDI")
      .define('I', Tags.Items.INGOTS_IRON)
      .define('R', Tags.Items.DUSTS_REDSTONE)
      .define('G', CommonItemTags.GEARS_GOLD)
      .define('M', Items.MAP)
      .define('D', CommonItemTags.GEARS_DIAMOND)
      .unlockedBy(getHasName(Items.MAP), has(Items.MAP))
      .save(consumer);

    shaped(RecipeCategory.REDSTONE, RoboticsBlocks.REQUESTER)
      .pattern("IPI")
      .pattern("GCG")
      .pattern("IRI")
      .define('I', Tags.Items.INGOTS_IRON)
      .define('P', Items.PISTON)
      .define('G', CommonItemTags.GEARS_IRON)
      .define('C', Tags.Items.CHESTS_WOODEN)
      .define('R', Tags.Items.DUSTS_REDSTONE)
      .unlockedBy(getHasName(Items.PISTON), has(Items.PISTON))
      .save(consumer);

    shaped(RecipeCategory.MISC, RoboticsItems.ROBOT_STATION)
      .pattern(" I ")
      .pattern("ICI")
      .define('I', Tags.Items.INGOTS_IRON)
      .define('C', SiliconItems.GOLD_CHIPSET.get())
      .unlockedBy(getHasName(SiliconItems.GOLD_CHIPSET.get()), has(SiliconItems.GOLD_CHIPSET.get()))
      .save(consumer);
  }
}
