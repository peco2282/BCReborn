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
package com.peco2282.bcreborn.common.utils;

import com.peco2282.bcreborn.api.IToolWrench;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The original IToolWrench was the interop contract other mods implemented. In 1.20 mods share wrenches through the
 * {@code forge:tools/wrench} item tag, so a tagged wrench of another mod works on BuildCraft blocks too.
 */
public final class Wrenches {
  public static final TagKey<Item> WRENCH_TAG = ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "tools/wrench"));

  /** A wrench from another mod: it may always wrench and has nothing to do afterwards. */
  private static final IToolWrench FOREIGN = new IToolWrench() {
    @Override
    public boolean canWrench(Player player, BlockPos pos) {
      return true;
    }

    @Override
    public void wrenchUsed(Player player, BlockPos pos) {
    }
  };

  private Wrenches() {
  }

  /**
   * The held wrench: a BuildCraft one, or another mod's tagged wrench; null for anything else. Typed as Object so
   * callers can keep the {@code asWrench(stack) instanceof IToolWrench wrench} pattern.
   */
  public static @Nullable Object asWrench(ItemStack stack) {
    if (stack.getItem() instanceof IToolWrench wrench) return wrench;
    return !stack.isEmpty() && stack.is(WRENCH_TAG) ? FOREIGN : null;
  }
}
