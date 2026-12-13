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
package com.peco2282.bcreborn.transport;

import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.common.bean.InitRegister;
import com.peco2282.bcreborn.transport.recipes.PipeColoringRecipe;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.registries.RegistryObject;

/** Crafting recipes of the transport module that are code, not JSON patterns. */
@InitRegister(modId = BCRebornTransport.MODID)
public final class TransportRecipeSerializers {
  public static final RegistryObject<SimpleCraftingRecipeSerializer<PipeColoringRecipe>> PIPE_COLORING =
    BCRebornTransport.getRegistry().registerRecipeSerializer("pipe_coloring",
      () -> new SimpleCraftingRecipeSerializer<>(PipeColoringRecipe::new));

  public static final RegistryObject<SimpleCraftingRecipeSerializer<com.peco2282.bcreborn.transport.recipes.FacadeTurningRecipe>> FACADE_TURNING =
    BCRebornTransport.getRegistry().registerRecipeSerializer("facade_turning",
      () -> {
        // Registered with the serializers: Forge reads recipe conditions through CraftingHelper.
        net.minecraftforge.common.crafting.CraftingHelper.register(com.peco2282.bcreborn.transport.recipes.TransportConfigCondition.SERIALIZER);
        return new SimpleCraftingRecipeSerializer<>(com.peco2282.bcreborn.transport.recipes.FacadeTurningRecipe::new);
      });

  public static final RegistryObject<SimpleCraftingRecipeSerializer<com.peco2282.bcreborn.transport.recipes.FacadeCraftingRecipe>> FACADE_CRAFTING =
    BCRebornTransport.getRegistry().registerRecipeSerializer("facade_crafting",
      () -> new SimpleCraftingRecipeSerializer<>(com.peco2282.bcreborn.transport.recipes.FacadeCraftingRecipe::new));

  /** Item pipe recipes: the pipe takes the colour of the stained glass in the grid. */
  public static final RegistryObject<com.peco2282.bcreborn.transport.recipes.PipeGlassRecipes.ShapedSerializer> PIPE_GLASS_SHAPED =
    BCRebornTransport.getRegistry().registerRecipeSerializer("pipe_glass_shaped",
      com.peco2282.bcreborn.transport.recipes.PipeGlassRecipes.ShapedSerializer::new);

  /** Pipe conversions (sealant, redstone and back): the result keeps the glass colour of the pipe. */
  public static final RegistryObject<com.peco2282.bcreborn.transport.recipes.PipeGlassRecipes.ShapelessSerializer> PIPE_GLASS_SHAPELESS =
    BCRebornTransport.getRegistry().registerRecipeSerializer("pipe_glass_shapeless",
      com.peco2282.bcreborn.transport.recipes.PipeGlassRecipes.ShapelessSerializer::new);

  private TransportRecipeSerializers() {
  }
}
