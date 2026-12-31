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

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

/**
 * The sprites of the vanilla particle atlas. The particle engine owns that atlas and registers it with the texture
 * manager only; {@code Minecraft.getTextureAtlas} knows the atlases of the model manager and throws for this one.
 */
@OnlyIn(Dist.CLIENT)
public final class ParticleSprites {
  /** TextureAtlas.LOCATION_PARTICLES, which is deprecated as a field. */
  private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/atlas/particles.png");

  private ParticleSprites() {
  }

  /** @return the sprite, or null while the atlas is not loaded */
  @Nullable
  public static TextureAtlasSprite get(String name) {
    return Minecraft.getInstance().getTextureManager().getTexture(ATLAS) instanceof TextureAtlas atlas
      ? atlas.getSprite(ResourceLocation.fromNamespaceAndPath("minecraft", name)) : null;
  }
}
