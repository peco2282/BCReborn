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
package com.peco2282.bcreborn.core.block.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.peco2282.bcreborn.api.transport.IPipeBlockEntity;
import com.peco2282.bcreborn.transport.block.render.BoxQuads;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Original {@code BlockHatched} (Quarry and Mining Well): the hatch ({@code <block>_block/item_hatch}) on every side an
 * item pipe is connected to.
 */
@OnlyIn(Dist.CLIENT)
public final class HatchRenderer {
  /** Closer to the block than the LEDs of {@link LedRenderer}, which are drawn over the hatch. */
  private static final float GROW = 1.0F / 8192.0F;

  private HatchRenderer() {
  }

  public static void render(BlockEntity blockEntity, PoseStack poseStack, MultiBufferSource buffer) {
    Level level = blockEntity.getLevel();
    if (level == null) return;
    BlockPos pos = blockEntity.getBlockPos();
    TextureAtlasSprite sprite = null;
    for (Direction side : Direction.values()) {
      if (!hasHatch(level, pos, side)) continue;
      if (sprite == null) {
        ResourceLocation id = com.peco2282.bcreborn.common.utils.RegistryKeys.of(blockEntity.getBlockState().getBlock());
        sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
          .apply(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "block/" + id.getPath() + "_block/item_hatch"));
      }
      BoxQuads.box(poseStack.last(), buffer.getBuffer(RenderType.cutout()), sprite,
        -GROW, -GROW, -GROW, 1 + GROW, 1 + GROW, 1 + GROW,
        1, 1, 1, 1, LevelRenderer.getLightColor(level, pos.relative(side)), BoxQuads.mask(side));
    }
  }

  /** Original {@code Utils.isPipeConnected(access, x, y, z, dir, PipeType.ITEM)}. */
  private static boolean hasHatch(Level level, BlockPos pos, Direction side) {
    return level.getBlockEntity(pos.relative(side)) instanceof IPipeBlockEntity pipe
      && pipe.getPipeType() == PipeType.ITEM && pipe.isPipeConnected(side.getOpposite());
  }
}
