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
package com.peco2282.bcreborn.core.list;


import com.peco2282.bcreborn.BCRebornCore;
import com.peco2282.bcreborn.common.gui.AdvancedSlot;
import com.peco2282.bcreborn.common.gui.ClientAccess;
import com.peco2282.bcreborn.common.screen.AdvancedInterfaceScreen;
import com.peco2282.bcreborn.core.CoreItems;
import com.peco2282.bcreborn.core.item.ListItem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class ListOldScreen extends AdvancedInterfaceScreen<ListOldMenu> {

  private static final ResourceLocation TEXTURE_BASE = BCRebornCore.location("textures/gui/list.png");

  public ListOldScreen(ListOldMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title);

    imageWidth = 176;
    imageHeight = 241;

    for (int sy = 0; sy < 6; sy++) {
      slots.add(new MainSlot(this, 44, 31 + sy * 18, sy));

      for (int sx = 1; sx < 7; sx++) {
        slots.add(new SecondarySlot(this, 44 + sx * 18, 31 + sy * 18, sy, sx));
      }

      slots.add(new Button(this, 8, 31 + sy * 18, sy, 0, "gui.list.metadata"));
      slots.add(new Button(this, 26, 31 + sy * 18, sy, 1, "gui.list.oredict"));
    }
  }

  @Override
  protected ResourceLocation getMenuTexture() {
    return TEXTURE_BASE;
  }

  @Override
  public void init() {
    super.init();

    EditBox textField = new EditBox(this.font, leftPos + 10, topPos + 10, 156, 12, Component.empty());
    textField.setMaxLength(32);
    textField.setValue(CoreItems.LIST.get().getLabel(ClientAccess.player().getMainHandItem()));
    textField.setResponder(getMenu()::setLabel);
    addRenderableWidget(textField);
  }

  @Override
  protected void initilaizeLedger(Inventory p_97742_) {

  }

  @Override
  protected void renderBg(GuiGraphics graphics, float f, int x, int y) {
    super.renderBg(graphics, f, x, y);
    drawTexturedModalRect(graphics, leftPos, topPos, 0, 0, imageWidth, imageHeight);

    ListOldMenu container = getMenu();

    for (int i = 0; i < 6; ++i) {
      if (container.lines[i].subitemsWildcard) {
        drawTexturedModalRect(graphics, getGuiLeft() + 7, getGuiTop() + 30 + 18 * i, 194, 18, 18, 18);
      } else {
        drawTexturedModalRect(graphics, getGuiLeft() + 7, getGuiTop() + 30 + 18 * i, 194, 0, 18, 18);
      }

      if (container.lines[i].isOre) {
        if (container.lines[i].oreWildcard) {
          drawTexturedModalRect(graphics, getGuiLeft() + 25, getGuiTop() + 30 + 18 * i, 176, 18, 18, 18);
        } else {
          drawTexturedModalRect(graphics, getGuiLeft() + 25, getGuiTop() + 30 + 18 * i, 176, 0, 18, 18);
        }
      }

      if (container.lines[i].subitemsWildcard || container.lines[i].oreWildcard) {
        for (int j = 0; j < 6; ++j) {
          drawTexturedModalRect(graphics, getGuiLeft() + 62 + 18 * j, getGuiTop() + 31 + 18 * i, 195, 37, 16, 16);
        }
      }
    }

    drawBackgroundSlots(graphics, x, y);

    for (int i = 0; i < 6; ++i) {
      if (!container.lines[i].getStack(7).isEmpty()) {
        drawTexturedModalRect(graphics, getGuiLeft() + 152, getGuiTop() + 31 + 18 * i, 177, 37, 16, 16);
      }
    }
  }

  /** The original has no labels: the name field takes the place of the title. */
  @Override
  protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
  }

  @Override
  public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
    super.render(graphics, mouseX, mouseY, partialTicks);
    drawTooltipForSlotAt(graphics, mouseX, mouseY);
  }

  private boolean isCarryingList() {
    return getMenu().getCarried().getItem() instanceof ListItem;
  }

  private boolean hasListEquipped() {
    return ClientAccess.player().getMainHandItem().getItem() instanceof ListItem;
  }

  @Override
  public boolean mouseClicked(double x, double y, int b) {
    boolean handled = super.mouseClicked(x, y, b);

    if (isCarryingList() || !hasListEquipped()) {
      return handled;
    }

    // The item on the cursor is copied into the list; an empty cursor empties the slot.
    AdvancedSlot slot = getSlotAtLocation((int) x, (int) y);
    if (slot instanceof MainSlot main) {
      getMenu().setStack(main.lineIndex, 0, getMenu().getCarried());
    } else if (slot instanceof SecondarySlot secondary) {
      getMenu().setStack(secondary.lineIndex, secondary.slotIndex, getMenu().getCarried());
    } else if (slot instanceof Button button) {
      getMenu().switchButton(button.line, button.kind);
    } else {
      return handled;
    }
    return true;
  }

  private static class MainSlot extends AdvancedSlot {
    public int lineIndex;

    public MainSlot(ListOldScreen gui, int x, int y, int iLineIndex) {
      super(gui, x, y);

      lineIndex = iLineIndex;
    }

    @Override
    public ItemStack getItemStack() {
      ListOldMenu container = (ListOldMenu) gui.getMenu();

      return container.lines[lineIndex].getStack(0);
    }
  }

  private static class SecondarySlot extends AdvancedSlot {
    public int lineIndex;
    public int slotIndex;

    public SecondarySlot(ListOldScreen gui, int x, int y, int iLineIndex, int iSlotIndex) {
      super(gui, x, y);

      lineIndex = iLineIndex;
      slotIndex = iSlotIndex;
    }

    @Override
    public ItemStack getItemStack() {
      ListOldMenu container = (ListOldMenu) gui.getMenu();

      if (slotIndex == 6 && !container.lines[lineIndex].getStack(7).isEmpty()) {
        return ItemStack.EMPTY;
      }

      return container.lines[lineIndex].getStack(slotIndex);
    }
  }

  private static class Button extends AdvancedSlot {

    private final String desc;
    public int line;
    public int kind;

    public Button(ListOldScreen gui, int x, int y, int iLine, int iKind, String iDesc) {
      super(gui, x, y);

      line = iLine;
      kind = iKind;
      desc = iDesc;
    }

    @Override
    public String getDescription() {
      return I18n.get(desc);
    }
  }
}