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
package com.peco2282.bcreborn.transport.pipe.pluggable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.peco2282.bcreborn.api.transport.IPipe;
import com.peco2282.bcreborn.api.transport.pluggable.IPipePluggableRenderer;
import com.peco2282.bcreborn.api.transport.pluggable.PipePluggable;
import com.peco2282.bcreborn.transport.block.render.CroppedBlockRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class FacadePluggableRenderer implements IPipePluggableRenderer {

  public static final FacadePluggableRenderer INSTANCE = new FacadePluggableRenderer();
  private static final float Z_FIGHT_OFFSET = 1.0f / 4096.0f;

  private FacadePluggableRenderer() {
  }

  @Override
  public void renderPluggable(IPipe pipe, Direction side, PipePluggable pipePluggable, int renderPass, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
    if (!(pipePluggable instanceof FacadePluggable facade)) return;

    BlockState state = facade.getState();
    if (state.isAir()) return;

    // The same boxes as the pipe shape (original FACADE_THICKNESS 2/16, hollow hole 4/16..12/16 on every side).
    var level = pipe.getBlockEntity() instanceof BlockEntity entity ? entity.getLevel() : null;
    var pos = pipe.getBlockEntity() instanceof BlockEntity entity ? entity.getBlockPos() : null;
    float offset = Z_FIGHT_OFFSET;
    for (AABB box : facade.getBoxes(side)) {
      // Shrink the in-plane edges a little so neighbouring facades do not z-fight.
      double x0 = side.getAxis() == Direction.Axis.X ? box.minX : Math.max(box.minX, offset);
      double y0 = side.getAxis() == Direction.Axis.Y ? box.minY : Math.max(box.minY, offset);
      double z0 = side.getAxis() == Direction.Axis.Z ? box.minZ : Math.max(box.minZ, offset);
      double x1 = side.getAxis() == Direction.Axis.X ? box.maxX : Math.min(box.maxX, 1 - offset);
      double y1 = side.getAxis() == Direction.Axis.Y ? box.maxY : Math.min(box.maxY, 1 - offset);
      double z1 = side.getAxis() == Direction.Axis.Z ? box.maxZ : Math.min(box.maxZ, 1 - offset);
      CroppedBlockRenderer.render(state, new AABB(x0, y0, z0, x1, y1, z1), level, pos, poseStack, buffer, packedLight, packedOverlay);
    }
  }
}
