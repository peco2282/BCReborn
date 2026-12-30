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

import com.peco2282.bcreborn.BCRebornCore;
import com.peco2282.bcreborn.common.GeneralConfig;
import com.peco2282.bcreborn.common.menu.BuildCraftMenu;
import com.peco2282.bcreborn.common.screen.BuildCraftScreen;
import com.peco2282.bcreborn.common.screen.Ledger;
import com.peco2282.bcreborn.silicon.block.entity.LaserTableBaseBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public abstract class LaserTableScreen<M extends BuildCraftMenu<M>> extends BuildCraftScreen<M> {

  private static final ResourceLocation ENERGY_ICON = BCRebornCore.location("textures/item/icons/energy.png");

  protected final LaserTableBaseBlockEntity table;

  public LaserTableScreen(M container, Inventory playerInventory, Component title, LaserTableBaseBlockEntity table) {
    super(container, playerInventory, title);
    this.table = table;
  }

  @Override
  protected void initilaizeLedger(Inventory playerInventory) {
    if (!GeneralConfig.isHidePowerValues()) {
      ledgerManager.add(new LaserTableLedger());
    }
  }

  /**
   * Original {@code GuiLaserTable.LaserTableLedger}. It is made by the super constructor, before {@link #table} is set,
   * so it only looks at the table when it is drawn.
   */
  private class LaserTableLedger extends Ledger {
    private static final int HEADER = 0xe1c92f;
    private static final int SUBHEADER = 0xaaafb8;
    private static final int TEXT = 0x000000;

    LaserTableLedger() {
      maxHeight = 94;
      overlayColor = 0xd46c1f;
    }

    @Override
    public void draw(GuiGraphics graphics, Font font, int x, int y) {
      drawBackground(graphics, x, y);
      drawIcon(graphics, ENERGY_ICON, x + 3, y + 4);
      if (!isFullyOpened()) {
        return;
      }
      graphics.drawString(font, Component.translatable("gui.energy"), x + 22, y + 8, HEADER, true);
      graphics.drawString(font, Component.translatable("screen.assemblyCurrentRequired").append(":"), x + 22, y + 20, SUBHEADER, true);
      graphics.drawString(font, String.format("%d RF", table.clientRequiredEnergy), x + 22, y + 32, TEXT, false);
      graphics.drawString(font, Component.translatable("gui.stored").append(":"), x + 22, y + 44, SUBHEADER, true);
      graphics.drawString(font, String.format("%d RF", table.getEnergy()), x + 22, y + 56, TEXT, false);
      graphics.drawString(font, Component.translatable("screen.assemblyRate").append(":"), x + 22, y + 68, SUBHEADER, true);
      graphics.drawString(font, getTooltip(), x + 22, y + 80, TEXT, false);
    }

    @Override
    public String getTooltip() {
      return String.format("%.1f RF/t", table.getRecentEnergyAverage() / 100.0F);
    }
  }

  @Override
  protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
    guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 4210752, false);
    guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 4210752, false);
  }
}
