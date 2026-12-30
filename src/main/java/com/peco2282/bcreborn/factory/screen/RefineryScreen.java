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
package com.peco2282.bcreborn.factory.screen;

import com.peco2282.bcreborn.BCRebornFactory;
import com.peco2282.bcreborn.common.gui.AdvancedSlot;
import com.peco2282.bcreborn.common.gui.ClientAccess;
import com.peco2282.bcreborn.common.gui.FluidSlot;
import com.peco2282.bcreborn.common.screen.AdvancedInterfaceScreen;
import com.peco2282.bcreborn.factory.menu.RefineryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class RefineryScreen extends AdvancedInterfaceScreen<RefineryMenu> {
  private static final ResourceLocation TEXTURE = BCRebornFactory.location("textures/gui/refinery_filter.png");

  /** The filters of the two input tanks and what the current recipe makes. */
  private final FluidSlot[] fluidSlots = {new FluidSlot(this, 38, 54), new FluidSlot(this, 126, 54), new FluidSlot(this, 82, 54)};

  public RefineryScreen(RefineryMenu menu, Inventory playerInv, Component title) {
    super(menu, playerInv, title);
    this.imageWidth = 175;
    this.imageHeight = 207;
    this.inventoryLabelY = this.imageHeight - 94;
    slots.addAll(java.util.List.of(fluidSlots));
  }

  @Override
  protected void initilaizeLedger(Inventory p_97742_) {
  }

  @Override
  protected ResourceLocation getMenuTexture() {
    return TEXTURE;
  }

  @Override
  protected void renderLabels(GuiGraphics p_281635_, int p_282681_, int p_283686_) {
    super.renderLabels(p_281635_, p_282681_, p_283686_);
    p_281635_.drawString(this.font, "->", 63, 59, 4210752, false);
    p_281635_.drawString(this.font, "<-", 106, 59, 4210752, false);
  }

  @Override
  protected void renderBg(GuiGraphics p_283065_, float p_97788_, int p_97789_, int p_97790_) {
    int x = (width - imageWidth) / 2;
    int y = (height - imageHeight) / 2;
    p_283065_.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
    for (int tank = 0; tank < 2; tank++) fluidSlots[tank].fluid = menu.getRefinery().getFilter(tank);
    fluidSlots[2].fluid = menu.getRefinery().getCraftingResult().getFluid();
    drawBackgroundSlots(p_283065_, p_97789_, p_97790_);
  }

  @Override
  public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
    super.render(graphics, mouseX, mouseY, partialTicks);
    if (menu.getCarried().isEmpty()) drawTooltipForSlotAt(graphics, mouseX, mouseY);
  }

  /**
   * Original {@code GuiRefinery.mouseClicked()}: a left click with a filled container sets the filter, shift + left
   * click clears it, any other button takes the fluid that is in the tank.
   */
  @Override
  protected void slotClicked(AdvancedSlot slot, int mouseButton) {
    int tank = slots.indexOf(slot);
    if (tank < 0 || tank >= 2) return;
    int action = mouseButton != 0 ? RefineryMenu.FILTER_FROM_TANK : hasShiftDown() ? RefineryMenu.FILTER_CLEAR : RefineryMenu.FILTER_FROM_CARRIED;
    ClientAccess.gameMode().handleInventoryButtonClick(menu.containerId, RefineryMenu.buttonId(action, tank));
  }
}
