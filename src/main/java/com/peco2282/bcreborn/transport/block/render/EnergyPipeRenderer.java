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
import com.peco2282.bcreborn.BCRebornCore;
import com.peco2282.bcreborn.api.transport.pluggable.IPipePluggableRenderer;
import com.peco2282.bcreborn.api.transport.pluggable.PipePluggable;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.transport.EnergyTransportModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/**
 * The power inside a pipe, after the original {@code PipeTransportPowerRenderer}: one bar per connected side that
 * carries power, from the edge of the block to the centre, as thick as the power that passes there. The bars are cyan,
 * and red while the pipe is overloaded.
 */
public class EnergyPipeRenderer implements BlockEntityRenderer<PipeBlockEntity> {
  private static final ResourceLocation POWER = BCRebornCore.location("block/misc/texture_cyan");
  private static final ResourceLocation OVERLOAD = BCRebornCore.location("block/misc/texture_red_lit");
  private static final int POWER_STAGES = 256;
  private static final double POWER_MAGIC = 0.7;
  private static final float MIN_SIZE = 0.005f;
  private static final float PIPE_SIZE = 0.5f;

  public EnergyPipeRenderer(BlockEntityRendererProvider.Context context) {
  }

  @Override
  public void render(PipeBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                     MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
    renderPluggables(blockEntity, poseStack, bufferSource, packedLight, packedOverlay);
    PipeWireRenderer.render(blockEntity, poseStack, bufferSource, packedLight, packedOverlay);

    EnergyTransportModule module = blockEntity.getEnergyTransportModule();
    if (module == null) return;

    TextureAtlasSprite sprite = null;
    VertexConsumer consumer = null;
    for (Direction side : Direction.values()) {
      float half = halfThickness(module.displayPower[side.get3DDataValue()]);
      if (half <= 0 || !PipeBlock.isConnected(blockEntity.getBlockState(), side)) continue;
      if (consumer == null) {
        sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(module.isOverloaded() ? OVERLOAD : POWER);
        consumer = bufferSource.getBuffer(RenderType.cutout());
      }
      float lo = 0.5f - half;
      float hi = 0.5f + half;
      float x0 = side == Direction.WEST ? 0 : lo;
      float y0 = side == Direction.DOWN ? 0 : lo;
      float z0 = side == Direction.NORTH ? 0 : lo;
      float x1 = side == Direction.EAST ? 1 : hi;
      float y1 = side == Direction.UP ? 1 : hi;
      float z1 = side == Direction.SOUTH ? 1 : hi;
      poseStack.pushPose();
      // The bars overlap in the centre: a slightly different size for each keeps them from flickering.
      float scale = 1.0f - side.get3DDataValue() * 0.0001f;
      poseStack.translate(0.5f, 0.5f, 0.5f);
      poseStack.scale(scale, scale, scale);
      poseStack.translate(-0.5f, -0.5f, -0.5f);
      BoxQuads.box(poseStack.last(), consumer, sprite, x0, y0, z0, x1, y1, z1, 1.0f, 1.0f, 1.0f, 1.0f, packedLight,
        BoxQuads.ALL_FACES);
      poseStack.popPose();
    }
  }

  /** Half the width of the bar for {@code power} RF/t, 0 for none. */
  private static float halfThickness(int power) {
    if (power <= 0) return 0;
    int stage = Math.min((int) Math.ceil(Math.pow(power, POWER_MAGIC)), POWER_STAGES - 1);
    return MIN_SIZE / 2 + (PIPE_SIZE - MIN_SIZE) / 2 / POWER_STAGES * stage;
  }

  @Override
  public boolean shouldRenderOffScreen(PipeBlockEntity blockEntity) {
    return false;
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  private void renderPluggables(PipeBlockEntity pipe, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
    for (Direction side : Direction.values()) {
      PipePluggable<?> pluggable = pipe.sideProperties.pluggables[side.ordinal()];
      if (pluggable != null) {
        IPipePluggableRenderer renderer = pluggable.getRenderer();
        renderer.renderPluggable(pipe.getPipe(), side, pluggable, 0, poseStack, buffer, packedLight, packedOverlay);
      }
    }
  }
}
