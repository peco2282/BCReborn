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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.DyeColor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.peco2282.bcreborn.api.transport.pluggable.IPipePluggableRenderer;
import com.peco2282.bcreborn.api.transport.pluggable.PipePluggable;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.TravelingItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class ItemPipeRenderer implements BlockEntityRenderer<PipeBlockEntity> {

  /** Original {@code EnumColor.LIGHT_HEX}, by dye id. */
  private static final int[] BOX_COLORS = {
    0xE4E4E4, 0xEA7835, 0xD943C6, 0x66AAFF,
    0xFFD91C, 0x39D52E, 0xD97199, 0x7A7A7A,
    0xA0A7A7, 0x299799, 0x7E34BF, 0x253193,
    0x89502D, 0x007F0E, 0xBE2B27, 0x181414
  };
  private static final int MAX_ITEMS_TO_RENDER = 10;
  // PipeTransportItemsRenderer used 0.7 and explicitly disabled bobbing/spreading.
  private static final float ITEM_SCALE = 0.7f;
  private static final ResourceLocation ITEM_BOX = BCRebornTransport.location("block/pipes/item_box");

  private final ItemRenderer itemRenderer;

  public ItemPipeRenderer(BlockEntityRendererProvider.Context context) {
    this.itemRenderer = context.getItemRenderer();
  }

  @Override
  public void render(PipeBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                     MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
    renderPluggables(blockEntity, poseStack, bufferSource, packedLight, packedOverlay);
    PipeWireRenderer.render(blockEntity, poseStack, bufferSource, packedLight, packedOverlay);

    List<TravelingItem> items = blockEntity.getTravelingItems();
    if (items.isEmpty()) return;

    int count = Math.min(items.size(), MAX_ITEMS_TO_RENDER);
    for (int i = 0; i < count; i++) {
      TravelingItem travelingItem = items.get(i);
      renderTravelingItem(travelingItem, partialTick, poseStack, bufferSource, packedLight, packedOverlay);
    }
  }

  private void renderTravelingItem(TravelingItem travelingItem, float partialTick,
                                   PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
    ItemStack stack = travelingItem.getStack();
    if (stack.isEmpty()) return;

    // prevProgress と progress の間で partialTick を使用して線形補間
    float progress = travelingItem.getPrevProgress() + (travelingItem.getProgress() - travelingItem.getPrevProgress()) * partialTick;
    if (travelingItem.getProgress() < travelingItem.getPrevProgress()) {
      // 次のパイプへ移動した直後や、折り返した直後などで progress がリセットされた場合
      progress = travelingItem.getProgress();
    }

    // アイテムの3D座標を計算（パイプ中心 = 0.5, 0.5, 0.5）
    float x = 0.5f;
    float y = 0.5f;
    float z = 0.5f;

    Direction entryDir = travelingItem.getEntryDirection();
    Direction nextDir = travelingItem.getNextDirection();

    if (progress < 0.5f) {
      // エントリー方向から中心へ向かっている
      // entryDir は入ってきた面。端（progress=0）から中心（progress=0.5）へ。
      float t = progress * 2.0f; // 0.0 -> 1.0 (端から中心へ)
      x = 0.5f + entryDir.getStepX() * 0.5f * (1.0f - t);
      y = 0.5f + entryDir.getStepY() * 0.5f * (1.0f - t);
      z = 0.5f + entryDir.getStepZ() * 0.5f * (1.0f - t);
    } else if (nextDir != null) {
      // 中心からnextDirection方向の端へ向かっている
      float t = (progress - 0.5f) * 2.0f; // 0.0 -> 1.0 (中心から端へ)
      x = 0.5f + nextDir.getStepX() * 0.5f * t;
      y = 0.5f + nextDir.getStepY() * 0.5f * t;
      z = 0.5f + nextDir.getStepZ() * 0.5f * t;
    }
    // nextDirがnullの場合は中心に留まる

    poseStack.pushPose();
    poseStack.translate(x, y, z);
    poseStack.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);

    itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND, packedLight, packedOverlay,
      poseStack, bufferSource, null, 0);

    // Original PipeTransportItemsRenderer: a painted item travels inside a box of its colour.
    DyeColor color = travelingItem.getColor();
    if (color != null) {
      int rgb = BOX_COLORS[color.getId()];
      TextureAtlasSprite box = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ITEM_BOX);
      // BoxQuads lays the texture out by position inside 0..1, so a whole unit box is drawn and scaled down; a smaller
      // box would only show the transparent middle of the texture.
      poseStack.translate(-0.25f, -0.25f, -0.25f);
      poseStack.scale(0.5f, 0.5f, 0.5f);
      BoxQuads.box(poseStack.last(), bufferSource.getBuffer(RenderType.cutout()), box,
        0.0f, 0.0f, 0.0f, 1.0f, 1.0f, 1.0f,
        (rgb >> 16 & 0xFF) / 255.0f, (rgb >> 8 & 0xFF) / 255.0f, (rgb & 0xFF) / 255.0f, 1.0f, packedLight, BoxQuads.ALL_FACES);
    }

    poseStack.popPose();
  }

  private void renderPluggables(PipeBlockEntity pipe, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
    for (Direction side : Direction.values()) {
      PipePluggable pluggable = pipe.sideProperties.pluggables[side.ordinal()];
      if (pluggable != null) {
        IPipePluggableRenderer renderer = pluggable.getRenderer();
        renderer.renderPluggable(pipe.getPipe(), side, pluggable, 0, poseStack, buffer, packedLight, packedOverlay);
      }
    }
  }
}
