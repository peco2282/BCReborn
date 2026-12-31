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

import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Original {@code PipePowerWood.getIconIndex()} (Wood and Emerald): the arms towards a power source are solid. There
 * can be several, so they reach the model as {@link PipeBlockEntity#POWER_SOURCES} and not in the block state.
 */
@OnlyIn(Dist.CLIENT)
public class PowerSourcePipeModel extends BakedModelWrapper<BakedModel> {
  private final ResourceLocation solid;

  public PowerSourcePipeModel(BakedModel original, ResourceLocation solid) {
    super(original);
    this.solid = solid;
  }

  @Override
  public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                  ModelData data, @Nullable RenderType renderType) {
    List<BakedQuad> quads = originalModel.getQuads(state, side, rand, data, renderType);
    Integer sources = data.get(PipeBlockEntity.POWER_SOURCES);
    if (quads.isEmpty() || sources == null || sources == 0) return quads;
    TextureAtlasSprite target = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(solid);
    List<BakedQuad> result = new ArrayList<>(quads.size());
    for (BakedQuad quad : quads) {
      Direction arm = PipeModel.arm(quad);
      result.add(arm != null && (sources & 1 << arm.get3DDataValue()) != 0 ? ColoredPipeModel.retexture(quad, target) : quad);
    }
    return result;
  }
}
