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

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registry names of things that are registered. Forge's getKey() / getId() are nullable for unregistered entries;
 * asking for the name of one is a bug, so these fail loudly instead of returning null.
 */
public final class RegistryKeys {
  private RegistryKeys() {
  }

  public static ResourceLocation of(ItemLike item) {
    Item asItem = item.asItem();
    return require(ForgeRegistries.ITEMS.getKey(asItem), asItem);
  }

  public static ResourceLocation of(Block block) {
    return require(ForgeRegistries.BLOCKS.getKey(block), block);
  }

  public static ResourceLocation of(Fluid fluid) {
    return require(ForgeRegistries.FLUIDS.getKey(fluid), fluid);
  }

  public static ResourceLocation of(RegistryObject<?> object) {
    return require(object.getId(), object);
  }

  private static ResourceLocation require(@org.jetbrains.annotations.Nullable ResourceLocation key, Object what) {
    if (key == null) throw new IllegalStateException(what + " is not registered");
    return key;
  }
}
