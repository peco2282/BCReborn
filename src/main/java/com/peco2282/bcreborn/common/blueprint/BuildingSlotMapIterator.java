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
package com.peco2282.bcreborn.common.blueprint;


import com.peco2282.bcreborn.common.builder.AbstractBuilderBlockEntity;
import com.peco2282.bcreborn.common.builder.BuilderItemMetaPair;
import com.peco2282.bcreborn.common.builder.BuildingSlotBlock;
import com.peco2282.bcreborn.energy.fluids.Tank;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class BuildingSlotMapIterator {
  /** Original: builderMaxIterationsPerItemFactor (4 times as many in creative). */
  public static int maxPerItem(boolean creative) {
    int factor = com.peco2282.bcreborn.common.config.ConfigValues.orDefault(
      com.peco2282.bcreborn.core.CoreConfig::getBuilderMaxIterationsPerItemFactor, 1024);
    return creative ? factor * 4 : factor;
  }
  private final BptBuilderBlueprint builderBlueprint;
  private final Map<BuilderItemMetaPair, List<BuildingSlotBlock>> slotMap;
  private final Set<BuilderItemMetaPair> availablePairs = new HashSet<>();
  private final boolean isCreative;
  private Iterator<BuilderItemMetaPair> keyIterator;
  private BuilderItemMetaPair currentKey;
  private List<BuildingSlotBlock> slots;
  private int slotPos, slotFound;

  public BuildingSlotMapIterator(BptBuilderBlueprint builderBlueprint, @Nullable AbstractBuilderBlockEntity builder) {
    this.builderBlueprint = builderBlueprint;
    this.slotMap = builderBlueprint.buildList;
    int[] buildStageOccurences = builderBlueprint.buildStageOccurences;
    // Original: without a builder (a robot reserving slots) every slot is offered, as in creative.
    this.isCreative = builder == null || com.peco2282.bcreborn.common.utils.Utils.server(builder.getLevel()).getDefaultGameType() == GameType.CREATIVE;

    reset();
  }

  public void refresh(@Nullable AbstractBuilderBlockEntity builder) {
    if (builder != null && !isCreative) {
      availablePairs.clear();
      availablePairs.add(new BuilderItemMetaPair(ItemStack.EMPTY));

      for (ItemStack stack : builder.getInventoryList()) {
        if (stack != null && !stack.isEmpty()) {
          availablePairs.add(new BuilderItemMetaPair(stack));
        }
      }
      for (Tank t : builder.getFluidTanks()) {
        if (!t.getFluid().isEmpty() && t.getFluid().getFluid() != null) {
          // A fluid source block is keyed by the bucket of its fluid (SchematicFluid's requirement).
          availablePairs.add(new BuilderItemMetaPair(new ItemStack(t.getFluid().getFluid().getBucket())));
        }
      }
    }
  }

  public void skipKey() {
    findNextKey();
  }

  private void findNextKey() {
    slotPos = -1;
    slotFound = 0;
    slots = null;
    while (keyIterator.hasNext()) {
      currentKey = keyIterator.next();
      if (isCreative || availablePairs.contains(currentKey)) {
        slots = slotMap.get(currentKey);
        slotPos = currentKey.position - 1;
        return;
      }
    }
    this.currentKey = null;
    this.keyIterator = slotMap.keySet().iterator();
  }

  @Nullable
  public BuildingSlotBlock next() {
    if (slots == null) {
      findNextKey();
    }
    while (slots != null) {
      slotPos++;
      while (slotFound < maxPerItem(isCreative) && slotPos < slots.size()) {
        BuildingSlotBlock b = slots.get(slotPos);
        if (b != null) {
          slotFound++;
          currentKey.position = slotPos + 1;
          return b;
        }
        slotPos++;
      }
      if (slotFound >= maxPerItem(isCreative)) {
        currentKey.position = slotPos;
      } else {
        currentKey.position = 0;
      }
      findNextKey();
    }
    return null;
  }

  public void remove() {
    BuildingSlotBlock slot = slots.get(slotPos);
    slots.set(slotPos, null);

    builderBlueprint.onRemoveBuildingSlotBlock(slot);
  }

  public void reset() {
    this.keyIterator = slotMap.keySet().iterator();
    this.currentKey = null;
    this.slots = null;
    findNextKey();
  }
}
