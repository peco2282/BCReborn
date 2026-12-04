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

import com.peco2282.bcreborn.common.config.ConfigValues;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.TransportConfig;
import com.peco2282.bcreborn.transport.TransportItems;
import com.peco2282.bcreborn.transport.TransportRecipeSerializers;
import com.peco2282.bcreborn.transport.item.FacadeItem;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Original {@code ItemFacade.addFacade()} with facadeNoLaserRecipe: facades are crafted instead of made on the
 * Assembly Table. A cobblestone structure pipe with three blocks beside it (top, middle, bottom) makes six facades,
 * with two (top and bottom) six hollow ones. Only active when the config is on.
 */
public class FacadeCraftingRecipe extends CustomRecipe {

  public FacadeCraftingRecipe(ResourceLocation id, CraftingBookCategory category) {
    super(id, category);
  }

  public static boolean enabled() {
    return ConfigValues.orDefault(TransportConfig::isFacadeNoLaserRecipe, false);
  }

  /** The facade the grid makes (count 6), or null. */
  @Nullable
  private static ItemStack result(CraftingContainer grid) {
    int width = grid.getWidth();
    int pipeSlot = -1;
    for (int i = 0; i < grid.getContainerSize(); i++) {
      if (grid.getItem(i).is(TransportBlocks.get(PipeType.STRUCTURE, PipeMaterial.COBBLESTONE).get().asItem())) {
        if (pipeSlot >= 0) return null;
        pipeSlot = i;
      }
    }
    if (pipeSlot < 0) return null;
    int row = pipeSlot / width;
    int col = pipeSlot % width;
    if (row == 0 || row == grid.getHeight() - 1) return null;
    for (int side : new int[]{-1, 1}) {
      int c = col + side;
      if (c < 0 || c >= width) continue;
      ItemStack top = grid.getItem((row - 1) * width + c);
      ItemStack middle = grid.getItem(row * width + c);
      ItemStack bottom = grid.getItem((row + 1) * width + c);
      if (top.isEmpty() || !(top.getItem() instanceof BlockItem blockItem) || !ItemStack.isSameItemSameTags(top, bottom)) continue;
      boolean hollow = middle.isEmpty();
      if (!hollow && !ItemStack.isSameItemSameTags(top, middle)) continue;
      int used = hollow ? 3 : 4;
      int filled = 0;
      for (int i = 0; i < grid.getContainerSize(); i++) {
        if (!grid.getItem(i).isEmpty()) filled++;
      }
      if (filled != used) continue;
      BlockState state = blockItem.getBlock().defaultBlockState();
      if (!FacadeItem.isValidBlockForFacade(state)) return null;
      ItemStack facade = new ItemStack(TransportItems.FACADE.get(), 6);
      TransportItems.FACADE.get().setFacadeStates(facade, new FacadeItem.FacadeState[]{new FacadeItem.FacadeState(state, null, hollow)});
      return facade;
    }
    return null;
  }

  @Override
  public boolean matches(CraftingContainer grid, Level level) {
    return enabled() && result(grid) != null;
  }

  @Override
  public ItemStack assemble(CraftingContainer grid, RegistryAccess access) {
    ItemStack result = enabled() ? result(grid) : null;
    return result == null ? ItemStack.EMPTY : result;
  }

  @Override
  public boolean canCraftInDimensions(int width, int height) {
    return width >= 2 && height >= 3;
  }

  @Override
  public RecipeSerializer<?> getSerializer() {
    return TransportRecipeSerializers.FACADE_CRAFTING.get();
  }
}
