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
package com.peco2282.bcreborn.transport.item.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.transport.block.render.BoxQuads;
import com.peco2282.bcreborn.transport.block.render.CroppedBlockRenderer;
import com.peco2282.bcreborn.transport.item.FacadeItem;
import com.peco2282.bcreborn.transport.pipe.pluggable.FacadePluggable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Original {@code FacadeItemRenderer}: the panel as it sits on the east side of a pipe, with a piece of structure pipe
 * behind it. A phased facade shows its states in turn, one per second.
 */
@OnlyIn(Dist.CLIENT)
public class FacadeItemRenderer extends BlockEntityWithoutLevelRenderer {
  public static final FacadeItemRenderer INSTANCE = new FacadeItemRenderer();
  private static final ResourceLocation STRUCTURE_PIPE = BCRebornTransport.location("block/pipes/pipe_structure_cobblestone");
  private static final ResourceLocation TRANSPARENT = BCRebornTransport.location("block/pipes/transparent_facade");
  private static final float INNER = (float) (1 - FacadePluggable.THICKNESS);

  private FacadeItemRenderer() {
    super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
  }

  @Override
  public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
    FacadeItem.FacadeState[] states = FacadeItem.getStates(stack);
    if (states.length == 0) return;
    var active = states[(int) (System.currentTimeMillis() / 1000 % 12) % states.length];
    var state = active.state();
    if (state == null) {
      box(TRANSPARENT, INNER, 0, 1, 1, poseStack, buffer, packedLight);
      return;
    }
    for (AABB box : new FacadePluggable(state, active.hollow()).getBoxes(Direction.EAST)) {
      CroppedBlockRenderer.render(state, box, null, null, poseStack, buffer, packedLight, packedOverlay);
    }
    if (!active.hollow() && state.canOcclude()) {
      box(STRUCTURE_PIPE, 0.5f, 0.25f, INNER, 0.75f, poseStack, buffer, packedLight);
    }
  }

  /** A box from x0 to x1 that spans lo to hi on the two other axes. */
  private static void box(ResourceLocation texture, float x0, float lo, float x1, float hi, PoseStack poseStack, MultiBufferSource buffer, int light) {
    TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
    BoxQuads.box(poseStack.last(), buffer.getBuffer(RenderType.cutout()), sprite, x0, lo, lo, x1, hi, hi,
      1.0f, 1.0f, 1.0f, 1.0f, light, BoxQuads.ALL_FACES);
  }
}
