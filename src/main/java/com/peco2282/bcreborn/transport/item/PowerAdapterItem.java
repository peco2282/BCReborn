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
package com.peco2282.bcreborn.transport.item;

import com.peco2282.bcreborn.api.transport.IPipe;
import com.peco2282.bcreborn.api.transport.pluggable.IPipePluggableItem;
import com.peco2282.bcreborn.api.transport.pluggable.PipePluggable;
import com.peco2282.bcreborn.transport.pipe.pluggable.PowerAdapterPluggable;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Port of the original {@code ItemPowerAdapter}. Installing and removing is handled by {@code PipeBlock}. */
public class PowerAdapterItem extends Item implements IPipePluggableItem {
  public PowerAdapterItem() {
    super(new Item.Properties());
  }

  @Override
  public PipePluggable<?> createPipePluggable(IPipe pipe, Direction side, ItemStack stack) {
    return new PowerAdapterPluggable();
  }

  /** Original {@code doesSneakBypassUse()}: sneaking with the item still reaches the pipe, which then gives it back. */
  @Override
  public boolean doesSneakBypassUse(ItemStack stack, net.minecraft.world.level.LevelReader level, net.minecraft.core.BlockPos pos,
                                    net.minecraft.world.entity.player.Player player) {
    return true;
  }
}
