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

import com.peco2282.bcreborn.transport.TransportItems;
import com.peco2282.bcreborn.transport.TransportRecipeSerializers;
import com.peco2282.bcreborn.transport.item.FacadeItem;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

/**
 * Original {@code ItemFacade.FacadeRecipe} ("facade turning helper"): a single facade alone in the grid turns its
 * block to the next orientation. The original cycled the metadata of logs and quartz pillars; here every block with
 * an axis turns to the next axis. Phased facades and blocks that cannot turn do not match.
 */
public class FacadeTurningRecipe extends CustomRecipe {

  public FacadeTurningRecipe(ResourceLocation id, CraftingBookCategory category) {
    super(id, category);
  }

  /** The only facade in the grid, or empty if the grid holds anything else. */
  private static ItemStack facade(CraftingContainer container) {
    ItemStack found = ItemStack.EMPTY;
    for (int i = 0; i < container.getContainerSize(); i++) {
      ItemStack stack = container.getItem(i);
      if (stack.isEmpty()) continue;
      if (!found.isEmpty() || !stack.is(TransportItems.FACADE.get())) return ItemStack.EMPTY;
      found = stack;
    }
    return found;
  }

  /** The facade's block turned to its next orientation, or null if it cannot turn. */
  public static @Nullable FacadeItem.FacadeState turned(ItemStack facade) {
    FacadeItem.FacadeState[] states = FacadeItem.getStates(facade);
    if (states.length != 1 || states[0].state() == null) return null;
    BlockState state = states[0].state();
    BlockState next;
    if (state.hasProperty(BlockStateProperties.AXIS)) {
      next = state.cycle(BlockStateProperties.AXIS);
    } else if (state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) {
      next = state.setValue(BlockStateProperties.HORIZONTAL_AXIS,
        state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
    } else {
      return null;
    }
    return new FacadeItem.FacadeState(next, states[0].wire(), states[0].hollow());
  }

  @Override
  public boolean matches(CraftingContainer container, Level level) {
    ItemStack facade = facade(container);
    return !facade.isEmpty() && turned(facade) != null;
  }

  @Override
  public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
    ItemStack facade = facade(container);
    FacadeItem.FacadeState state = facade.isEmpty() ? null : turned(facade);
    if (state == null) return ItemStack.EMPTY;
    ItemStack result = new ItemStack(TransportItems.FACADE.get());
    TransportItems.FACADE.get().setFacadeStates(result, new FacadeItem.FacadeState[]{state});
    return result;
  }

  @Override
  public boolean canCraftInDimensions(int width, int height) {
    return width * height >= 1;
  }

  @Override
  public RecipeSerializer<?> getSerializer() {
    return TransportRecipeSerializers.FACADE_TURNING.get();
  }
}
