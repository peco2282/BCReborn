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
package com.peco2282.bcreborn.transport.event;

import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.behaviour.impl.IronPipeLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Original {@code BlockGenericPipe.getSelectedBoundingBoxFromPool()}: only the part of the pipe that was aimed at (a
 * pluggable, an arm or the centre) is outlined, which shows what a click or a pick will act on.
 */
@Mod.EventBusSubscriber(modid = BCRebornTransport.MODID, value = Dist.CLIENT)
public final class PipeHighlightHandler {
  private static final double PLUGGABLE_MARGIN = 0.001;
  private static final double PIPE_MARGIN = 0.08;

  private PipeHighlightHandler() {
  }

  @SubscribeEvent
  public static void onHighlight(RenderHighlightEvent.Block event) {
    var level = Minecraft.getInstance().level;
    BlockPos pos = event.getTarget().getBlockPos();
    if (level == null || !(level.getBlockEntity(pos) instanceof PipeBlockEntity pipe)) return;
    Direction side = PipeBlock.hitPluggable(pipe, pos, event.getTarget().getLocation());
    var pluggable = side == null ? null : pipe.getPipePluggable(side);
    AABB box;
    if (pluggable != null) {
      box = pluggable.getBoundingBox(side).inflate(PLUGGABLE_MARGIN);
    } else {
      Direction arm = IronPipeLogic.resolveHitArm(pos, event.getTarget());
      if (arm != null && !PipeBlock.isConnected(pipe.getBlockState(), arm)) arm = null;
      box = PipeBlock.partShape(arm).bounds().inflate(PIPE_MARGIN);
    }
    Vec3 camera = event.getCamera().getPosition();
    LevelRenderer.renderLineBox(event.getPoseStack(), event.getMultiBufferSource().getBuffer(RenderType.lines()),
      box.move(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z), 0.0F, 0.0F, 0.0F, 0.4F);
    event.setCanceled(true);
  }
}
