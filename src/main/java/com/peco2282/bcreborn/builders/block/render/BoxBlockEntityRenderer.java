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
package com.peco2282.bcreborn.builders.block.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.peco2282.bcreborn.BCRebornBuilders;
import com.peco2282.bcreborn.builders.block.entity.ArchitectBlockEntity;
import com.peco2282.bcreborn.builders.block.entity.BuilderBlockEntity;
import com.peco2282.bcreborn.builders.block.entity.ConstructionMarkerBlockEntity;
import com.peco2282.bcreborn.builders.block.entity.FillerBlockEntity;
import com.peco2282.bcreborn.common.block.BuildCraftBlock;
import com.peco2282.bcreborn.transport.block.render.BoxQuads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import com.peco2282.bcreborn.common.Box;
import com.peco2282.bcreborn.common.LaserData;
import com.peco2282.bcreborn.common.builder.IBuildingItemsProvider;
import com.peco2282.bcreborn.common.internal.IBoxProvider;
import com.peco2282.bcreborn.core.block.render.LaserRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

public class BoxBlockEntityRenderer<T extends BlockEntity & IBoxProvider> implements BlockEntityRenderer<T> {
  /** Keeps an overlay in front of the block's own face (original {@code Z_OFFSET}). */
  private static final float OVERLAY_GROW = 1.0F / 1024.0F;

  public BoxBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
  }

  @Override
  public void render(T blockEntity, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int combinedLight, int combinedOverlay) {
    // Original RenderLEDTile (Filler, Architect).
    com.peco2282.bcreborn.core.block.render.LedRenderer.render(blockEntity, poseStack, buffer);
    // Original RenderBuilder / RenderFiller: building items in flight (Filler, construction marker).
    if (blockEntity instanceof IBuildingItemsProvider provider && blockEntity.getLevel() != null) {
      BuildingItemRenderer.render(provider, blockEntity.getBlockPos(), blockEntity.getLevel(), poseStack, buffer);
    }
    renderOverlay(blockEntity, poseStack, buffer, combinedLight);
    // Original RenderArchitect: a wave to every linked sub-blueprint.
    if (blockEntity instanceof ArchitectBlockEntity architect && !architect.subLasers.isEmpty()) {
      poseStack.pushPose();
      poseStack.translate(-blockEntity.getBlockPos().getX(), -blockEntity.getBlockPos().getY(), -blockEntity.getBlockPos().getZ());
      for (LaserData laser : architect.subLasers) {
        laser.update();
        LaserRenderer.renderLaserWave(poseStack, buffer, laser);
      }
      poseStack.popPose();
    }
    if (blockEntity instanceof ConstructionMarkerBlockEntity marker) {
      renderMarker(marker, partialTicks, poseStack, buffer, combinedLight, combinedOverlay);
    }
    // Original RenderBuilder: the stripes lasers along a builder's path.
    if (blockEntity instanceof com.peco2282.bcreborn.builders.block.entity.BuilderBlockEntity builder
      && !builder.getPathLasers().isEmpty()) {
      poseStack.pushPose();
      poseStack.translate(-blockEntity.getBlockPos().getX(), -blockEntity.getBlockPos().getY(), -blockEntity.getBlockPos().getZ());
      for (LaserData laser : builder.getPathLasers()) {
        laser.update();
        LaserRenderer.renderLaser(poseStack, buffer, laser, LightTexture.FULL_BRIGHT);
      }
      poseStack.popPose();
    }
    Box box = blockEntity.getBox();
    if (!box.isInitialized()) {
      return;
    }
    // Original RenderBox: a box that came with the chunk has no lasers yet.
    if (box.lasersData == null) box.createLaserData();

    poseStack.pushPose();
    // Translate from world coordinates to local coordinates
    poseStack.translate(-blockEntity.getBlockPos().getX(), -blockEntity.getBlockPos().getY(), -blockEntity.getBlockPos().getZ());

    // Full brightness: the light inside an opaque machine is 0, so the box would be black.
    for (LaserData laser : box.lasersData) {
      if (laser == null) continue;
      laser.update();
      LaserRenderer.renderLaser(poseStack, buffer, laser, LightTexture.FULL_BRIGHT);
    }

    poseStack.popPose();
  }

  /** Original RenderFiller (the pattern on the front) and RenderBuilderTile (the top, lit while items are in flight). */
  private static void renderOverlay(BlockEntity blockEntity, PoseStack poseStack, MultiBufferSource buffer, int combinedLight) {
    ResourceLocation texture;
    Direction face;
    int light;
    if (blockEntity instanceof FillerBlockEntity filler) {
      BlockState state = filler.getBlockState();
      var pattern = filler.getPattern();
      if (pattern == null || !state.hasProperty(BuildCraftBlock.HORIZONTAL_FACING)) return;
      face = state.getValue(BuildCraftBlock.HORIZONTAL_FACING);
      texture = BCRebornBuilders.location("block/filler_block_icons/" + pattern.getUniqueTag().getPath());
      light = blockEntity.getLevel() == null ? combinedLight
        : LevelRenderer.getLightColor(blockEntity.getLevel(), blockEntity.getBlockPos().relative(face));
    } else if (blockEntity instanceof BuilderBlockEntity builder) {
      face = Direction.UP;
      texture = BCRebornBuilders.location("block/builder_block/top_on");
      light = builder.getBuilders().isEmpty() ? 0 : LightTexture.FULL_BRIGHT;
    } else {
      return;
    }
    TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
    if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) return;
    BoxQuads.box(poseStack.last(), buffer.getBuffer(RenderType.cutout()), sprite,
      -OVERLAY_GROW, -OVERLAY_GROW, -OVERLAY_GROW, 1 + OVERLAY_GROW, 1 + OVERLAY_GROW, 1 + OVERLAY_GROW,
      1, 1, 1, 1, light, BoxQuads.mask(face));
  }

  /** Original RenderConstructionMarker: the building direction and the blueprint, floating without bobbing. */
  private static void renderMarker(ConstructionMarkerBlockEntity marker, float partialTicks, PoseStack poseStack,
                                   MultiBufferSource buffer, int combinedLight, int combinedOverlay) {
    if (marker.laser != null) {
      poseStack.pushPose();
      poseStack.translate(-marker.getBlockPos().getX(), -marker.getBlockPos().getY(), -marker.getBlockPos().getZ());
      marker.laser.update();
      LaserRenderer.renderLaser(poseStack, buffer, marker.laser, combinedLight);
      poseStack.popPose();
    }
    if (marker.hasBlueprint()) {
      poseStack.pushPose();
      poseStack.translate(0.5F, 0.45F, 0.5F);
      // A dropped flat item turned to the player in 1.7.10 (fancy graphics off) or stood still for an item of age 0.
      poseStack.scale(1.5F, 1.5F, 1.5F);
      Minecraft.getInstance().getItemRenderer().renderStatic(marker.getBlueprint(), ItemDisplayContext.GROUND,
        combinedLight, combinedOverlay, poseStack, buffer, marker.getLevel(), 0);
      poseStack.popPose();
    }
  }

  @Override
  public boolean shouldRenderOffScreen(T blockEntity) {
    return true;
  }
}
