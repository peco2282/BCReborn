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
package com.peco2282.bcreborn.transport.pipe.behaviour.impl.fluid;

import java.util.EnumMap;
import java.util.Map;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.behaviour.FluidPipeBehaviour;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * ダイヤモンド液体パイプの挙動。
 * フィルターに一致する液体を対応する方向へ優先的に転送する。
 * 転送速度は金の液体パイプと同じ（80mB/tick）。
 */
public class DiamondFluidPipeBehaviour implements FluidPipeBehaviour {

  public static final DiamondFluidPipeBehaviour INSTANCE = new DiamondFluidPipeBehaviour();

  private DiamondFluidPipeBehaviour() {
  }

  /**
   * Original {@code PipeFluidsDiamond.eventHandler(FindDest)}: sides whose filter holds the fluid, weighted by how
   * many filter slots hold it; when no side matches, the sides without any filter.
   */
  @Override
  public Map<Direction, Integer> findDestinations(PipeBlockEntity pipe, FluidStack fluid, List<Direction> candidates) {
    Map<Direction, Integer> matching = new EnumMap<>(Direction.class);
    Map<Direction, Integer> unfiltered = new EnumMap<>(Direction.class);
    for (Direction dir : candidates) {
      var filter = pipe.getFilter(dir);
      boolean filtered = false;
      int count = 0;
      for (int i = 0; i < filter.getContainerSize(); i++) {
        ItemStack filterStack = filter.getItem(i);
        if (filterStack.isEmpty()) continue;
        var contained = FluidUtil.getFluidContained(filterStack);
        // Original: an item without a fluid does not make this side a filtered one.
        filtered |= contained.isPresent();
        if (contained.isPresent() && contained.get().getFluid() == fluid.getFluid()) count++;
      }
      if (count > 0) matching.put(dir, count);
      else if (!filtered) unfiltered.put(dir, 1);
    }
    return matching.isEmpty() ? unfiltered : matching;
  }

}
