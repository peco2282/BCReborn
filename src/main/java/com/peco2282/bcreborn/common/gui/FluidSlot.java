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
package com.peco2282.bcreborn.common.gui;

import com.peco2282.bcreborn.common.screen.AdvancedInterfaceScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

/**
 * For the refinery, a kind of phantom slot for fluid.
 */
public class FluidSlot extends AdvancedSlot {
  @org.jetbrains.annotations.Nullable
  public Fluid fluid;

  public FluidSlot(AdvancedInterfaceScreen<?> gui, int x, int y) {
    super(gui, x, y);
  }

  /** The fluid's texture in its own colour. */
  @Override
  public void drawSprite(GuiGraphics guiGraphics, int cornerX, int cornerY) {
    if (fluid == null || fluid == Fluids.EMPTY) return;
    FluidGuiRenderer.drawFluid(guiGraphics, new FluidStack(fluid, 1), cornerX + x, cornerY + y, 16, 16, 1);
  }

  @org.jetbrains.annotations.Nullable
  @Override
  public String getDescription() {
    return fluid == null || fluid == Fluids.EMPTY ? null : new FluidStack(fluid, 1).getDisplayName().getString();
  }

  @org.jetbrains.annotations.Nullable
  @Override
  public TextureAtlasSprite getIcon() {
    if (fluid == null) {
      return null;
    }
    IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid);
    ResourceLocation stillTexture = extensions.getStillTexture();
    return Minecraft.getInstance()
      .getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS)
      .apply(stillTexture);
  }

  @Override
  public ResourceLocation getTexture() {
    return net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS;
  }
}
