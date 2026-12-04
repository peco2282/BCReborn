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
package com.peco2282.bcreborn.builders.event;

import com.peco2282.bcreborn.BCRebornBuilders;
import com.peco2282.bcreborn.builders.block.entity.BuilderBlockEntity;
import com.peco2282.bcreborn.builders.menu.BuilderMenu;
import com.peco2282.bcreborn.common.blueprint.RequirementItemStack;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Original {@code BuilderTooltipHandler}: in the Builder screen, an item of the list of needed materials shows how
 * many are still needed (the slot only fits a shortened count such as "2K").
 */
@Mod.EventBusSubscriber(modid = BCRebornBuilders.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BuilderTooltipHandler {
  private BuilderTooltipHandler() {
  }

  @SubscribeEvent
  public static void onItemTooltip(ItemTooltipEvent event) {
    if (event.getEntity() == null || !(event.getEntity().containerMenu instanceof BuilderMenu menu)) return;
    BuilderBlockEntity builder = menu.getBuilder();
    if (builder == null) return;
    for (RequirementItemStack need : builder.getNeededItems()) {
      // The list slot draws the requirement's own stack, so the same instance means this tooltip is for it.
      if (need.stack == event.getItemStack()) {
        event.getToolTip().add(Component.translatable("gui.bcrebornbuilders.builder.needed", need.size)
          .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
      }
    }
  }
}
