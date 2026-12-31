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

import com.mojang.blaze3d.systems.RenderSystem;
import com.peco2282.bcreborn.BCRebornCore;
import com.peco2282.bcreborn.api.StackHelper;
import com.peco2282.bcreborn.api.lists.ListMatchHandler;
import com.peco2282.bcreborn.common.gui.AdvancedSlot;
import com.peco2282.bcreborn.common.gui.buttons.IButtonClickEventListener;
import com.peco2282.bcreborn.common.gui.buttons.IButtonClickEventTrigger;
import com.peco2282.bcreborn.common.gui.buttons.ImageButton;
import com.peco2282.bcreborn.common.screen.AdvancedInterfaceScreen;
import com.peco2282.bcreborn.core.CoreItems;
import com.peco2282.bcreborn.core.item.ListItem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.*;


public class ListNewScreen extends AdvancedInterfaceScreen<ListNewMenu> implements IButtonClickEventListener {
  private static final ResourceLocation TEXTURE_BASE = BCRebornCore.location("textures/gui/list_new.png");
  private static final int BUTTON_COUNT = 3;

  private final Map<Integer, Map<ListMatchHandler.Type, List<ItemStack>>> exampleCache = new HashMap<>();

  public ListNewScreen(ListNewMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title);

    imageWidth = 176;
    imageHeight = 191;
    // The player inventory starts at y = 103; the text field takes the title's place.
    inventoryLabelY = 92;
  }

  @Override
  protected ResourceLocation getMenuTexture() {
    return TEXTURE_BASE;
  }

  private void clearExamplesCache(int lineId) {
    Map<ListMatchHandler.Type, List<ItemStack>> exampleList = exampleCache.get(lineId);
    if (exampleList != null) {
      exampleList.clear();
    }
  }

  private List<ItemStack> getExamplesList(int lineId, ListMatchHandler.Type type) {
    Map<ListMatchHandler.Type, List<ItemStack>> exampleList = exampleCache.get(lineId);
    if (exampleList == null) {
      exampleList = new EnumMap<>(ListMatchHandler.Type.class);
      exampleCache.put(lineId, exampleList);
    }

    ListNewMenu container = getMenu();

    if (!exampleList.containsKey(type)) {
      List<ItemStack> examples = container.lines[lineId].getExamples();
      ItemStack input = container.lines[lineId].stacks.get(0);
      if (!input.isEmpty()) {
        List<ItemStack> repetitions = new ArrayList<>();
        for (ItemStack is : examples) {
          if (StackHelper.isMatchingItem(input, is, true, false)) {
            repetitions.add(is);
          }
        }
        examples.removeAll(repetitions);
      }
      exampleList.put(type, examples);
    }
    return exampleList.get(type);
  }

  @Override
  public void init() {
    super.init();

    exampleCache.clear();
    slots.clear();
    clearWidgets();

    for (int sy = 0; sy < ListHandlerNew.HEIGHT; sy++) {
      for (int sx = 0; sx < ListHandlerNew.WIDTH; sx++) {
        slots.add(new ListSlot(this, 8 + sx * 18, 32 + sy * 33, sy, sx));
      }
      int bOff = sy * BUTTON_COUNT;
      int bOffX = 8 + ListHandlerNew.WIDTH * 18 - BUTTON_COUNT * 11;
      int bOffY = 32 + sy * 33 + 18;

      addRenderableWidget(new ImageButton(bOff, leftPos + bOffX, topPos + bOffY, 11, TEXTURE_BASE, 176, 16, 176, 28));
      addRenderableWidget(new ImageButton(bOff + 1, leftPos + bOffX + 11, topPos + bOffY, 11, TEXTURE_BASE, 176, 16, 185, 28));
      addRenderableWidget(new ImageButton(bOff + 2, leftPos + bOffX + 22, topPos + bOffY, 11, TEXTURE_BASE, 176, 16, 194, 28));
    }

    for (Renderable o : renderables) {
      if (o instanceof ImageButton b) {
        int lineId = b.id / BUTTON_COUNT;
        int buttonId = b.id % BUTTON_COUNT;
        if (getMenu().lines[lineId].getOption(buttonId)) {
          b.activate();
        }

        b.registerListener(this);
      }
    }

    EditBox textField = new EditBox(this.font, leftPos + 10, topPos + 10, 156, 12, Component.empty());
    textField.setMaxLength(32);
    textField.setValue(CoreItems.LIST.get().getLabel(com.peco2282.bcreborn.common.gui.ClientAccess.player().getMainHandItem()));
    textField.setResponder(getMenu()::setLabel);
    addRenderableWidget(textField);
  }

  @Override
  protected void initilaizeLedger(Inventory p_97742_) {

  }

  @Override
  protected void renderBg(GuiGraphics graphics, float f, int x, int y) {
    super.renderBg(graphics, f, x, y);
    graphics.blit(TEXTURE_BASE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

    for (int i = 0; i < 2; i++) {
      if (getMenu().lines[i].isOneStackMode()) {
        // Original: the frame of the one-stack mode sits under the background, at v = ySize.
        graphics.blit(TEXTURE_BASE, leftPos + 6, topPos + 30 + i * 33, 0, imageHeight, 20, 20);
      }
    }

    drawBackgroundSlots(graphics, x, y);
  }

  @Override
  protected void renderLabels(GuiGraphics graphics, int par1, int par2) {
    graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
  }

  /** The labels are drawn relative to the GUI corner, so the tooltip of a list slot is drawn here, at the mouse. */
  @Override
  public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
    super.render(graphics, mouseX, mouseY, partialTicks);
    drawTooltipForSlotAt(graphics, mouseX, mouseY);
  }

  private boolean isCarryingNonEmptyList() {
    ItemStack stack = com.peco2282.bcreborn.common.gui.ClientAccess.player().containerMenu.getCarried();
    return !stack.isEmpty() && stack.getItem() instanceof ListItem && stack.getTag() != null;
  }

  private boolean hasListEquipped() {
    return !com.peco2282.bcreborn.common.gui.ClientAccess.player().getMainHandItem().isEmpty() && com.peco2282.bcreborn.common.gui.ClientAccess.player().getMainHandItem().getItem() instanceof ListItem;
  }

  @Override
  public boolean mouseClicked(double x, double y, int b) {
    releaseTextFocus(x, y);

    if (isCarryingNonEmptyList() || !hasListEquipped()) {
      return super.mouseClicked(x, y, b);
    }

    AdvancedSlot slot = getSlotAtLocation((int) x, (int) y);

    if (slot instanceof ListSlot) {
      getMenu().setStack(((ListSlot) slot).lineIndex, ((ListSlot) slot).slotIndex, com.peco2282.bcreborn.common.gui.ClientAccess.player().containerMenu.getCarried());
      clearExamplesCache(((ListSlot) slot).lineIndex);
      return true;
    }

    return super.mouseClicked(x, y, b);
  }

  @Override
  public void handleButtonClick(IButtonClickEventTrigger sender, int id) {
    int buttonId = id % BUTTON_COUNT;
    int lineId = id / BUTTON_COUNT;

    getMenu().switchButton(lineId, buttonId);
    clearExamplesCache(lineId);
  }

  private static class ListSlot extends AdvancedSlot {
    public int lineIndex;
    public int slotIndex;

    public ListSlot(ListNewScreen gui, int x, int y, int iLineIndex, int iSlotIndex) {
      super(gui, x, y);

      lineIndex = iLineIndex;
      slotIndex = iSlotIndex;
    }

    @Override
    public ItemStack getItemStack() {
      ListNewMenu container = (ListNewMenu) gui.getMenu();
      if (slotIndex == 0 || !container.lines[lineIndex].isOneStackMode()) {
        return container.lines[lineIndex].getStack(slotIndex);
      } else {
        List<ItemStack> data = ((ListNewScreen) gui).getExamplesList(lineIndex, container.lines[lineIndex].getSortingType());
        if (data.size() >= slotIndex) {
          return data.get(slotIndex - 1);
        } else {
          return ItemStack.EMPTY;
        }
      }
    }

    @Override
    public void drawSprite(GuiGraphics graphics, int cornerX, int cornerY) {
      if (!shouldDrawHighlight()) {
        RenderSystem.setShaderTexture(0, TEXTURE_BASE);
        graphics.blit(TEXTURE_BASE, cornerX + x, cornerY + y, 176, 0, 16, 16);
      }

      super.drawSprite(graphics, cornerX, cornerY);
    }

    @Override
    public boolean shouldDrawHighlight() {
      ListNewMenu container = (ListNewMenu) gui.getMenu();
      return slotIndex == 0 || !container.lines[lineIndex].isOneStackMode();
    }
  }
}