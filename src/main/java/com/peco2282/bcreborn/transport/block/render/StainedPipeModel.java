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

import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeGlassColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws a stained pipe (original {@code PipeRendererWorld}: the {@code PipeStainedOverlay} icon tinted with the
 * glass colour over the pipe). The colour reaches the model as {@link PipeBlockEntity#GLASS_COLOR} model data; every
 * quad of the pipe gets a copy on the overlay texture, coloured in the vertices and moved a little
 * into the pipe: the glass shows through the holes of the pipe, not over it. The structure pipe itself takes the
 * colour, too.
 */
@OnlyIn(Dist.CLIENT)
public class StainedPipeModel extends BakedModelWrapper<BakedModel> {
  public static final ResourceLocation OVERLAY = BCRebornTransport.location("block/pipes/pipe_stained_overlay");

  /** Ints per vertex in {@code DefaultVertexFormat.BLOCK}, and where the position, colour and texture are. */
  private static final int VERTEX_SIZE = 8;
  private static final int COLOR_OFFSET = 3;
  private static final int U_OFFSET = 4;
  private static final int V_OFFSET = 5;
  private static final float DEPTH = 0.001f;

  /** Original: a white structure pipe is a little darker than its glass. */
  private static final int WHITE_STRUCTURE = 0xDFDFDF;

  private final boolean structure;

  public StainedPipeModel(BakedModel original, boolean structure) {
    super(original);
    this.structure = structure;
  }

  /** The overlay texture is see-through, which the pipe's cutout layer cannot draw: a stained pipe adds a layer. */
  @Override
  public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
    ChunkRenderTypeSet base = originalModel.getRenderTypes(state, rand, data);
    if (data.get(PipeBlockEntity.GLASS_COLOR) == null) return base;
    return ChunkRenderTypeSet.union(base, ChunkRenderTypeSet.of(RenderType.translucent()));
  }

  @Override
  public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                           ModelData data, @Nullable RenderType renderType) {
    DyeColor color = data.get(PipeBlockEntity.GLASS_COLOR);
    if (color == null) return originalModel.getQuads(state, side, rand, data, renderType);

    // The translucent layer holds only the overlay, made from the pipe's own quads; without a layer (block
    // breaking and the like) both are drawn together.
    boolean glassLayer = renderType == RenderType.translucent();
    List<BakedQuad> quads = originalModel.getQuads(state, side, rand, data, glassLayer ? RenderType.cutout() : renderType);
    if (quads.isEmpty()) return quads;
    if (structure && !glassLayer) {
      int pipeColor = abgr(color == DyeColor.WHITE ? WHITE_STRUCTURE : PipeGlassColor.rgb(color));
      quads = quads.stream().map(quad -> colored(quad, pipeColor)).toList();
    }
    if (renderType != null && !glassLayer) return quads;
    TextureAtlasSprite overlay = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(OVERLAY);
    int abgr = abgr(PipeGlassColor.rgb(color));

    List<BakedQuad> result = new ArrayList<>(quads.size() * 2);
    if (!glassLayer) result.addAll(quads);
    for (BakedQuad quad : quads) {
      result.add(overlay(quad, overlay, abgr));
    }
    return result;
  }

  /** A colour as the vertex format stores it (bytes R, G, B, A in memory). */
  private static int abgr(int rgb) {
    return 0xFF000000 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16 & 0xFF);
  }

  private static BakedQuad colored(BakedQuad quad, int abgr) {
    int[] vertices = quad.getVertices().clone();
    for (int i = COLOR_OFFSET; i < vertices.length; i += VERTEX_SIZE) vertices[i] = abgr;
    return new BakedQuad(vertices, -1, quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
  }

  private static BakedQuad overlay(BakedQuad quad, TextureAtlasSprite target, int abgr) {
    TextureAtlasSprite source = quad.getSprite();
    Direction face = quad.getDirection();
    int[] vertices = quad.getVertices().clone();
    for (int i = 0; i + VERTEX_SIZE <= vertices.length; i += VERTEX_SIZE) {
      vertices[i] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[i]) - face.getStepX() * DEPTH);
      vertices[i + 1] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[i + 1]) - face.getStepY() * DEPTH);
      vertices[i + 2] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[i + 2]) - face.getStepZ() * DEPTH);
      vertices[i + COLOR_OFFSET] = abgr;
      float u = Float.intBitsToFloat(vertices[i + U_OFFSET]);
      float v = Float.intBitsToFloat(vertices[i + V_OFFSET]);
      vertices[i + U_OFFSET] = Float.floatToRawIntBits(target.getU(source.getUOffset(u)));
      vertices[i + V_OFFSET] = Float.floatToRawIntBits(target.getV(source.getVOffset(v)));
    }
    // No tint index: the colour is in the vertices.
    return new BakedQuad(vertices, -1, face, target, quad.isShade(), quad.hasAmbientOcclusion());
  }
}
