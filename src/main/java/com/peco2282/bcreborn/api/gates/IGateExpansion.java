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
package com.peco2282.bcreborn.api.gates;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.function.Function;

public interface IGateExpansion {
  ResourceLocation getUniqueIdentifier();

  String getDisplayName();

  GateExpansionController makeController(@org.jetbrains.annotations.Nullable BlockEntity pipeTile);

  void registerBlockOverlay(Function<ResourceLocation, TextureAtlasSprite> textureGetter);

  void registerItemOverlay(Function<ResourceLocation, TextureAtlasSprite> textureGetter);

  TextureAtlasSprite getOverlayBlock();

  TextureAtlasSprite getOverlayItem();
}
