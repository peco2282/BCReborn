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
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Original {@code TileEntityPickupFX}: an item an Obsidian pipe sucks in flies into the pipe over three ticks, like
 * a player picking it up (vanilla ItemPickupParticle, with the pipe instead of an entity as the target).
 */
@OnlyIn(Dist.CLIENT)
public class PipePickupParticle extends Particle {
  private static final int LIFETIME = 3;
  private final Entity item;
  private final Vec3 target;
  private final EntityRenderDispatcher dispatcher;
  private int life;

  public PipePickupParticle(ClientLevel level, Entity item, Vec3 target) {
    super(level, item.getX(), item.getY(), item.getZ(), item.getDeltaMovement().x, item.getDeltaMovement().y, item.getDeltaMovement().z);
    this.item = item instanceof ItemEntity itemEntity ? itemEntity.copy() : item;
    this.target = target;
    this.dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
  }

  /** Called from the pickup packet: the item at {@code entityId} flies into the pipe at {@code pipe}. */
  public static void spawn(int entityId, BlockPos pipe) {
    ClientLevel level = Minecraft.getInstance().level;
    if (level == null) return;
    Entity item = level.getEntity(entityId);
    if (item == null) return;
    // Original: to the pipe's centre, at the height an item travels in a pipe (its floor).
    Minecraft.getInstance().particleEngine.add(new PipePickupParticle(level, item,
      new Vec3(pipe.getX() + 0.5, pipe.getY() + 0.25, pipe.getZ() + 0.5)));
  }

  @Override
  public ParticleRenderType getRenderType() {
    return ParticleRenderType.CUSTOM;
  }

  @Override
  public void render(VertexConsumer consumer, Camera camera, float partialTicks) {
    float progress = (this.life + partialTicks) / LIFETIME;
    progress *= progress;
    double x = Mth.lerp(progress, item.getX(), target.x);
    double y = Mth.lerp(progress, item.getY(), target.y);
    double z = Mth.lerp(progress, item.getZ(), target.z);
    MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
    Vec3 cam = camera.getPosition();
    dispatcher.render(item, x - cam.x, y - cam.y, z - cam.z, item.getYRot(), partialTicks, new PoseStack(), buffers,
      dispatcher.getPackedLightCoords(item, partialTicks));
    buffers.endBatch();
  }

  @Override
  public void tick() {
    if (++this.life >= LIFETIME) {
      this.remove();
    }
  }
}
