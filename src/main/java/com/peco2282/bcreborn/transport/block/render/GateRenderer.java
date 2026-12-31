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
package com.peco2282.bcreborn.transport.block.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.peco2282.bcreborn.api.gates.IGateExpansion;
import com.peco2282.bcreborn.api.transport.IPipe;
import com.peco2282.bcreborn.api.transport.pluggable.IPipePluggableDynamicRenderer;
import com.peco2282.bcreborn.api.transport.pluggable.IPipePluggableRenderer;
import com.peco2282.bcreborn.api.transport.pluggable.PipePluggable;
import com.peco2282.bcreborn.transport.gates.GateDefinition;
import com.peco2282.bcreborn.transport.gates.GateLayers;
import com.peco2282.bcreborn.transport.gates.GatePluggable;
import com.peco2282.bcreborn.transport.pipe.pluggable.PluggableBoxes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * A placed gate (original {@code PipeRendererTESR.renderGate}): the body, the lit or dark front, the material and one
 * overlay per expansion. The front layers move out and in while the gate is pulsing.
 */
@OnlyIn(Dist.CLIENT)
public final class GateRenderer implements IPipePluggableRenderer, IPipePluggableDynamicRenderer {
  public static final GateRenderer INSTANCE = new GateRenderer();

  /** Original trims: the body is a little wider than the layers in front of it. */
  private static final float BODY_TRIM = 0.1F, LAYER_TRIM = 0.13F;

  private GateRenderer() {
  }

  @Override
  public void renderPluggable(IPipe pipe, Direction side, PipePluggable<?> pipePluggable, int renderPass, PoseStack poseStack,
                              MultiBufferSource buffer, int packedLight, int packedOverlay) {
    renderPluggable(pipe, side, pipePluggable, poseStack, buffer, packedLight, packedOverlay);
  }

  @Override
  public void renderPluggable(IPipe pipe, Direction side, PipePluggable<?> pipePluggable, PoseStack poseStack,
                              MultiBufferSource buffer, int packedLight, int packedOverlay) {
    GatePluggable gate = (GatePluggable) pipePluggable;
    PoseStack.Pose pose = poseStack.last();
    VertexConsumer consumer = buffer.getBuffer(RenderType.cutout());
    int frontLight = gate.isLit ? LightTexture.FULL_BRIGHT : packedLight;
    ResourceLocation body = GateLayers.bodyTexture(gate.getLogic());
    ResourceLocation front = GateLayers.frontTexture(gate.getLogic(), gate.isLit);

    // The body has a hole for the lamp, so it is drawn on the front too. Lamp and material also show at the back.
    int frontAndBack = BoxQuads.mask(side) | BoxQuads.mask(side.getOpposite());
    box(pose, consumer, side, body, BODY_TRIM, 0, 0, packedLight, BoxQuads.ALL_FACES);
    box(pose, consumer, side, front, BODY_TRIM, 0, 0, frontLight, frontAndBack);

    float offset = pulseOffset(gate);
    if (offset > 0) {
      box(pose, consumer, side, body, LAYER_TRIM, 0, offset, packedLight, BoxQuads.ALL_FACES);
      box(pose, consumer, side, front, LAYER_TRIM, 0, offset, frontLight, BoxQuads.mask(side));
    }
    if (gate.getMaterial() != GateDefinition.GateMaterial.REDSTONE) {
      box(pose, consumer, side, GateLayers.materialTexture(gate.getMaterial()), LAYER_TRIM, 1, offset, packedLight, frontAndBack);
    }
    for (IGateExpansion expansion : gate.getExpansions()) {
      if (expansion == null) continue;
      box(pose, consumer, side, GateLayers.expansionTexture(expansion), LAYER_TRIM, 2, offset, packedLight, BoxQuads.mask(side));
    }
  }

  /** Original {@code translateCenter}: out for half of the pulse, back in for the other half. */
  private static float pulseOffset(GatePluggable gate) {
    float stage = gate.getPulseStage() * 2F;
    if (!gate.isPulsing && stage == 0) return 0;
    float amplitude = 0.10F, start = 0.01F;
    return (stage < 1 ? stage * amplitude : amplitude - (stage - 1F) * amplitude) + start;
  }

  /** @param layer how far the box stands out of the body, in thousandths of a block, so the layers do not flicker */
  private static void box(PoseStack.Pose pose, VertexConsumer consumer, Direction side, ResourceLocation texture, float trim,
                          int layer, float offset, int light, int faces) {
    AABB box = PluggableBoxes.box(side, 0.25F + trim / 2F, 0.75F - trim / 2F, 0.15F - 0.001F * layer, 0.251F)
      .move(side.getStepX() * offset, side.getStepY() * offset, side.getStepZ() * offset);
    BoxQuads.box(pose, consumer, Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture),
      (float) box.minX, (float) box.minY, (float) box.minZ, (float) box.maxX, (float) box.maxY, (float) box.maxZ,
      1, 1, 1, 1, light, faces);
  }
}
