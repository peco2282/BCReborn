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
package com.peco2282.bcreborn.silicon.block.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.peco2282.bcreborn.common.LaserData;
import com.peco2282.bcreborn.core.block.render.LaserRenderer;
import com.peco2282.bcreborn.silicon.block.entity.LaserBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;

/** The beam from a laser to the table it powers, drawn like the other BuildCraft beams. */
public class LaserBlockEntityRenderer implements BlockEntityRenderer<LaserBlockEntity> {
  public LaserBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
  }

  @Override
  public void render(LaserBlockEntity laserBlockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
    LaserData laser = laserBlockEntity.laser;

    if (laser == null || !laser.isVisible) {
      return;
    }

    laser.update();

    // The beam's ends are world positions; the renderer starts at the block's corner.
    BlockPos pos = laserBlockEntity.getBlockPos();
    poseStack.pushPose();
    poseStack.translate(-pos.getX(), -pos.getY(), -pos.getZ());
    LaserRenderer.renderLaser(poseStack, bufferSource, laser, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
    poseStack.popPose();
  }

  @Override
  public boolean shouldRenderOffScreen(LaserBlockEntity laserBlockEntity) {
    return true;
  }
}
