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
package com.peco2282.bcreborn.energy.block;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Original {@code EntityDropParticleFX}: a drop of oil or fuel that hangs under the block for a moment, falls and
 * splashes, in the fluid's colour (the vanilla drip hang / fall / land sprites).
 */
@OnlyIn(Dist.CLIENT)
public class FluidDripParticle extends TextureSheetParticle {
  /**
   * The particle atlas (TextureAtlas.LOCATION_PARTICLES, deprecated as a field). The particle engine owns it and
   * registers it with the texture manager; the model manager does not hold it, so
   * {@code Minecraft.getTextureAtlas} cannot be used for it.
   */
  private static final ResourceLocation PARTICLE_ATLAS =
    ResourceLocation.fromNamespaceAndPath("minecraft", "textures/atlas/particles.png");

  /** Original bobTimer: how long the drop hangs before it falls. */
  private int bobTimer = 40;

  public FluidDripParticle(ClientLevel level, double x, double y, double z, float red, float green, float blue) {
    super(level, x, y, z, 0, 0, 0);
    this.xd = this.yd = this.zd = 0;
    this.rCol = red;
    this.gCol = green;
    this.bCol = blue;
    this.setSize(0.01F, 0.01F);
    this.gravity = 0.06F;
    this.lifetime = (int) (64.0D / (Math.random() * 0.8D + 0.2D));
    sprite("drip_hang");
  }

  private void sprite(String name) {
    if (Minecraft.getInstance().getTextureManager().getTexture(PARTICLE_ATLAS) instanceof TextureAtlas atlas) {
      setSprite(atlas.getSprite(ResourceLocation.fromNamespaceAndPath("minecraft", name)));
    } else {
      remove();
    }
  }

  @Override
  public ParticleRenderType getRenderType() {
    return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
  }

  @Override
  public void tick() {
    this.xo = this.x;
    this.yo = this.y;
    this.zo = this.z;
    this.yd -= this.gravity;
    if (this.bobTimer-- > 0) {
      this.xd *= 0.02D;
      this.yd *= 0.02D;
      this.zd *= 0.02D;
      sprite("drip_hang");
    } else {
      sprite("drip_fall");
    }
    this.move(this.xd, this.yd, this.zd);
    this.xd *= 0.98D;
    this.yd *= 0.98D;
    this.zd *= 0.98D;
    if (this.lifetime-- <= 0) {
      this.remove();
    }
    if (this.onGround) {
      sprite("drip_land");
      this.xd *= 0.7D;
      this.zd *= 0.7D;
    }
  }
}
