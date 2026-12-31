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
package com.peco2282.bcreborn.builders.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.peco2282.bcreborn.BCRebornBuilders;
import com.peco2282.bcreborn.builders.block.entity.BuilderBlockEntity;
import com.peco2282.bcreborn.builders.menu.BuilderMenu;
import com.peco2282.bcreborn.common.GeneralConfig;
import com.peco2282.bcreborn.common.blueprint.RequirementItemStack;
import com.peco2282.bcreborn.common.gui.AdvancedSlot;
import com.peco2282.bcreborn.common.packet.BCNetworkManager;
import com.peco2282.bcreborn.common.screen.AdvancedInterfaceScreen;
import com.peco2282.bcreborn.energy.fluids.Tank;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

public class BuilderScreen extends AdvancedInterfaceScreen<BuilderMenu> {
  private static final ResourceLocation REGULAR_TEXTURE = BCRebornBuilders.location("textures/gui/builder.png");
  private static final ResourceLocation BLUEPRINT_TEXTURE = BCRebornBuilders.location("textures/gui/builder_blueprint.png");
  private final BuilderBlockEntity builder;
  private final Button[] eraseButtons = new Button[4];

  public BuilderScreen(BuilderMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title);
    this.builder = menu.getBuilder();
    this.imageWidth = 256;
    this.imageHeight = 225;
    resetNullSlots(6 * 4);

    for (int i = 0; i < 6; ++i) {
      for (int j = 0; j < 4; ++j) {
        slots.set(i * 4 + j, new SlotBuilderRequirement(this, 179 + j * 18, 18 + i * 18));
      }
    }
  }

  @Override
  protected void initilaizeLedger(Inventory inventory) {
  }

  @Override
  protected void init() {
    super.init();
    for (int i = 0; i < eraseButtons.length; i++) {
      eraseButtons[i] = addRenderableWidget(new BuilderEraseButton(i, leftPos + 178 + 18 * i, topPos + 197));
    }
  }

  /** The scrollbar of the needed items is on the blueprint half of the GUI. */
  @Override
  protected ResourceLocation getMenuTexture() {
    return BLUEPRINT_TEXTURE;
  }

  @Override
  protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
    boolean isBlueprint = !builder.getInventory().getItem(0).isEmpty();
    // A blueprint can be put in or taken out while the screen is open.
    for (Button button : eraseButtons) {
      button.visible = isBlueprint;
    }

    graphics.blit(REGULAR_TEXTURE, leftPos, topPos, 0, 0, 176, imageHeight);
    if (isBlueprint) {
      graphics.blit(BLUEPRINT_TEXTURE, leftPos + 169, topPos, 169, 0, 256 - 169, imageHeight);
    }

    List<RequirementItemStack> needs = builder.getNeededItems();

    if (!needs.isEmpty()) {
      if (needs.size() > slots.size()) {
        menu.getScrollbarWidget().hidden = false;
        menu.getScrollbarWidget().setLength((needs.size() - slots.size() + 3) / 4);
      } else {
        menu.getScrollbarWidget().hidden = true;
      }

      int offset = menu.getScrollbarWidget().getPosition() * 4;
      for (int s = 0; s < slots.size(); s++) {
        int ts = offset + s;
        if (ts >= needs.size()) {
          ((SlotBuilderRequirement) slots.get(s)).stack = null;
        } else {
          ((SlotBuilderRequirement) slots.get(s)).stack = needs.get(ts);
        }
      }
    } else {
      menu.getScrollbarWidget().hidden = true;
      for (AdvancedSlot slot : slots) {
        if (slot instanceof SlotBuilderRequirement sbr) {
          sbr.stack = null;
        }
      }
    }

    drawWidgets(graphics, mouseX - leftPos, mouseY - topPos);

    if (isBlueprint) {
      drawBackgroundSlots(graphics, mouseX, mouseY);
    }

    if (isBlueprint) {
      for (int i = 0; i < builder.getFluidTanks().size(); i++) {
        Tank tank = builder.getFluidTanks().get(i);
        if (!tank.getFluid().isEmpty() && tank.getFluid().getAmount() > 0) {
          drawFluid(graphics, tank.getFluid(), leftPos + 179 + 18 * i, topPos + 145, 16, 47, tank.getCapacity());
        }
      }

      RenderSystem.setShaderTexture(0, BLUEPRINT_TEXTURE);
      for (int i = 0; i < builder.getFluidTanks().size(); i++) {
        Tank tank = builder.getFluidTanks().get(i);
        if (!tank.getFluid().isEmpty() && tank.getFluid().getAmount() > 0) {
          graphics.blit(BLUEPRINT_TEXTURE, leftPos + 179 + 18 * i, topPos + 145, 0, 54, 16, 47);
        }
      }
    }
  }

  private void drawFluid(GuiGraphics graphics, FluidStack fluid, int x, int y, int width, int height, int maxCapacity) {
    com.peco2282.bcreborn.common.gui.FluidGuiRenderer.drawFluid(graphics, fluid, x, y, width, height, maxCapacity);
  }

  @Override
  protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    graphics.drawString(this.font, this.title, 178 / 2 - this.font.width(this.title) / 2, 16, 0x404040, false);
    if (!builder.getInventory().getItem(0).isEmpty()) {
      graphics.drawString(this.font, Component.translatable("screen.building.resources"), 8, 60, 0x404040, false);
      graphics.drawString(this.font, Component.translatable("container.inventory"), 8, imageHeight - 97, 0x404040, false);
      graphics.drawString(this.font, Component.translatable("screen.needed"), 178, 7, 0x404040, false);
      graphics.drawString(this.font, Component.translatable("screen.building.fluids"), 178, 133, 0x404040, false);
    }
  }

  /** The labels are drawn relative to the GUI corner, so the tooltips are drawn here, at the mouse. */
  @Override
  public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
    super.render(graphics, mouseX, mouseY, partialTicks);
    drawTooltips(graphics, mouseX, mouseY);
  }

  private void drawTooltips(GuiGraphics graphics, int par1, int par2) {
    int top = topPos + 145;
    for (int i = 0; i < builder.getFluidTanks().size(); i++) {
      int left = leftPos + 179 + 18 * i;
      if (par1 >= left && par2 >= top && par1 < (left + 16) && par2 < (top + 47)) {
        List<Component> fluidTip = new ArrayList<>();
        Tank tank = builder.getFluidTanks().get(i);
        if (!tank.getFluid().isEmpty()) {
          fluidTip.add(tank.getFluid().getDisplayName());
          if (!GeneralConfig.isHideFluidValues()) {
            fluidTip.add(Component.literal(tank.getFluid().getAmount() + " mB").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
          }
        } else {
          fluidTip.add(Component.translatable("screen.fluidtank.empty"));
        }
        graphics.renderComponentTooltip(font, fluidTip, par1, par2);
        return;
      }
    }

    drawTooltipForSlotAt(graphics, par1, par2);
  }

  static class SlotBuilderRequirement extends AdvancedSlot {
    public RequirementItemStack stack;

    public SlotBuilderRequirement(BuilderScreen gui, int x, int y) {
      super(gui, x, y);
    }

    @Override
    public ItemStack getItemStack() {
      return stack != null ? stack.stack : ItemStack.EMPTY;
    }

    @Override
    public void drawStack(GuiGraphics guiGraphics, ItemStack item) {
      super.drawStack(guiGraphics, item);

      if (stack != null) {
        // Render real stack size
        String s = String.valueOf(stack.size > 999 ? Math.min(99, stack.size / 1000) + "K" : stack.size);
        int cornerX = (gui.width - gui.getXSize()) / 2;
        int cornerY = (gui.height - gui.getYSize()) / 2;

        RenderSystem.disableDepthTest();
        guiGraphics.drawString(gui.getMinecraft().font, s,
          cornerX + x + 17 - gui.getMinecraft().font.width(s), cornerY + y + 9, 16777215, true);
        RenderSystem.enableDepthTest();
      }
    }
  }

  private class BuilderEraseButton extends Button {
    private boolean pressed;

    public BuilderEraseButton(int id, int x, int y) {
      super(x, y, 18, 18, Component.empty(), b -> BCNetworkManager.sendEraseBuilderTank(builder.getBlockPos(), id), DEFAULT_NARRATION);
    }

    @Override
    public void onPress() {
      pressed = true;
      super.onPress();
    }

    /** The texture has the three states below each other: normal, pressed, under the mouse. */
    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
      pressed &= Minecraft.getInstance().mouseHandler.isLeftPressed();
      graphics.blit(BLUEPRINT_TEXTURE, getX(), getY(), 0, (pressed ? 1 : isHovered() ? 2 : 0) * 18, 18, 18);
    }
  }
}
