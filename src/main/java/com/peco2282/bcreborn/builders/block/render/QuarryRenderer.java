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
package com.peco2282.bcreborn.builders.block.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.peco2282.bcreborn.builders.block.entity.QuarryBlockEntity;
import com.peco2282.bcreborn.common.Box;
import com.peco2282.bcreborn.common.LaserData;
import com.peco2282.bcreborn.core.block.render.LaserRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import com.peco2282.bcreborn.transport.block.render.BoxQuads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;

public class QuarryRenderer implements BlockEntityRenderer<QuarryBlockEntity> {
  /** Block atlas sprites (textures/block/quarry_block/...). */
  private static final ResourceLocation DRILL_TEXTURE = com.peco2282.bcreborn.BCRebornBuilders.location("block/quarry_block/drill");
  private static final ResourceLocation DRILL_HEAD_TEXTURE = com.peco2282.bcreborn.BCRebornBuilders.location("block/quarry_block/drill_head");
  private static final ResourceLocation DRILL_XZ_TEXTURE = com.peco2282.bcreborn.BCRebornBuilders.location("block/quarry_block/drill_xz");

  public QuarryRenderer(BlockEntityRendererProvider.Context context) {
  }

  @Override
  public void render(QuarryBlockEntity quarry, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int combinedLight, int combinedOverlay) {
    com.peco2282.bcreborn.core.block.render.HatchRenderer.render(quarry, poseStack, buffer);
    com.peco2282.bcreborn.core.block.render.LedRenderer.render(quarry, poseStack, buffer);
    // Render the box (lasers)
    Box box = quarry.getBox();
    // Original TileQuarry.createUtilsIfNeeded(): box.isVisible = false once the frame is built (stage != BUILDING).
    if (box.isInitialized() && box.lasersData != null && quarry.getStage() == QuarryBlockEntity.Stage.BUILDING) {
      poseStack.pushPose();
      poseStack.translate(-quarry.getBlockPos().getX(), -quarry.getBlockPos().getY(), -quarry.getBlockPos().getZ());
      for (LaserData laser : box.lasersData) {
        if (laser == null) continue;
        laser.update();
        LaserRenderer.renderLaser(poseStack, buffer, laser, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
      }
      poseStack.popPose();
    }

    // Original EntityMechanicalArm: once the frame is built, two beams along the top of the frame, a column down to
    // the drill and the drill head.
    if (quarry.getStage() != QuarryBlockEntity.Stage.BUILDING && quarry.getStage() != QuarryBlockEntity.Stage.DONE && box.isInitialized()) {
      renderArm(quarry, box, partialTicks, poseStack, buffer, combinedLight);
    }
  }

  /** Half the width of the beams and the column (original 0.5 wide). */
  private static final float ARM = 0.25F;
  /** Half the width of the drill head (original 0.2 wide). */
  private static final float HEAD = 0.1F;

  private static void renderArm(QuarryBlockEntity quarry, Box box, float partialTicks, PoseStack poseStack,
                                MultiBufferSource buffer, int light) {
    var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
    TextureAtlasSprite drill = atlas.apply(DRILL_TEXTURE);
    TextureAtlasSprite drillSide = atlas.apply(DRILL_XZ_TEXTURE);
    TextureAtlasSprite drillHead = atlas.apply(DRILL_HEAD_TEXTURE);
    VertexConsumer consumer = buffer.getBuffer(RenderType.cutout());
    BlockPos origin = quarry.getBlockPos();

    // The head is the centre of the column above the block being dug (the original kept its corner).
    double headX = quarry.getHeadPosX(partialTicks) - origin.getX();
    double headY = quarry.getHeadPosY(partialTicks) - origin.getY();
    double headZ = quarry.getHeadPosZ(partialTicks) - origin.getZ();
    // Original roots: 0.75 inside the frame corner, a quarter above the top of the frame.
    double rootX = box.xMin + 0.75 - origin.getX();
    double rootY = box.yMax + 0.25 - origin.getY();
    double rootZ = box.zMin + 0.75 - origin.getZ();
    double lengthX = box.sizeX() - 2 + 0.5;
    double lengthZ = box.sizeZ() - 2 + 0.5;

    int topBottom = BoxQuads.mask(Direction.UP) | BoxQuads.mask(Direction.DOWN);
    int sides = BoxQuads.ALL_FACES & ~topBottom;
    // X beam: drill texture on top and bottom, the side texture on the sides (original newDrill(xz = true)).
    tiled(poseStack, consumer, drill, drillSide, topBottom, sides, Direction.Axis.X,
      rootX, rootY, headZ - ARM, rootX + lengthX, rootY + 2 * ARM, headZ + ARM, light);
    // Z beam.
    tiled(poseStack, consumer, drill, drillSide, topBottom, sides, Direction.Axis.Z,
      headX - ARM, rootY, rootZ, headX + ARM, rootY + 2 * ARM, rootZ + lengthZ, light);
    // Column from above the head up to the beams, all faces in the drill texture.
    if (rootY > headY + 1) {
      tiled(poseStack, consumer, drill, drill, BoxQuads.ALL_FACES, 0, Direction.Axis.Y,
        headX - ARM, headY + 1, headZ - ARM, headX + ARM, rootY, headZ + ARM, light);
    }
    // Drill head, one block tall.
    tiled(poseStack, consumer, drillHead, drillHead, BoxQuads.ALL_FACES, 0, Direction.Axis.Y,
      headX - HEAD, headY, headZ - HEAD, headX + HEAD, headY + 1, headZ + HEAD, light);
  }

  /**
   * Draws a box whose texture repeats every block along {@code axis}, like the original RenderEntityBlock, which
   * drew an entity block one unit at a time.
   */
  private static void tiled(PoseStack poseStack, VertexConsumer consumer, TextureAtlasSprite first, TextureAtlasSprite second,
                            int firstFaces, int secondFaces, Direction.Axis axis,
                            double x0, double y0, double z0, double x1, double y1, double z1, int light) {
    double start = axis == Direction.Axis.X ? x0 : axis == Direction.Axis.Y ? y0 : z0;
    double end = axis == Direction.Axis.X ? x1 : axis == Direction.Axis.Y ? y1 : z1;
    for (double from = start; from < end - 1.0E-4; from += 1.0) {
      double to = Math.min(end, from + 1.0);
      // Each unit is drawn in its own block space, so the texture lays out from 0 to 1 within it.
      double ox = Math.floor(x0), oy = Math.floor(y0), oz = Math.floor(z0);
      switch (axis) {
        case X -> ox = from;
        case Y -> oy = from;
        case Z -> oz = from;
      }
      float ax0 = (float) ((axis == Direction.Axis.X ? from : x0) - ox), ax1 = (float) ((axis == Direction.Axis.X ? to : x1) - ox);
      float ay0 = (float) ((axis == Direction.Axis.Y ? from : y0) - oy), ay1 = (float) ((axis == Direction.Axis.Y ? to : y1) - oy);
      float az0 = (float) ((axis == Direction.Axis.Z ? from : z0) - oz), az1 = (float) ((axis == Direction.Axis.Z ? to : z1) - oz);
      poseStack.pushPose();
      poseStack.translate(ox, oy, oz);
      PoseStack.Pose pose = poseStack.last();
      int keep = BoxQuads.ALL_FACES;
      if (from > start + 1.0E-4) keep &= ~BoxQuads.mask(Direction.get(Direction.AxisDirection.NEGATIVE, axis));
      if (to < end - 1.0E-4) keep &= ~BoxQuads.mask(Direction.get(Direction.AxisDirection.POSITIVE, axis));
      if ((firstFaces & keep) != 0) {
        BoxQuads.box(pose, consumer, first, ax0, ay0, az0, ax1, ay1, az1, 1, 1, 1, 1, light, firstFaces & keep);
      }
      if ((secondFaces & keep) != 0) {
        BoxQuads.box(pose, consumer, second, ax0, ay0, az0, ax1, ay1, az1, 1, 1, 1, 1, light, secondFaces & keep);
      }
      poseStack.popPose();
    }
  }

  @Override
  public boolean shouldRenderOffScreen(QuarryBlockEntity quarry) {
    return true;
  }

  @Override
  public int getViewDistance() {
    return 128;
  }
}
