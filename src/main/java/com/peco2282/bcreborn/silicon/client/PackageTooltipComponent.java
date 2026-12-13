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
package com.peco2282.bcreborn.silicon.client;

import com.peco2282.bcreborn.BCRebornSilicon;
import com.peco2282.bcreborn.silicon.item.PackageItem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Draws a package's 3 x 3 contents in its tooltip (original PackageFontRenderer). */
public record PackageTooltipComponent(PackageItem.Contents contents) implements ClientTooltipComponent {
  private static final int SLOT = 18;

  @Override
  public int getHeight() {
    return SLOT * 3 + 2;
  }

  @Override
  public int getWidth(Font font) {
    return SLOT * 3;
  }

  @Override
  public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
    for (int i = 0; i < 9; i++) {
      ItemStack stack = contents.items().get(i);
      if (stack.isEmpty()) continue;
      int sx = x + (i % 3) * SLOT + 1;
      int sy = y + (i / 3) * SLOT + 1;
      graphics.renderItem(stack, sx, sy);
      graphics.renderItemDecorations(font, stack, sx, sy);
    }
  }

  @Mod.EventBusSubscriber(modid = BCRebornSilicon.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
  public static final class Registration {
    private Registration() {
    }

    @SubscribeEvent
    public static void register(RegisterClientTooltipComponentFactoriesEvent event) {
      event.register(PackageItem.Contents.class, PackageTooltipComponent::new);
    }
  }
}
