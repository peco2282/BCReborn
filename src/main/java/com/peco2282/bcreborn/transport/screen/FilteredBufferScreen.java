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
package com.peco2282.bcreborn.transport.screen;

import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.common.screen.BuildCraftScreen;
import com.peco2282.bcreborn.transport.block.entity.FilteredBufferBlockEntity;
import com.peco2282.bcreborn.transport.menu.FilteredBufferMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class FilteredBufferScreen extends BuildCraftScreen<FilteredBufferMenu> {
  private static final ResourceLocation TEXTURE = BCRebornTransport.location("textures/gui/filtered_buffer_gui.png");

  public FilteredBufferScreen(FilteredBufferMenu p_97741_, Inventory p_97742_, Component p_97743_) {
    super(p_97741_, p_97742_, p_97743_);
    this.imageWidth = 175;
    this.imageHeight = 169;
    this.inventoryLabelY = this.imageHeight - 95;
  }

  @Override
  protected void initilaizeLedger(Inventory p_97742_) {
  }

  @Override
  protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
    int x = (this.width - this.imageWidth) / 2;
    int y = (this.height - this.imageHeight) / 2;
    guiGraphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);
    // Original: a storage slot without a filter takes nothing and shows the closed sign.
    for (int col = 0; col < FilteredBufferBlockEntity.SLOTS; col++) {
      if (menu.getSlot(col * 2).getItem().isEmpty()) {
        guiGraphics.blit(TEXTURE, x + 7 + col * 18, y + 60, 176, 0, 18, 18);
      }
    }
  }

  @Override
  protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
    guiGraphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 10, 0x404040, false);
    // No inventory label: the background has only 6 px between the storage row and the player inventory, so the
    // label overlapped the storage slots.
  }
}
