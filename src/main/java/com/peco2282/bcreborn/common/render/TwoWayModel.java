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
package com.peco2282.bcreborn.common.render;

import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Draws a pipe-shaped block (a centre with arms) the way the original {@code renderTwoWayBlock()} does: the centre has
 * no face where an arm begins, and every face is also visible from inside the pipe, a little darker.
 */
@OnlyIn(Dist.CLIENT)
public class TwoWayModel extends BakedModelWrapper<BakedModel> {
  /** Ints per vertex in {@code DefaultVertexFormat.BLOCK}, and where the colour, texture and normal are. */
  protected static final int VERTEX_SIZE = 8;
  protected static final int COLOR_OFFSET = 3;
  protected static final int U_OFFSET = 4;
  protected static final int V_OFFSET = 5;
  protected static final int NORMAL_OFFSET = 7;

  private static final float CENTER_MIN = 0.25f;
  private static final float CENTER_MAX = 0.75f;
  /** More than the overlay of a stained pipe is lifted. */
  private static final float TOLERANCE = 0.01f;

  protected final Map<Direction, BooleanProperty> arms;
  private final float innerBrightness;
  private final boolean closedUnlessStraight;

  /**
   * @param arms                 the property that says whether there is an arm on a side
   * @param innerBrightness      how bright the inside is compared with the outside
   * @param closedUnlessStraight the centre is only opened towards the arms if there are exactly two of them
   */
  public TwoWayModel(BakedModel original, Map<Direction, BooleanProperty> arms, float innerBrightness,
                     boolean closedUnlessStraight) {
    super(original);
    this.arms = arms;
    this.innerBrightness = innerBrightness;
    this.closedUnlessStraight = closedUnlessStraight;
  }

  @Override
  public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                  ModelData data, @Nullable RenderType renderType) {
    List<BakedQuad> quads = originalModel.getQuads(state, side, rand, data, renderType);
    if (quads.isEmpty() || state == null) return quads;
    boolean open = !closedUnlessStraight || arms.values().stream().filter(state::getValue).count() == 2;

    List<BakedQuad> result = new ArrayList<>(quads.size() * 2);
    for (BakedQuad quad : quads) {
      if (open && state.getValue(arms.get(quad.getDirection())) && isCenterFace(quad)) continue;
      result.add(quad);
    }
    addQuads(result, data);
    for (int i = 0, outer = result.size(); i < outer; i++) {
      result.add(inside(result.get(i)));
    }
    return result;
  }

  /** Adds faces seen from outside; the ones seen from inside are made from them. */
  protected void addQuads(List<BakedQuad> quads, ModelData data) {
  }

  protected static float position(int[] vertices, int vertex, Direction.Axis axis) {
    return Float.intBitsToFloat(vertices[vertex * VERTEX_SIZE + axis.ordinal()]);
  }

  private static boolean isCenterFace(BakedQuad quad) {
    Direction face = quad.getDirection();
    float plane = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? CENTER_MAX : CENTER_MIN;
    int[] vertices = quad.getVertices();
    for (int i = 0; i < 4; i++) {
      for (Direction.Axis axis : Direction.Axis.values()) {
        float at = position(vertices, i, axis);
        if (axis == face.getAxis() ? Math.abs(at - plane) > TOLERANCE
          : at < CENTER_MIN - TOLERANCE || at > CENTER_MAX + TOLERANCE) {
          return false;
        }
      }
    }
    return true;
  }

  /** The same face seen from the other side. */
  private BakedQuad inside(BakedQuad quad) {
    int[] source = quad.getVertices();
    int[] result = new int[source.length];
    Direction face = quad.getDirection().getOpposite();
    for (int i = 0; i < 4; i++) {
      // In the order vanilla uses for that face, which the ambient occlusion counts on.
      int from = corner(source, FaceInfo.fromFacing(face).getVertexInfo(i));
      System.arraycopy(source, from * VERTEX_SIZE, result, i * VERTEX_SIZE, VERTEX_SIZE);
      int at = i * VERTEX_SIZE;
      result[at + COLOR_OFFSET] = darker(result[at + COLOR_OFFSET]);
      result[at + NORMAL_OFFSET] = (face.getStepX() * 127 & 0xFF) | (face.getStepY() * 127 & 0xFF) << 8
        | (face.getStepZ() * 127 & 0xFF) << 16;
    }
    return new BakedQuad(result, quad.getTintIndex(), face, quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
  }

  private static int corner(int[] vertices, FaceInfo.VertexInfo wanted) {
    int best = 0;
    float bestScore = Float.NEGATIVE_INFINITY;
    for (int i = 0; i < 4; i++) {
      float score = towards(vertices, i, wanted.xFace) + towards(vertices, i, wanted.yFace) + towards(vertices, i, wanted.zFace);
      if (score > bestScore) {
        bestScore = score;
        best = i;
      }
    }
    return best;
  }

  /** How far a vertex lies in the direction with the given index. */
  private static float towards(int[] vertices, int vertex, int direction) {
    Direction side = Direction.from3DDataValue(direction);
    return position(vertices, vertex, side.getAxis()) * side.getAxisDirection().getStep();
  }

  private int darker(int abgr) {
    int result = abgr & 0xFF000000;
    for (int shift = 0; shift < 24; shift += 8) {
      result |= Math.round((abgr >> shift & 0xFF) * innerBrightness) << shift;
    }
    return result;
  }
}
