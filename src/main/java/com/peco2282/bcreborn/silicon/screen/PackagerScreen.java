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

import com.peco2282.bcreborn.BCRebornSilicon;
import com.peco2282.bcreborn.common.screen.BuildCraftScreen;
import com.peco2282.bcreborn.silicon.block.entity.PackagerBlockEntity;
import com.peco2282.bcreborn.silicon.menu.PackagerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class PackagerScreen extends BuildCraftScreen<PackagerMenu> {

  public static final ResourceLocation TEXTURE = BCRebornSilicon.location("textures/gui/packager.png");

  public PackagerScreen(PackagerMenu container, Inventory inventory, Component title) {
    super(container, inventory, title);
    PackagerBlockEntity bench = (PackagerBlockEntity) container.getSlot(0).container; // 暫定的に。実際にはContainerが保持
    this.imageWidth = 176;
    this.imageHeight = 197;
    // The original draws no title here.
    this.titleLabelY = Integer.MIN_VALUE;
    this.inventoryLabelY = this.imageHeight - 94;
  }

  @Override
  protected void initilaizeLedger(Inventory inventory) {
    // ロジックなし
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

    // Original GuiPackager: a used pattern slot is highlighted.
    for (int row = 0; row < 3; row++) {
      for (int col = 0; col < 3; col++) {
        if (menu.getTile().isPatternSlotSet(row * 3 + col)) {
          guiGraphics.blit(TEXTURE, x + 29 + col * 18, y + 16 + row * 18, imageWidth, 0, 18, 18);
        }
      }
    }
  }
}
