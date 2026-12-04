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

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import org.joml.Matrix4f;

/**
 * Original {@code GuiBuildCraft.drawFluid()} / {@code drawCutIcon()}: a tank gauge filled from the bottom with the
 * fluid's still texture in 16-pixel tiles, the top tile cut at the fluid level, tinted with the fluid's colour.
 */
@OnlyIn(Dist.CLIENT)
public final class FluidGuiRenderer {
  private FluidGuiRenderer() {
  }

  public static void drawFluid(GuiGraphics graphics, FluidStack fluid, int x, int y, int width, int height, int capacity) {
    if (fluid == null || fluid.isEmpty() || capacity <= 0) return;
    IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid.getFluid());
    ResourceLocation still = extensions.getStillTexture(fluid);
    if (still == null) return;
    TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(still);
    int level = (int) Math.min(height, (long) fluid.getAmount() * height / capacity);
    if (level <= 0) level = 1;

    int color = extensions.getTintColor(fluid);
    float a = ((color >> 24) & 0xFF) / 255.0F;
    RenderSystem.setShaderColor(((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, a == 0 ? 1 : a);
    RenderSystem.enableBlend();
    RenderSystem.setShader(GameRenderer::getPositionTexShader);
    RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
    Matrix4f pose = graphics.pose().last().pose();
    BufferBuilder buffer = Tesselator.getInstance().getBuilder();
    buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
    for (int filled = 0; filled < level; filled += 16) {
      int tileHeight = Math.min(16, level - filled);
      int bottom = y + height - filled;
      int top = bottom - tileHeight;
      for (int dx = 0; dx < width; dx += 16) {
        int tileWidth = Math.min(16, width - dx);
        float u0 = sprite.getU0();
        float u1 = sprite.getU(tileWidth);
        // The cut tile shows the bottom of the texture, like the original drawCutIcon().
        float v0 = sprite.getV(16 - tileHeight);
        float v1 = sprite.getV1();
        int left = x + dx;
        buffer.vertex(pose, left, bottom, 0).uv(u0, v1).endVertex();
        buffer.vertex(pose, left + tileWidth, bottom, 0).uv(u1, v1).endVertex();
        buffer.vertex(pose, left + tileWidth, top, 0).uv(u1, v0).endVertex();
        buffer.vertex(pose, left, top, 0).uv(u0, v0).endVertex();
      }
    }
    BufferUploader.drawWithShader(buffer.end());
    RenderSystem.disableBlend();
    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
  }
}
