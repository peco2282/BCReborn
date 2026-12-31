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
package com.peco2282.bcreborn.factory.block.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.peco2282.bcreborn.factory.block.entity.TankBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import org.joml.Matrix4f;

public class TankRenderer implements BlockEntityRenderer<TankBlockEntity> {
  /** Original FluidRenderer.DISPLAY_STAGES. */
  private static final int STAGES = 100;

  public TankRenderer(BlockEntityRendererProvider.Context context) {
  }

  @Override
  public void render(TankBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
    FluidStack liquid = blockEntity.tank.getFluid();
    if (liquid.isEmpty() || liquid.getAmount() <= 0) {
      return;
    }

    float fillRatio = (float) liquid.getAmount() / (float) blockEntity.tank.getCapacity();

    IClientFluidTypeExtensions fluidExt = IClientFluidTypeExtensions.of(liquid.getFluid());
    TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(fluidExt.getStillTexture(liquid));
    int color = fluidExt.getTintColor(liquid);
    float r = ((color >> 16) & 0xFF) / 255.0f;
    float g = ((color >> 8) & 0xFF) / 255.0f;
    float b = (color & 0xFF) / 255.0f;
    float a = ((color >> 24) & 0xFF) / 255.0f;
    if (a == 0) a = 1.0f;

    // Original FluidRenderer: 0.01..0.99 wide in 100 steps of height (at least one), scaled by RenderTank to 0.75 of the
    // block. The fluid stands on the floor and a full tank reaches 0.99, so stacked tanks look like one column.
    int stage = Math.max(1, Math.min(STAGES - 1, (int) (fillRatio * (STAGES - 1))));
    float level = stage / (float) STAGES;
    float min = 0.125F + 0.75F * 0.01F;
    float max = 0.125F + 0.75F * 0.99F;
    float bottom = 0.0005F;
    float top = bottom + 0.999F * level;

    float u0 = sprite.getU(0.16D);
    float u1 = sprite.getU(15.84D);
    float v0 = sprite.getV(0.16D);
    float v1 = sprite.getV(15.84D);
    float vTop = sprite.getV(16.0D * (1.0D - level));
    float vBottom = sprite.getV1();

    Quads quads = new Quads(poseStack.last().pose(), bufferSource.getBuffer(RenderType.translucent()), r, g, b, a, packedLight);

    quads.vertex(min, top, min, u0, v0).vertex(min, top, max, u0, v1).vertex(max, top, max, u1, v1).vertex(max, top, min, u1, v0);
    quads.vertex(min, bottom, min, u0, v0).vertex(max, bottom, min, u1, v0).vertex(max, bottom, max, u1, v1).vertex(min, bottom, max, u0, v1);
    side(quads, min, min, min, max, bottom, top, u0, u1, vTop, vBottom);
    side(quads, max, max, max, min, bottom, top, u0, u1, vTop, vBottom);
    side(quads, max, min, min, min, bottom, top, u0, u1, vTop, vBottom);
    side(quads, min, max, max, max, bottom, top, u0, u1, vTop, vBottom);
  }

  /** One side, from (x0, z0) to (x1, z1) as seen from outside, left to right. */
  private static void side(Quads quads, float x0, float z0, float x1, float z1, float bottom, float top,
                           float u0, float u1, float vTop, float vBottom) {
    quads.vertex(x0, bottom, z0, u0, vBottom).vertex(x1, bottom, z1, u1, vBottom)
      .vertex(x1, top, z1, u1, vTop).vertex(x0, top, z0, u0, vTop);
  }

  private record Quads(Matrix4f matrix, VertexConsumer consumer, float r, float g, float b, float a, int light) {
    Quads vertex(float x, float y, float z, float u, float v) {
      consumer.vertex(matrix, x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(0).uv2(light).normal(0, 1, 0).endVertex();
      return this;
    }
  }
}
