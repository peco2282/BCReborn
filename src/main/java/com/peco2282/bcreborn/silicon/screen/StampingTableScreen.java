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
package com.peco2282.bcreborn.silicon.screen;

import com.peco2282.bcreborn.silicon.block.entity.StampingTableBlockEntity;
import com.peco2282.bcreborn.silicon.menu.StampingTableMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class StampingTableScreen extends LaserTableScreen<StampingTableMenu> {

  public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("bcrebornsilicon", "textures/gui/stamper.png");

  public StampingTableScreen(StampingTableMenu container, Inventory playerInventory, Component title) {
    super(container, playerInventory, title, (StampingTableBlockEntity) container.getSlot(0).container);
    this.imageWidth = 176;
    this.imageHeight = 151;
    this.titleLabelY = 5;
    // The original draws no inventory label here.
    this.inventoryLabelY = Integer.MIN_VALUE;
  }

  @Override
  protected ResourceLocation getMenuTexture() {
    return TEXTURE;
  }

  @Override
  protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
    int x = (width - imageWidth) / 2;
    int y = (height - imageHeight) / 2;
    guiGraphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
    if (table.getEnergy() > 0) {
      int progress = table.getProgressScaled(98);
      // Original GuiStampingTable: the progress bar flashes between two textures.
      guiGraphics.blit(TEXTURE, x + 36, y + 14, 0, flash ? 197 : 221, progress, 24);
    }
  }

  /** Original FLASH_DELAY: the bar switches every four screen ticks. */
  private static final int FLASH_DELAY = 3;
  private boolean flash;
  private int flashDelay;

  @Override
  protected void containerTick() {
    super.containerTick();
    if (flashDelay <= 0) {
      flashDelay = FLASH_DELAY;
      flash = !flash;
    } else {
      flashDelay--;
    }
  }
}
