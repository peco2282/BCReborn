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

import com.google.gson.JsonObject;
import com.peco2282.bcreborn.transport.TransportRecipeSerializers;
import com.peco2282.bcreborn.transport.pipe.PipeGlassColor;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.BeaconBeamBlock;
import org.jetbrains.annotations.Nullable;

/**
 * Pipe crafting recipes that carry the glass colour, which the original kept in the item damage of the pipe:
 * <ul>
 *   <li>{@link Shaped}: the original {@code buildPipe} made one recipe per glass colour ({@code blockGlass<Colour>}
 *   gives a pipe of that colour). Here one recipe takes clear or stained glass, and the result takes the colour of
 *   the glass in the grid.</li>
 *   <li>{@link Shapeless}: the original fluid / power conversions (and the way back) kept the item damage. Here the
 *   result copies the glass colour of the pipe in the grid.</li>
 * </ul>
 * The JSON is the vanilla shaped / shapeless format; only the result changes.
 */
public final class PipeGlassRecipes {
  private PipeGlassRecipes() {
  }

  /** The colour of a stained glass item, or null for clear glass and anything else. */
  public static @Nullable DyeColor glassColor(ItemStack stack) {
    return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof BeaconBeamBlock beam ? beam.getColor() : null;
  }

  public static class Shaped extends ShapedRecipe {
    public Shaped(ShapedRecipe recipe) {
      super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getWidth(), recipe.getHeight(),
        recipe.getIngredients(), recipe.getResultItem(RegistryAccess.EMPTY), recipe.showNotification());
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
      ItemStack result = super.assemble(container, access);
      for (int i = 0; i < container.getContainerSize(); i++) {
        DyeColor color = glassColor(container.getItem(i));
        if (color != null) return PipeGlassColor.with(result, color);
      }
      return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
      return TransportRecipeSerializers.PIPE_GLASS_SHAPED.get();
    }
  }

  public static class Shapeless extends ShapelessRecipe {
    public Shapeless(ShapelessRecipe recipe) {
      super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getResultItem(RegistryAccess.EMPTY), recipe.getIngredients());
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
      ItemStack result = super.assemble(container, access);
      for (int i = 0; i < container.getContainerSize(); i++) {
        ItemStack stack = container.getItem(i);
        if (PipeGlassColor.isPipe(stack) && PipeGlassColor.get(stack) != null) {
          return PipeGlassColor.with(result, PipeGlassColor.get(stack));
        }
      }
      return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
      return TransportRecipeSerializers.PIPE_GLASS_SHAPELESS.get();
    }
  }

  public static class ShapedSerializer implements RecipeSerializer<Shaped> {
    @Override
    public Shaped fromJson(ResourceLocation id, JsonObject json) {
      return new Shaped(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
    }

    @Override
    public @Nullable Shaped fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
      ShapedRecipe recipe = RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf);
      return recipe == null ? null : new Shaped(recipe);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buf, Shaped recipe) {
      RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
    }
  }

  public static class ShapelessSerializer implements RecipeSerializer<Shapeless> {
    @Override
    public Shapeless fromJson(ResourceLocation id, JsonObject json) {
      return new Shapeless(RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json));
    }

    @Override
    public @Nullable Shapeless fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
      ShapelessRecipe recipe = RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buf);
      return recipe == null ? null : new Shapeless(recipe);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buf, Shapeless recipe) {
      RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buf, recipe);
    }
  }
}
