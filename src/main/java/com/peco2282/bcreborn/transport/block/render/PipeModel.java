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

import com.peco2282.bcreborn.common.render.TwoWayModel;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The shape of every pipe (original {@code PipeRendererWorld}). On top of {@link TwoWayModel}, an arm towards a block
 * that does not fill its space, such as a chest, goes on until it touches that block (fancy graphics only).
 */
@OnlyIn(Dist.CLIENT)
public class PipeModel extends TwoWayModel {
  /** How far each arm reaches into the next block, by {@link Direction#get3DDataValue()}. */
  private static final ModelProperty<float[]> REACH = new ModelProperty<>();
  private static final float INNER_BRIGHTNESS = 0.67f;
  private static final float ARM_MIN = 0.26f;
  private static final float ARM_MAX = 0.74f;

  public PipeModel(BakedModel original) {
    super(original, PipeBlock.PROPERTY_MAP, INNER_BRIGHTNESS, false);
  }

  @Override
  public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
    ModelData result = super.getModelData(level, pos, state, data);
    float[] reach = Minecraft.useFancyGraphics() ? reach(level, pos, state) : null;
    return reach == null ? result : result.derive().with(REACH, reach).build();
  }

  private static float @Nullable [] reach(BlockAndTintGetter level, BlockPos pos, BlockState state) {
    float[] reach = null;
    for (Direction side : Direction.values()) {
      if (!state.getValue(PipeBlock.PROPERTY_MAP.get(side))) continue;
      BlockPos next = pos.relative(side);
      BlockState neighbour = level.getBlockState(next);
      if (neighbour.getBlock() instanceof PipeBlock || neighbour.isSolidRender(level, next)) continue;
      VoxelShape shape = neighbour.getShape(level, next);
      if (shape.isEmpty()) continue;
      double gap = side.getAxisDirection() == Direction.AxisDirection.POSITIVE
        ? shape.min(side.getAxis()) : 1 - shape.max(side.getAxis());
      if (gap <= 0 || gap >= 1) continue;
      if (reach == null) reach = new float[6];
      reach[side.get3DDataValue()] = (float) gap;
    }
    return reach;
  }

  @Override
  protected void addQuads(List<BakedQuad> quads, ModelData data) {
    float[] reach = data.get(REACH);
    if (reach == null) return;
    for (int i = 0, size = quads.size(); i < size; i++) {
      BakedQuad quad = quads.get(i);
      Direction arm = arm(quad);
      if (arm != null && reach[arm.get3DDataValue()] > 0) {
        quads.add(extended(quad, arm, reach[arm.get3DDataValue()]));
      }
    }
  }

  /** The arm a face runs along, or null for a face of the centre. */
  private static @Nullable Direction arm(BakedQuad quad) {
    int[] vertices = quad.getVertices();
    for (Direction side : Direction.values()) {
      if (side.getAxis() == quad.getDirection().getAxis()) continue;
      boolean along = true;
      for (int i = 0; i < 4 && along; i++) {
        float at = position(vertices, i, side.getAxis());
        along = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? at > ARM_MAX : at < ARM_MIN;
      }
      if (along) return side;
    }
    return null;
  }

  /** The face of an arm moved into the next block and made {@code reach} long, with the texture for its new place. */
  private static BakedQuad extended(BakedQuad quad, Direction arm, float reach) {
    int[] source = quad.getVertices();
    int[] result = source.clone();
    boolean positive = arm.getAxisDirection() == Direction.AxisDirection.POSITIVE;
    Direction.Axis axis = arm.getAxis();
    float middle = (position(source, 0, axis) + position(source, 2, axis)) / 2;
    for (int i = 0; i < 4; i++) {
      float from = position(source, i, axis);
      boolean outer = from > middle == positive;
      // Where the vertex ends up inside the next block.
      float to = positive ? (outer ? reach : 0) : (outer ? 1 - reach : 1);
      int at = i * VERTEX_SIZE;
      result[at + axis.ordinal()] = Float.floatToRawIntBits(to + arm.getAxisDirection().getStep());
      // The neighbouring vertex along the arm shows how the texture runs.
      int other = Math.abs(position(source, i ^ 1, axis) - from) > 0.01f ? i ^ 1 : 3 - i;
      float scale = (to - from) / (position(source, other, axis) - from);
      for (int offset : new int[]{U_OFFSET, V_OFFSET}) {
        float here = Float.intBitsToFloat(source[at + offset]);
        float there = Float.intBitsToFloat(source[other * VERTEX_SIZE + offset]);
        result[at + offset] = Float.floatToRawIntBits(here + (there - here) * scale);
      }
    }
    return new BakedQuad(result, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade(), false);
  }
}
