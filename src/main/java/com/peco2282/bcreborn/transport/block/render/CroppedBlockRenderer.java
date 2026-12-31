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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a block cut down to a box, for facades. The texture is cropped, not squeezed, like the original
 * {@code RenderBlocks.setRenderBounds()}, so the frame of a hollow facade continues the pattern of the block.
 */
@OnlyIn(Dist.CLIENT)
public final class CroppedBlockRenderer {
  private static final int STRIDE = 8;
  private static final int U = 4;

  private CroppedBlockRenderer() {
  }

  /** @param level with {@code pos}, where the colour of grass and leaves is taken from; null for an item */
  public static void render(BlockState state, AABB box, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos,
                            PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
    var minecraft = Minecraft.getInstance();
    var model = minecraft.getBlockRenderer().getBlockModel(state);
    RandomSource random = RandomSource.create(42);
    for (var type : model.getRenderTypes(state, random, ModelData.EMPTY)) {
      VertexConsumer consumer = buffer.getBuffer(RenderTypeHelper.getEntityRenderType(type, false));
      for (int i = 0; i <= Direction.values().length; i++) {
        Direction face = i == 0 ? null : Direction.values()[i - 1];
        random.setSeed(42);
        for (BakedQuad quad : model.getQuads(state, face, random, ModelData.EMPTY, type)) {
          float r = 1, g = 1, b = 1;
          if (quad.isTinted()) {
            int color = minecraft.getBlockColors().getColor(state, level, pos, quad.getTintIndex());
            r = (color >> 16 & 255) / 255.0F;
            g = (color >> 8 & 255) / 255.0F;
            b = (color & 255) / 255.0F;
          }
          consumer.putBulkData(poseStack.last(), crop(quad, box), r, g, b, light, overlay);
        }
      }
    }
  }

  private static BakedQuad crop(BakedQuad quad, AABB box) {
    int[] from = quad.getVertices();
    int[] to = from.clone();
    float[] edge1 = new float[3];
    float[] edge2 = new float[3];
    float length1 = 0;
    float length2 = 0;
    for (int axis = 0; axis < 3; axis++) {
      edge1[axis] = value(from, 1, axis) - value(from, 0, axis);
      edge2[axis] = value(from, 3, axis) - value(from, 0, axis);
      length1 += edge1[axis] * edge1[axis];
      length2 += edge2[axis] * edge2[axis];
    }
    if (length1 == 0 || length2 == 0) return quad;
    for (int vertex = 0; vertex < 4; vertex++) {
      float along1 = 0;
      float along2 = 0;
      for (int axis = 0; axis < 3; axis++) {
        Direction.Axis direction = Direction.Axis.VALUES[axis];
        float moved = (float) Math.max(box.min(direction), Math.min(box.max(direction), value(from, vertex, axis)));
        to[vertex * STRIDE + axis] = Float.floatToRawIntBits(moved);
        along1 += (moved - value(from, 0, axis)) * edge1[axis];
        along2 += (moved - value(from, 0, axis)) * edge2[axis];
      }
      // The corners of a quad are a rectangle, on the block and on the texture.
      for (int axis = U; axis < U + 2; axis++) {
        float start = value(from, 0, axis);
        to[vertex * STRIDE + axis] = Float.floatToRawIntBits(start
          + along1 / length1 * (value(from, 1, axis) - start) + along2 / length2 * (value(from, 3, axis) - start));
      }
    }
    return new BakedQuad(to, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
  }

  private static float value(int[] vertices, int vertex, int offset) {
    return Float.intBitsToFloat(vertices[vertex * STRIDE + offset]);
  }
}
