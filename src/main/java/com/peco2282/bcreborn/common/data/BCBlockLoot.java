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
package com.peco2282.bcreborn.common.data;

import com.peco2282.bcreborn.BCReborn;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.pipe.PipeGlassColor;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.functions.CopyNbtFunction;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.Set;

public class BCBlockLoot extends BlockLootSubProvider {
  protected BCBlockLoot() {
    super(Set.of(), FeatureFlags.REGISTRY.allFlags());
  }

  @Override
  protected void generate() {
    // Every block of the mod drops itself; blocks declared with noLootTable() are skipped in getKnownBlocks().
    for (Block block : getKnownBlocks()) {
      if (block instanceof PipeBlock) {
        // Original BlockGenericPipe: a stained pipe drops as a stained pipe item.
        // It ignores the chance an explosion passes, so a pipe always drops (no survives_explosion condition).
        this.add(block, LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
          .add(LootItem.lootTableItem(block))).apply(CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY)
          .copy(PipeGlassColor.TAG, BlockItem.BLOCK_ENTITY_TAG + "." + PipeGlassColor.TAG)));
      } else if (block.asItem() != Items.AIR) {
        this.dropSelf(block);
      }
    }
  }

  @Override
  protected Iterable<Block> getKnownBlocks() {
    return ForgeRegistries.BLOCKS.getEntries().stream()
      .filter(entry -> entry.getKey().location().getNamespace().startsWith(BCReborn.MOD_ID_BASE))
      .map(Map.Entry::getValue)
      .filter(block -> !BuiltInLootTables.EMPTY.equals(block.getLootTable()))
      .toList();
  }
}
