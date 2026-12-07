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
package com.peco2282.bcreborn.transport.recipes;

import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.api.recipes.AssemblyRecipe;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.TransportItems;
import com.peco2282.bcreborn.transport.item.FacadeItem;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.StrictNBTIngredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Original {@code ItemFacade.addFacade()}: on the Assembly Table, three cobblestone structure pipes and a block make
 * six facades of that block, for 8000 RF. One recipe per block that can be a facade, made on every reload.
 */
public final class FacadeAssemblyRecipes {
  public static final int ENERGY = 8000;
  public static final int FACADES_PER_CRAFT = 6;
  public static final int STRUCTURE_PIPES = 3;
  /** Original: turning one facade hollow or back costs 160 RF. */
  public static final int TURN_ENERGY = 160;

  private FacadeAssemblyRecipes() {
  }

  public static ResourceLocation id(Block block) {
    ResourceLocation key = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(block);
    return BCRebornTransport.location("facade/" + key.getNamespace() + "/" + key.getPath());
  }

  /** The recipe {@code facade/<block>/<suffix>} of the original {@code <recipeId>:<suffix>}. */
  public static ResourceLocation suffixed(Block block, String suffix) {
    ResourceLocation base = id(block);
    return ResourceLocation.fromNamespaceAndPath(base.getNamespace(), base.getPath() + "/" + suffix);
  }

  /** One hollow facade of the block. */
  public static ItemStack hollow(BlockState state) {
    ItemStack stack = new ItemStack(TransportItems.FACADE.get());
    TransportItems.FACADE.get().setFacadeStates(stack, new FacadeItem.FacadeState[]{new FacadeItem.FacadeState(state, null, true)});
    return stack;
  }

  public static Collection<AssemblyRecipe> create() {
    List<AssemblyRecipe> recipes = new ArrayList<>();
    // Original: with facadeNoLaserRecipe the facades are crafted instead (FacadeCraftingRecipe).
    if (FacadeCraftingRecipe.enabled()) return recipes;
    FacadeItem facade = TransportItems.FACADE.get();
    Ingredient structurePipe = Ingredient.of(TransportBlocks.get(PipeType.STRUCTURE, PipeMaterial.COBBLESTONE).get());
    for (Block block : net.minecraftforge.registries.ForgeRegistries.BLOCKS) {
      BlockState state = block.defaultBlockState();
      if (block.asItem() == Items.AIR || !FacadeItem.isBlockValidForCreativeTab(state)) {
        continue;
      }
      List<Ingredient> ingredients = new ArrayList<>();
      for (int i = 0; i < STRUCTURE_PIPES; i++) {
        ingredients.add(structurePipe);
      }
      ingredients.add(Ingredient.of(block));
      ItemStack result = facade.getFacadeForBlock(state);
      // Original debug.printFacadeList.
      if (com.peco2282.bcreborn.common.config.ConfigValues.orDefault(com.peco2282.bcreborn.common.GeneralConfig::isPrintFacadeList, false)) {
        com.peco2282.bcreborn.api.core.BCLog.logger.info("Facade: {}", net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(block));
      }
      ItemStack hollow = hollow(state);
      recipes.add(new AssemblyRecipe(id(block), ingredients, result.copyWithCount(FACADES_PER_CRAFT), ENERGY, 0));
      // Original ":hollow", ":toHollow" and ":fromHollow".
      recipes.add(new AssemblyRecipe(suffixed(block, "hollow"), ingredients, hollow.copyWithCount(FACADES_PER_CRAFT), ENERGY, 0));
      recipes.add(new AssemblyRecipe(suffixed(block, "to_hollow"), List.of(StrictNBTIngredient.of(result)), hollow, TURN_ENERGY, 0));
      recipes.add(new AssemblyRecipe(suffixed(block, "from_hollow"), List.of(StrictNBTIngredient.of(hollow)), result, TURN_ENERGY, 0));
    }
    return recipes;
  }
}
