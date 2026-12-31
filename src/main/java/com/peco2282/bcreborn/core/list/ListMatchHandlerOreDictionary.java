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

import com.peco2282.bcreborn.api.StackHelper;
import com.peco2282.bcreborn.api.lists.ListMatchHandler;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Original {@code ListMatchHandlerOreDictionary}, with item tags for the ore dictionary. A tag such as
 * {@code forge:ingots/iron} has a type ({@code ingots}, the original "ingot") and a material ({@code iron}). TYPE
 * matches items of the same type, MATERIAL items of the same material (from the item's most specific tag, as the
 * original took the ore name with the most words), CLASS items sharing a tag that has
 * both ({@code ingots/iron}, the original "ingotIron"). Groups such as {@code forge:ingots} had no ore name.
 */
public class ListMatchHandlerOreDictionary extends ListMatchHandler {

  /** The wooden ore names of the original ("logWood", "treeSapling"...) are tags without a material in 1.20. */
  private static final Map<TagKey<Item>, Parts> VANILLA = Map.of(
    ItemTags.LOGS, new Parts("log", "wooden"), ItemTags.PLANKS, new Parts("plank", "wooden"),
    ItemTags.WOODEN_SLABS, new Parts("slab", "wooden"), ItemTags.WOODEN_STAIRS, new Parts("stair", "wooden"),
    ItemTags.SAPLINGS, new Parts("tree", "sapling"), ItemTags.LEAVES, new Parts("tree", "leaves"));

  /** A tag split as {@code type/material}, or null if it has no material part. */
  private record Parts(String type, String material) {
    @Nullable
    static Parts of(TagKey<Item> tag) {
      Parts vanilla = VANILLA.get(tag);
      if (vanilla != null) return vanilla;
      String path = tag.location().getPath();
      // Tools and armour had no ore names: ListMatchHandlerTools and ListMatchHandlerArmor know their types.
      if (path.startsWith("tools/") || path.startsWith("armors/")) return null;
      int slash = path.indexOf('/');
      if (slash <= 0 || slash == path.length() - 1) return null;
      return new Parts(path.substring(0, slash), path.substring(slash + 1));
    }

    String key(Type type) {
      return type == Type.MATERIAL ? material : this.type;
    }
  }

  /** The most specific tag (the longest path with a type and a material), like the original's longest ore name. */
  @Nullable
  private static Parts best(ItemStack stack) {
    return stack.getTags().map(Parts::of).filter(java.util.Objects::nonNull)
      .max(java.util.Comparator.comparingInt(parts -> parts.type().length() + parts.material().length())).orElse(null);
  }

  @Override
  public boolean matches(Type type, ItemStack stack, ItemStack target, boolean precise) {
    List<TagKey<Item>> stackTags = stack.getTags().toList();
    if (stackTags.isEmpty()) {
      // Original: no ore names, so TYPE falls back to the same item.
      return type == Type.TYPE && StackHelper.isMatchingItem(stack, target, false, false);
    }
    if (type == Type.CLASS) {
      List<TagKey<Item>> targetTags = target.getTags().toList();
      for (TagKey<Item> tag : stackTags) {
        if (Parts.of(tag) != null && targetTags.contains(tag)) return true;
      }
      // Without such a tag (stone, glass) only the item itself is left.
      return best(stack) == null && StackHelper.isMatchingItem(stack, target, false, false);
    }
    Parts parts = best(stack);
    if (parts == null) return type == Type.TYPE && StackHelper.isMatchingItem(stack, target, false, false);
    String key = parts.key(type);
    return target.getTags().map(Parts::of).anyMatch(other -> other != null && other.key(type).equals(key));
  }

  @Override
  public boolean isValidSource(Type type, ItemStack stack) {
    // Original: TYPE also works on items with subtypes; 1.20 lists no NBT variants, so only tags count.
    return stack.getTags().findAny().isPresent();
  }

  @Override
  public List<ItemStack> getClientExamples(Type type, ItemStack stack) {
    List<ItemStack> stacks = new ArrayList<>();
    if (type == Type.CLASS) {
      var tags = net.minecraftforge.registries.ForgeRegistries.ITEMS.tags();
      if (tags != null) stack.getTags().filter(tag -> Parts.of(tag) != null).forEach(tag -> tags.getTag(tag).forEach(item -> stacks.add(new ItemStack(item))));
      if (stacks.isEmpty()) stacks.add(new ItemStack(stack.getItem()));
      return stacks;
    }
    Parts parts = best(stack);
    if (parts == null) return stacks;
    String key = parts.key(type);
    var tags = net.minecraftforge.registries.ForgeRegistries.ITEMS.tags();
    if (tags == null) return stacks;
    tags.stream().forEach(tag -> {
      Parts other = Parts.of(tag.getKey());
      if (other != null && other.key(type).equals(key)) {
        tag.forEach(item -> {
          ItemStack example = new ItemStack(item);
          if (stacks.stream().noneMatch(existing -> existing.is(example.getItem()))) stacks.add(example);
        });
      }
    });
    return stacks;
  }
}
