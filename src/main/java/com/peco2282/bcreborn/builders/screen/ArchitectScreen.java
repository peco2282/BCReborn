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

import com.peco2282.bcreborn.BCRebornBuilders;
import com.peco2282.bcreborn.builders.block.entity.ArchitectBlockEntity;
import com.peco2282.bcreborn.builders.menu.ArchitectMenu;
import com.peco2282.bcreborn.common.blueprint.BlueprintReadConfiguration;
import com.peco2282.bcreborn.common.packet.BCNetworkManager;
import com.peco2282.bcreborn.common.screen.BuildCraftScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class ArchitectScreen extends BuildCraftScreen<ArchitectMenu> {
  private static final ResourceLocation TEXTURE = BCRebornBuilders.location("textures/gui/architect_gui.png");
  private final ArchitectBlockEntity architect;

  private Button optionRotate;
  private Button optionExcavate;
  private Button optionAllowCreative;

  public ArchitectScreen(ArchitectMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title);
    this.architect = menu.getArchitect();
    this.imageWidth = 256;
    this.imageHeight = 166;
  }

  @Override
  protected void init() {
    super.init();

    optionRotate = addRenderableWidget(Button.builder(Component.empty(), b -> {
      architect.readConfiguration.rotate = !architect.readConfiguration.rotate;
      updateConfiguration();
    }).bounds(leftPos + 5, topPos + 30, 79, 20).build());

    optionExcavate = addRenderableWidget(Button.builder(Component.empty(), b -> {
      architect.readConfiguration.excavate = !architect.readConfiguration.excavate;
      updateConfiguration();
    }).bounds(leftPos + 5, topPos + 55, 79, 20).build());

    optionAllowCreative = addRenderableWidget(Button.builder(Component.empty(), b -> {
      architect.readConfiguration.allowCreative = !architect.readConfiguration.allowCreative;
      updateConfiguration();
    }).bounds(leftPos + 5, topPos + 80, 79, 20)
      .tooltip(Tooltip.create(Component.translatable("tile.architect.tooltip.allowCreative.1").append("\n")
        .append(Component.translatable("tile.architect.tooltip.allowCreative.2")))).build());
    optionAllowCreative.setTooltipDelay(500);

    EditBox nameField = addRenderableWidget(new EditBox(this.font, leftPos + 90, topPos + 62, 156, 12, Component.empty()));
    nameField.setMaxLength(32);
    nameField.setValue(architect.getName().getString());
    nameField.setResponder(this::onNameChanged);
    setInitialFocus(nameField);

    updateButtonLabels();
  }

  private void onNameChanged(String newName) {
    BCNetworkManager.sendSetArchitectName(architect.getBlockPos(), newName);
  }

  private void updateConfiguration() {
    BCNetworkManager.sendSetReadArchitectConfiguration(architect.getBlockPos(), architect.readConfiguration);
    updateButtonLabels();
  }

  private void updateButtonLabels() {
    BlueprintReadConfiguration conf = architect.readConfiguration;
    optionRotate.setMessage(Component.translatable(conf.rotate ? "tile.architect.rotate" : "tile.architect.norotate"));
    optionExcavate.setMessage(Component.translatable(conf.excavate ? "tile.architect.excavate" : "tile.architect.noexcavate"));
    optionAllowCreative.setMessage(Component.translatable(conf.allowCreative ? "tile.architect.allowCreative" : "tile.architect.noallowCreative"));
  }

  @Override
  protected void initilaizeLedger(Inventory inventory) {
  }

  @Override
  protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
    graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    int progress = menu.getComputingProgress();
    graphics.blit(TEXTURE, leftPos + 159, topPos + 34, 0, 166, progress + 1, 16);
  }

  @Override
  protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    graphics.drawString(this.font, this.title, imageWidth / 2 - this.font.width(this.title) / 2, 6, 0x404040, false);
    // Original GuiArchitect draws only the title; an inventory label ran into the name field.
  }
}
