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
package com.peco2282.bcreborn.common.block.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public class EngineModel {
  final ModelPart base;
  final ModelPart trunk;
  final ModelPart moving;
  final ModelPart chamber;
  private final float initialY;

  public EngineModel(ModelPart root) {
    this.base = root.getChild("base");
    this.trunk = root.getChild("trunk");
    this.moving = root.getChild("moving");
    this.chamber = root.getChild("chamber");
    this.initialY = this.moving.y;
  }

  public static LayerDefinition createLayer() {
    MeshDefinition mesh = new MeshDefinition();
    PartDefinition root = mesh.getRoot();

    // base部分（固定）
    root.addOrReplaceChild("base",
      CubeListBuilder.create()
        .texOffs(0, 1)
        .addBox(-8.0F, -8.0F, -8.0F, 16, 4, 16),
      PartPose.offset(8.0F, 8.0F, 8.0F)
    );

    // trunk部分（上下に動くピストン）
    root.addOrReplaceChild("trunk",
      CubeListBuilder.create()
        .texOffs(1, 1)
        .addBox(-4, -4, -4, 8, 12, 8),
      PartPose.offset(8.0F, 8.0F, 8.0F));


    root.addOrReplaceChild("moving",
      CubeListBuilder.create()
        .texOffs(0, 1)
        .addBox(-8F, -4, -8F, 16, 4, 16),
      PartPose.offset(8.0F, 8.0F, 8.0F));

    // chamber部分（固定・中間層）
    root.addOrReplaceChild("chamber",
      CubeListBuilder.create()
        .texOffs(1, 1)
        .addBox(-5F, -4, -5F, 10, 2, 10),
      PartPose.offset(8.0F, 8.0F, 8.0F));

    return LayerDefinition.create(mesh, 64, 32);
  }

  /**
   * Original {@code RenderEngine.render()}.
   *
   * @param step how far the piston is out, 0 to 7.99 pixels
   */
  public void render(PoseStack poseStack, MultiBufferSource buffers, ResourceLocation baseTexture, ResourceLocation chamberTexture,
                     ResourceLocation trunkTexture, float step, int light, int overlay) {
    // Each buffer is used right after getBuffer(): asking for the next one may flush it.
    VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(baseTexture));
    base.render(poseStack, consumer, light, overlay);
    moving.y = initialY + step;
    moving.render(poseStack, consumer, light, overlay);
    // The chamber is stacked from the base up into the piston, so it fills the gap when the piston is out.
    consumer = buffers.getBuffer(RenderType.entityCutout(chamberTexture));
    for (int i = 0; i <= step + 2; i += 2) {
      chamber.y = initialY + i;
      chamber.render(poseStack, consumer, light, overlay);
    }
    trunk.render(poseStack, buffers.getBuffer(RenderType.entityCutout(trunkTexture)), light, overlay);
  }
}
