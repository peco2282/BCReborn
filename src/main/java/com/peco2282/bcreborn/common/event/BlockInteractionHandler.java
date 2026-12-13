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
package com.peco2282.bcreborn.common.event;

import com.peco2282.bcreborn.BCRebornCore;
import com.peco2282.bcreborn.api.events.BlockInteractionEvent;
import com.peco2282.bcreborn.common.block.BuildCraftBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Original {@code BlockBuildCraft.onBlockActivated}: a right click on a BuildCraft block posts the cancelable
 * {@link BlockInteractionEvent} first, so add-ons and protection mods can veto it.
 */
@Mod.EventBusSubscriber(modid = BCRebornCore.MODID)
public final class BlockInteractionHandler {
  private BlockInteractionHandler() {
  }

  @SubscribeEvent
  public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
    BlockState state = event.getLevel().getBlockState(event.getPos());
    if (!(state.getBlock() instanceof BuildCraftBlock)) return;
    if (MinecraftForge.EVENT_BUS.post(new BlockInteractionEvent(event.getEntity(), state))) {
      event.setCanceled(true);
    }
  }
}
