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
package com.peco2282.bcreborn.core.list;


import com.peco2282.bcreborn.api.lists.ListMatchHandler;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Original {@code getToolClasses()}: what a tool is made to dig, whatever it is made of. */
public class ListMatchHandlerTools extends ListMatchHandler {
  private static Set<ToolAction> toolClasses(ItemStack stack) {
    return Stream.of(ToolActions.PICKAXE_DIG, ToolActions.AXE_DIG, ToolActions.SHOVEL_DIG, ToolActions.HOE_DIG, ToolActions.SWORD_DIG)
      .filter(stack::canPerformAction).collect(Collectors.toSet());
  }

  @Override
  public boolean matches(Type type, ItemStack stack, ItemStack target, boolean precise) {
    if (type != Type.TYPE) return false;
    Set<ToolAction> source = toolClasses(stack);
    Set<ToolAction> other = toolClasses(target);
    if (source.isEmpty() || other.isEmpty()) return false;
    // Precise: no more classes than the source, so a multi tool is not a pickaxe.
    return (!precise || source.size() == other.size()) && other.containsAll(source);
  }

  @Override
  public boolean isValidSource(Type type, ItemStack stack) {
    return !toolClasses(stack).isEmpty();
  }
}
