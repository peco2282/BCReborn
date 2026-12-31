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
package com.peco2282.bcreborn.core.block.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.peco2282.bcreborn.BCRebornCore;
import com.peco2282.bcreborn.common.LaserData;
import com.peco2282.bcreborn.common.LaserKind;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class LaserRenderer {
  public static final ResourceLocation LASER_RED = BCRebornCore.location("textures/laser_beams/red.png");
  public static final ResourceLocation LASER_BLUE = BCRebornCore.location("textures/laser_beams/blue.png");
  public static final ResourceLocation LASER_GREEN = BCRebornCore.location("textures/laser_beams/green.png");
  public static final ResourceLocation LASER_YELLOW = BCRebornCore.location("textures/laser_beams/yellow.png");
  public static final ResourceLocation LASER_STRIPES = BCRebornCore.location("textures/laser_beams/stripes.png");
  public static final ResourceLocation LASER_BLUE_STRIPES = BCRebornCore.location("textures/laser_beams/blue_stripes.png");

  /** Original {@code RenderLaser.STEP}: the length of one ring of the wave. */
  private static final float WAVE_STEP = 0.04F;
  /** Rings of one wave, and rings of the whole wave part of a laser (original {@code scaledBoxes} sizes). */
  private static final int WAVE_RINGS = 20;
  private static final int WAVE_LENGTH = 100;

  /**
   * @param packedLight the light at the laser's owner; a glowing laser is always at full brightness (original
   *                    {@code doRenderLaser()})
   */
  public static void renderLaser(PoseStack poseStack, MultiBufferSource buffer, LaserData laser, int packedLight) {
    if (!laser.isVisible) return;

    ResourceLocation texture = texture(laser.kind);

    // No tint: the textures carry the colour (blue.png is about 50/115/223). Overlay 0,0 is the red hurt flash of entity render types, which turned blue into purple.

    poseStack.pushPose();

    // Translation to tail
    poseStack.translate(laser.tail.x, laser.tail.y, laser.tail.z);

    // Rotate to match angles
    // order: Y rotation then Z rotation
    poseStack.mulPose(Axis.YP.rotationDegrees((float) laser.angleZ));
    poseStack.mulPose(Axis.ZP.rotationDegrees((float) laser.angleY));

    VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));

    // Original getBox(): the texture moves by one texel for every step of the animation.
    renderLine(poseStack.last().pose(), poseStack.last().normal(), consumer, 0, (float) laser.renderSize, 40 - laser.laserTexAnimation,
      laser.isGlowing ? LightTexture.FULL_BRIGHT : packedLight);

    poseStack.popPose();
  }

  private static ResourceLocation texture(LaserKind kind) {
    return switch (kind) {
      case Red -> LASER_RED;
      case Blue -> LASER_BLUE;
      case Stripes -> LASER_STRIPES;
      case BlueStripes -> LASER_BLUE_STRIPES;
      case Yellow -> LASER_YELLOW;
      case Green -> LASER_GREEN;
    };
  }

  /**
   * Original {@code RenderLaser.doRenderLaserWave()}: from the head, the first four blocks swell and shrink in rings,
   * the rest is a plain laser.
   */
  public static void renderLaserWave(PoseStack poseStack, MultiBufferSource buffer, LaserData laser) {
    if (!laser.isVisible || laser.renderSize <= 0) return;

    VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture(laser.kind)));
    poseStack.pushPose();
    poseStack.translate(laser.head.x, laser.head.y, laser.head.z);
    // The angles run from the tail to the head; this laser is drawn from the head.
    poseStack.mulPose(Axis.YP.rotationDegrees((float) laser.angleZ));
    poseStack.mulPose(Axis.ZP.rotationDegrees((float) laser.angleY + 180.0F));
    Matrix4f m4 = poseStack.last().pose();
    Matrix3f m3 = poseStack.last().normal();

    float length = (float) laser.renderSize;
    float x = 0;
    for (int ring = 0; ring < WAVE_LENGTH && x < length; ring++) {
      float end = Math.min(length, x + WAVE_STEP);
      float half = laser.waveSize * (0.2F - 0.1F * (float) Math.cos((ring % WAVE_RINGS) / (float) WAVE_RINGS * 2 * Math.PI));
      renderTube(m4, m3, consumer, x, end, half, x % 1.0F, x % 1.0F + WAVE_STEP);
      // The step between two rings of different size.
      renderCap(m4, m3, consumer, x, half, -1);
      renderCap(m4, m3, consumer, end, half, 1);
      x = end;
    }
    if (x < length) {
      renderLine(m4, m3, consumer, x, length, 40 - laser.laserTexAnimation, LightTexture.FULL_BRIGHT);
    }
    poseStack.popPose();
  }

  /**
   * Original {@code RenderLaser.doRenderLaserLine()}: model boxes of 16 x 1 x 1 texels on a 64 x 32 texture, one per
   * block, the last one squeezed into what is left.
   */
  private static void renderLine(Matrix4f m4, Matrix3f m3, VertexConsumer consumer, float from, float to, int texel, int light) {
    float half = 1.0F / 32.0F;
    for (float x = from; x < to; x += 1.0F) {
      float end = Math.min(to, x + 1.0F);
      // The faces of a model box: top and bottom in the first row of texels, the sides in the second.
      renderSide(m4, m3, consumer, x, end, -half, -half, half, -half, u(texel + 1), u(texel + 17), v(0), v(1), 0, -1, 0, light);
      renderSide(m4, m3, consumer, x, end, half, half, -half, half, u(texel + 17), u(texel + 33), v(0), v(1), 0, 1, 0, light);
      renderSide(m4, m3, consumer, x, end, -half, half, -half, -half, u(texel + 1), u(texel + 17), v(1), v(2), 0, 0, -1, light);
      renderSide(m4, m3, consumer, x, end, half, -half, half, half, u(texel + 18), u(texel + 34), v(1), v(2), 0, 0, 1, light);
    }
  }

  private static float u(int texel) {
    return texel / 64.0F;
  }

  private static float v(int texel) {
    return texel / 32.0F;
  }

  private static void renderTube(Matrix4f m4, Matrix3f m3, VertexConsumer consumer, float x1, float x2, float half, float v1, float v2) {
    renderSide(m4, m3, consumer, x1, x2, -half, -half, half, -half, 0, 1, v1, v2, 0, 1, 0, LightTexture.FULL_BRIGHT);
    renderSide(m4, m3, consumer, x1, x2, half, half, -half, half, 0, 1, v1, v2, 0, -1, 0, LightTexture.FULL_BRIGHT);
    renderSide(m4, m3, consumer, x1, x2, -half, half, -half, -half, 0, 1, v1, v2, 0, 0, 1, LightTexture.FULL_BRIGHT);
    renderSide(m4, m3, consumer, x1, x2, half, -half, half, half, 0, 1, v1, v2, 0, 0, -1, LightTexture.FULL_BRIGHT);
  }

  private static void renderCap(Matrix4f m4, Matrix3f m3, VertexConsumer consumer, float x, float half, float nx) {
    float[][] corners = {{-half, -half, 0, 0}, {half, -half, 0, 1}, {half, half, 1, 1}, {-half, half, 1, 0}};
    for (float[] c : corners) {
      consumer.vertex(m4, x, c[0], c[1]).color(255, 255, 255, 255).uv(c[2], c[3]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(15728880).normal(m3, nx, 0, 0).endVertex();
    }
  }

  private static void renderSide(Matrix4f m4, Matrix3f m3, VertexConsumer consumer, float x1, float x2, float y1, float y2, float z1, float z2, float u1, float u2, float v1, float v2, float nx, float ny, float nz, int light) {
    consumer.vertex(m4, x1, y1, z1).color(255, 255, 255, 255).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(m3, nx, ny, nz).endVertex();
    consumer.vertex(m4, x2, y1, z1).color(255, 255, 255, 255).uv(u2, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(m3, nx, ny, nz).endVertex();
    consumer.vertex(m4, x2, y2, z2).color(255, 255, 255, 255).uv(u2, v2).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(m3, nx, ny, nz).endVertex();
    consumer.vertex(m4, x1, y2, z2).color(255, 255, 255, 255).uv(u1, v2).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(m3, nx, ny, nz).endVertex();
  }
}
