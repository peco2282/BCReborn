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
package com.peco2282.bcreborn.common.screen;

import com.peco2282.bcreborn.BCRebornCore;
import com.peco2282.bcreborn.common.gui.slots.IPhantomSlot;
import com.peco2282.bcreborn.common.gui.widgets.Widget;
import com.peco2282.bcreborn.common.menu.BuildCraftMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

public abstract class BuildCraftScreen<M extends BuildCraftMenu<M>> extends AbstractContainerScreen<M> {
  public static final ResourceLocation LEDGER_TEXTURE = ResourceLocation.fromNamespaceAndPath(BCRebornCore.MODID, "textures/gui/ledger.png");

  protected final LedgerManager ledgerManager = new LedgerManager(this);

  public BuildCraftScreen(M p_97741_, Inventory p_97742_, Component p_97743_) {
    super(p_97741_, p_97742_, p_97743_);
    this.initilaizeLedger(p_97742_);
  }

  /** The original screens centre their title ({@code getCenteredOffset()}). */
  @Override
  protected void init() {
    super.init();
    titleLabelX = (imageWidth - font.width(title)) / 2;
  }

  protected abstract void initilaizeLedger(Inventory p_97742_);

  public void drawTexturedModalRect(GuiGraphics guiGraphics, int x, int y, int u, int v, int width, int height) {
    ResourceLocation texture = getMenuTexture();
    if (texture == null) return;
    guiGraphics.blit(texture, x, y, u, v, width, height);
  }

  @Override
  protected void renderBg(GuiGraphics p_283065_, float p_97788_, int p_97789_, int p_97790_) {
  }

  protected void drawWidgets(GuiGraphics guiGraphics, int mX, int mY) {
    for (Widget widget : menu.getWidgets()) {
      if (widget.hidden) continue;
      widget.draw(guiGraphics, this, getGuiLeft(), getGuiTop(), mX, mY);
    }
  }

  @org.jetbrains.annotations.Nullable
  protected ResourceLocation getMenuTexture() {
    return null;
  }

  /**
   * The dark background, the GUI, the ledgers on top of it (original {@code drawLedgers()} in the foreground layer)
   * and the tooltip of the hovered slot. Vanilla draws neither the background nor the tooltip by itself.
   */
  @Override
  public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
    renderBackground(guiGraphics);
    super.render(guiGraphics, mouseX, mouseY, partialTicks);
    if (!ledgerManager.isEmpty()) {
      guiGraphics.pose().pushPose();
      guiGraphics.pose().translate(0, 0, 300);
      ledgerManager.drawLedgers(guiGraphics, font, mouseX, mouseY);
      guiGraphics.pose().popPose();
    }
    renderTooltip(guiGraphics, mouseX, mouseY);
  }

  /** The widget that took the last click: it follows the mouse until the button is released. */
  @org.jetbrains.annotations.Nullable
  private Widget pressedWidget;

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    releaseTextFocus(mouseX, mouseY);
    int x = (int) mouseX - leftPos;
    int y = (int) mouseY - topPos;
    for (Widget widget : menu.getWidgets()) {
      if (!widget.hidden && widget.isMouseOver(x, y) && widget.handleMouseClick(x, y, button)) {
        pressedWidget = widget;
        return true;
      }
    }
    if (ledgerManager.handleMouseClicked(mouseX, mouseY, button)) {
      return true;
    }
    return super.mouseClicked(mouseX, mouseY, button);
  }

  @Override
  public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
    if (pressedWidget != null) {
      pressedWidget.handleMouseMove((int) mouseX - leftPos, (int) mouseY - topPos, button, 0);
      return true;
    }
    // Original mouseClickMove(): a right click that moves a little on a phantom slot stays a click.
    if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && getSlotUnderMouse() instanceof IPhantomSlot) {
      return true;
    }
    return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
  }

  @Override
  public boolean mouseReleased(double mouseX, double mouseY, int button) {
    if (pressedWidget != null) {
      pressedWidget.handleMouseRelease((int) mouseX - leftPos, (int) mouseY - topPos, button);
      pressedWidget = null;
      return true;
    }
    return super.mouseReleased(mouseX, mouseY, button);
  }

  /** A click outside the text field that is being edited ends the editing. */
  protected void releaseTextFocus(double mouseX, double mouseY) {
    if (getFocused() instanceof EditBox box && !box.isMouseOver(mouseX, mouseY)) {
      setFocused(null);
    }
  }

  /** Original: a focused text field takes every key (the inventory key would close the screen); Enter and Esc end it. */
  @Override
  public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
    if (getFocused() instanceof EditBox box && box.canConsumeInput()) {
      if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
        setFocused(null);
      } else {
        box.keyPressed(keyCode, scanCode, modifiers);
      }
      return true;
    }
    return super.keyPressed(keyCode, scanCode, modifiers);
  }

  public int getXSize() {
    return this.imageWidth;
  }

  public int getYSize() {
    return this.imageHeight;
  }
}
