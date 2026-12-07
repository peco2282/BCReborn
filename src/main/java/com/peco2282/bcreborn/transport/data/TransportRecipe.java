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
package com.peco2282.bcreborn.transport.data;

import net.minecraftforge.common.Tags;
import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.transport.TransportItems;
import com.peco2282.bcreborn.common.data.BCRecipeHelper;
import com.peco2282.bcreborn.core.CoreItems;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.function.Consumer;

public class TransportRecipe extends BCRecipeHelper {
  public static void build(Consumer<FinishedRecipe> consumer) {
    buildSealant(consumer);
    // Original PipeColoringRecipe: eight pipes and a dye stain them, a water bucket washes them.
    net.minecraft.data.recipes.SpecialRecipeBuilder.special(com.peco2282.bcreborn.transport.TransportRecipeSerializers.PIPE_COLORING.get())
      .save(consumer, com.peco2282.bcreborn.BCRebornTransport.location("pipe_coloring").toString());
    // Original BuildCraftTransport: structure pipes around a gold ingot, a stone gear and redstone make 4 adapters.
    shaped(RecipeCategory.MISC, TransportItems.POWER_ADAPTER.get()::asItem, 4)
      .pattern("scs")
      .pattern("sbs")
      .pattern("sas")
      .define('s', TransportBlocks.get(PipeType.STRUCTURE, PipeMaterial.COBBLESTONE).get())
      .define('c', Tags.Items.INGOTS_GOLD)
      .define('b', com.peco2282.bcreborn.core.CoreItems.STONE_GEAR.get())
      .define('a', Items.REDSTONE)
      .unlockedBy("has_stone_gear", has(com.peco2282.bcreborn.core.CoreItems.STONE_GEAR.get()))
      .save(consumer);
    // Original ItemFacade.FacadeRecipe: a facade alone in the grid turns its block.
    net.minecraft.data.recipes.SpecialRecipeBuilder.special(com.peco2282.bcreborn.transport.TransportRecipeSerializers.FACADE_TURNING.get())
      .save(consumer, com.peco2282.bcreborn.BCRebornTransport.location("facade_turning").toString());
    // Original facadeNoLaserRecipe: facades crafted instead of assembled (only active with that config).
    net.minecraft.data.recipes.SpecialRecipeBuilder.special(com.peco2282.bcreborn.transport.TransportRecipeSerializers.FACADE_CRAFTING.get())
      .save(consumer, com.peco2282.bcreborn.BCRebornTransport.location("facade_crafting").toString());
    // Original BuildCraftTransport: a cobblestone structure pipe makes 4 pipe plugs.
    shapeless(RecipeCategory.MISC, TransportItems.PIPE_PLUG, 4)
      .requires(TransportBlocks.get(PipeType.STRUCTURE, PipeMaterial.COBBLESTONE).get())
      .unlockedBy("has_structure_pipe", has(TransportBlocks.get(PipeType.STRUCTURE, PipeMaterial.COBBLESTONE).get()))
      .save(consumer);
    // Original TransportSiliconRecipes: a wrench and a redstone chipset make a gate copier.
    shapeless(RecipeCategory.TOOLS, TransportItems.GATE_COPIER)
      .requires(com.peco2282.bcreborn.core.CoreItems.WRENCH.get())
      .requires(com.peco2282.bcreborn.silicon.SiliconItems.REDSTONE_CHIPSET.get())
      .unlockedBy("has_chipset", has(com.peco2282.bcreborn.silicon.SiliconItems.REDSTONE_CHIPSET.get()))
      .save(consumer);
    // Original BuildCraftTransport: planks around a diamond pipe, a chest and a piston.
    shaped(RecipeCategory.MISC, TransportBlocks.FILTERED_BUFFER.get()::asItem, 1)
      .pattern("wdw")
      .pattern("wcw")
      .pattern("wpw")
      .define('w', ItemTags.PLANKS)
      .define('d', TransportBlocks.get(PipeType.ITEM, PipeMaterial.DIAMOND).get())
      .define('c', Tags.Items.CHESTS_WOODEN)
      .define('p', Items.PISTON)
      .unlockedBy(getHasName(Items.PISTON), has(Items.PISTON))
      .save(consumer);
    TransportBlocks.pipesForEach((type, material, block) -> {
      if (type == PipeType.ITEM) {
        buildItemPipe(consumer, material, block.get());
      } else if (type == PipeType.FLUID) {
        // Original: pipe sealant + item pipe -> fluid pipe.
        convertItemPipe(consumer, material, block.get(), TransportItems.PIPE_SEALANT.get(), "sealant");
      } else if (type == PipeType.ENERGY) {
        // Original: redstone + item pipe -> kinesis (power) pipe.
        convertItemPipe(consumer, material, block.get(), Items.REDSTONE, "redstone");
      } else if (type == PipeType.STRUCTURE) {
        // Original: cobblestone, gravel, cobblestone -> 8 structure pipes.
        shaped(RecipeCategory.MISC, block.get()::asItem, 8)
          .pattern("CGC")
          .define('C', Items.COBBLESTONE)
          .define('G', Items.GRAVEL)
          .unlockedBy(getHasName(Items.GRAVEL), has(Items.GRAVEL))
          .save(consumer);
      }
    });
  }

  private static void buildSealant(Consumer<FinishedRecipe> consumer) {
    // Original: cactus green -> pipe sealant.
    shapeless(RecipeCategory.MISC, TransportItems.PIPE_SEALANT)
      .requires(Tags.Items.DYES_GREEN)
      .unlockedBy("has_green_dye", has(Tags.Items.DYES_GREEN))
      .save(consumer);
    // Original: a slimeball makes sealant too when slimeballWaterproofRecipe is on (off by default).
    ResourceLocation slime = com.peco2282.bcreborn.BCRebornTransport.location("pipe_sealant_from_slime_ball");
    net.minecraftforge.common.crafting.ConditionalRecipe.builder()
      .addCondition(new com.peco2282.bcreborn.transport.recipes.TransportConfigCondition(
        com.peco2282.bcreborn.transport.recipes.TransportConfigCondition.SLIMEBALL_SEALANT))
      .addRecipe(c -> shapeless(RecipeCategory.MISC, TransportItems.PIPE_SEALANT)
        .requires(Tags.Items.SLIMEBALLS)
        .unlockedBy("has_slime_ball", has(Tags.Items.SLIMEBALLS))
        .save(c, slime))
      .build(consumer, slime);
  }

  private static void convertItemPipe(Consumer<FinishedRecipe> consumer, PipeMaterial material, ItemLike result,
                                      ItemLike additive, String additiveName) {
    ItemLike itemPipe = TransportBlocks.get(PipeType.ITEM, material).get();
    shapeless(RecipeCategory.MISC, result::asItem)
      .requires(itemPipe)
      .requires(additive)
      .unlockedBy(getHasName(itemPipe), has(itemPipe))
      .save(consumer, BCRebornTransport.location(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(result.asItem()).getPath() + "_from_" + additiveName));
    // Original buildPipe: the converted pipe crafts back into its item pipe on its own.
    shapeless(RecipeCategory.MISC, itemPipe::asItem)
      .requires(result)
      .unlockedBy(getHasName(result), has(result))
      .save(consumer, BCRebornTransport.location(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(itemPipe.asItem()).getPath() + "_from_"
        + net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(result.asItem()).getPath()));
  }

  private static void buildItemPipe(Consumer<FinishedRecipe> consumer, PipeMaterial material, ItemLike result) {
    ItemLike ingredient = getIngredient(material);
    if (ingredient == null) return;

    shaped(RecipeCategory.MISC, result::asItem, 8)
      .pattern("GMG")
      .define('G', Items.GLASS)
      .define('M', ingredient)
      .unlockedBy(getHasName(ingredient), has(ingredient))
      .save(consumer);
  }

  private static ItemLike getIngredient(PipeMaterial material) {
    return switch (material) {
      case WOOD -> Items.OAK_PLANKS;
      case COBBLESTONE -> Items.COBBLESTONE;
      case STONE -> Items.STONE;
      case GOLD -> Items.GOLD_INGOT;
      case IRON -> Items.IRON_INGOT;
      case DIAMOND -> Items.DIAMOND;
      case EMERALD -> Items.EMERALD;
      case OBSIDIAN -> Items.OBSIDIAN;
      case QUARTZ -> Items.QUARTZ;
      case VOID -> Items.INK_SAC;
      case CLAY -> Items.CLAY_BALL;
      case SANDSTONE -> Items.SANDSTONE;
      case LAPIS -> Items.LAPIS_LAZULI;
      case DAIZULI -> Items.LAPIS_BLOCK;
      case EMZULI -> Items.EMERALD_BLOCK;
      case STRIPES -> CoreItems.GOLD_GEAR.get();
    };
  }
}
