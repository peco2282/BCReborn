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
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.CompoundIngredient;
import com.peco2282.bcreborn.common.data.tag.CommonItemTags;
import com.peco2282.bcreborn.transport.TransportRecipeSerializers;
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
      .define('b', CommonItemTags.GEARS_STONE)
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
        convertItemPipe(consumer, material, block.get(), Ingredient.of(TransportItems.PIPE_SEALANT.get()), "sealant");
      } else if (type == PipeType.ENERGY) {
        // Original: redstone + item pipe -> kinesis (power) pipe.
        convertItemPipe(consumer, material, block.get(), Ingredient.of(Tags.Items.DUSTS_REDSTONE), "redstone");
      } else if (type == PipeType.STRUCTURE) {
        // Original: cobblestone, gravel, cobblestone -> 8 structure pipes.
        shaped(RecipeCategory.MISC, block.get()::asItem, 8)
          .pattern("CGC")
          .define('C', Tags.Items.COBBLESTONE)
          .define('G', Tags.Items.GRAVEL)
          .unlockedBy(getHasName(Items.GRAVEL), has(Items.GRAVEL))
          .save(consumer);
        // Original buildPipe: the stained variants of the structure pipe take stained glass instead of the gravel.
        shaped(RecipeCategory.MISC, block.get()::asItem, 8)
          .pattern("CGC")
          .define('C', Tags.Items.COBBLESTONE)
          .define('G', Tags.Items.STAINED_GLASS)
          .unlockedBy("has_stained_glass", has(Tags.Items.STAINED_GLASS))
          .save(withSerializer(consumer, TransportRecipeSerializers.PIPE_GLASS_SHAPED),
            BCRebornTransport.location(com.peco2282.bcreborn.common.utils.RegistryKeys.of(block.get().asItem()).getPath() + "_stained"));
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
                                      Ingredient additive, String additiveName) {
    ItemLike itemPipe = TransportBlocks.get(PipeType.ITEM, material).get();
    // Original buildPipe: both directions keep the glass colour (item damage) of the pipe.
    Consumer<FinishedRecipe> keepColor = withSerializer(consumer, TransportRecipeSerializers.PIPE_GLASS_SHAPELESS);
    shapeless(RecipeCategory.MISC, result::asItem)
      .requires(itemPipe)
      .requires(additive)
      .unlockedBy(getHasName(itemPipe), has(itemPipe))
      .save(keepColor, BCRebornTransport.location(com.peco2282.bcreborn.common.utils.RegistryKeys.of(result.asItem()).getPath() + "_from_" + additiveName));
    // Original buildPipe: the converted pipe crafts back into its item pipe on its own.
    shapeless(RecipeCategory.MISC, itemPipe::asItem)
      .requires(result)
      .unlockedBy(getHasName(result), has(result))
      .save(keepColor, BCRebornTransport.location(com.peco2282.bcreborn.common.utils.RegistryKeys.of(itemPipe.asItem()).getPath() + "_from_"
        + com.peco2282.bcreborn.common.utils.RegistryKeys.of(result.asItem()).getPath()));
  }

  /**
   * Original {@code buildPipe(clas, A, "blockGlassColorless", C)}: a row of material, glass, material makes 8 pipes.
   * Stained glass makes 8 pipes of that colour ({@link com.peco2282.bcreborn.transport.recipes.PipeGlassRecipes}).
   */
  private static void buildItemPipe(Consumer<FinishedRecipe> consumer, PipeMaterial material, ItemLike result) {
    Ingredient[] sides = getIngredients(material);
    shaped(RecipeCategory.MISC, result::asItem, 8)
      .pattern("AGC")
      .define('A', sides[0])
      .define('G', CompoundIngredient.of(Ingredient.of(Tags.Items.GLASS_COLORLESS), Ingredient.of(Tags.Items.STAINED_GLASS)))
      .define('C', sides[1])
      .unlockedBy("has_glass", has(Tags.Items.GLASS_COLORLESS))
      .save(withSerializer(consumer, TransportRecipeSerializers.PIPE_GLASS_SHAPED));
  }

  /** Original BuildCraftTransport.preInit: the left and right ingredient of each item pipe. */
  private static Ingredient[] getIngredients(PipeMaterial material) {
    return switch (material) {
      case WOOD -> both(Ingredient.of(ItemTags.PLANKS));
      case COBBLESTONE -> both(Ingredient.of(Tags.Items.COBBLESTONE));
      case STONE -> both(Ingredient.of(Items.STONE));
      case GOLD -> both(Ingredient.of(Tags.Items.INGOTS_GOLD));
      case IRON -> both(Ingredient.of(Tags.Items.INGOTS_IRON));
      case DIAMOND -> both(Ingredient.of(Tags.Items.GEMS_DIAMOND));
      case EMERALD -> both(Ingredient.of(Tags.Items.GEMS_EMERALD));
      case OBSIDIAN -> both(Ingredient.of(Tags.Items.OBSIDIAN));
      case QUARTZ -> both(Ingredient.of(Tags.Items.STORAGE_BLOCKS_QUARTZ));
      case VOID -> new Ingredient[]{Ingredient.of(Tags.Items.DYES_BLACK), Ingredient.of(Tags.Items.DUSTS_REDSTONE)};
      case CLAY -> both(Ingredient.of(Items.CLAY));
      case SANDSTONE -> both(Ingredient.of(Items.SANDSTONE));
      case LAPIS -> both(Ingredient.of(Tags.Items.STORAGE_BLOCKS_LAPIS));
      case DAIZULI -> new Ingredient[]{Ingredient.of(Tags.Items.STORAGE_BLOCKS_LAPIS), Ingredient.of(Tags.Items.GEMS_DIAMOND)};
      case EMZULI -> new Ingredient[]{Ingredient.of(Tags.Items.STORAGE_BLOCKS_LAPIS), Ingredient.of(Tags.Items.GEMS_EMERALD)};
      case STRIPES -> both(Ingredient.of(CommonItemTags.GEARS_GOLD));
    };
  }

  private static Ingredient[] both(Ingredient ingredient) {
    return new Ingredient[]{ingredient, ingredient};
  }
}
