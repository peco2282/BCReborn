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
import com.peco2282.bcreborn.common.LaserData;
import com.peco2282.bcreborn.common.block.entity.MarkerBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class MarkerBlockEntityRenderer<T extends MarkerBlockEntity> implements BlockEntityRenderer<T> {
  public MarkerBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
  }

  @Override
  public void render(T blockEntity, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int combinedLight, int combinedOverlay) {
    poseStack.pushPose();
    // The lasers are in world coordinates. Only the beam of the Laser moves its texture (original TileLaser).
    poseStack.translate(-blockEntity.getBlockPos().getX(), -blockEntity.getBlockPos().getY(), -blockEntity.getBlockPos().getZ());
    for (LaserData laser : blockEntity.lasers) {
      laser.update();
      LaserRenderer.renderLaser(poseStack, buffer, laser, combinedLight);
    }

    for (LaserData laser : blockEntity.signals) {
      laser.update();
      LaserRenderer.renderLaser(poseStack, buffer, laser, combinedLight);
    }

    poseStack.popPose();
  }

  @Override
  public boolean shouldRenderOffScreen(T blockEntity) {
    return true;
  }

  @Override
  public int getViewDistance() {
    return 64;
  }
}
