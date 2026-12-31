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

import com.peco2282.bcreborn.silicon.block.entity.ProgrammingTableBlockEntity;
import com.peco2282.bcreborn.silicon.menu.ProgrammingTableMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Port of the original {@code GuiProgrammingTable}: a 6 x 4 grid with every option for the input item. Clicking an
 * option selects it, clicking the selected one deselects it.
 */
public class ProgrammingTableScreen extends LaserTableScreen<ProgrammingTableMenu> {

  public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("bcrebornsilicon", "textures/gui/programming_table.png");

  public ProgrammingTableScreen(ProgrammingTableMenu container, Inventory playerInventory, Component title) {
    super(container, playerInventory, title, (ProgrammingTableBlockEntity) container.getSlot(0).container);
    this.imageWidth = 176;
    this.imageHeight = 207;
    this.titleLabelY = 15;
    this.inventoryLabelY = this.imageHeight - 97;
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
    int selected = menu.getSelectedOption();
    if (selected >= 0) {
      Slot slot = menu.getSlot(ProgrammingTableMenu.FIRST_OPTION + selected);
      guiGraphics.blit(TEXTURE, x + slot.x, y + slot.y, 196, 1, 16, 16);
    }
    if (table.getEnergy() > 0) {
      int h = table.getProgressScaled(70);
      guiGraphics.blit(TEXTURE, x + 164, y + 36 + 70 - h, 176, 18, 4, h);
    }
  }
}
