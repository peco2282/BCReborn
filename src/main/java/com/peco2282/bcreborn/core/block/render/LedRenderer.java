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
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.peco2282.bcreborn.common.block.BuildCraftBlock;
import com.peco2282.bcreborn.common.internal.ILEDProvider;
import com.peco2282.bcreborn.transport.block.render.BoxQuads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Original {@code RenderLEDTile}: the machine's LED textures ({@code <block>_block/led_red}, {@code led_green}, or the
 * Architect's mode LEDs) drawn over the block, a hair larger than it, lit by the LED level instead of the world light.
 * A rotatable machine shows them on its front only, the others on the four sides.
 */
@OnlyIn(Dist.CLIENT)
public final class LedRenderer {
  /** Original Z_OFFSET: 2049/2048 of a block, so the overlay never z-fights with the block. */
  private static final float GROW = 1.0F / 4096.0F;
  private static final String[] DEFAULT_SUFFIXES = {"led_red", "led_green"};
  private static final String[] ARCHITECT_SUFFIXES = {"led_red", "led_mode_copy", "led_mode_edit"};

  private LedRenderer() {
  }

  public static void render(BlockEntity blockEntity, PoseStack poseStack, MultiBufferSource buffer) {
    if (!(blockEntity instanceof ILEDProvider provider)) return;
    BlockState state = blockEntity.getBlockState();
    ResourceLocation id = com.peco2282.bcreborn.common.utils.RegistryKeys.of(state.getBlock());
    String[] suffixes = "architect".equals(id.getPath()) ? ARCHITECT_SUFFIXES : DEFAULT_SUFFIXES;

    int faces;
    boolean turns = state.getBlock() instanceof BuildCraftBlock block && block.isHorizontalRotatable();
    Direction front = turns ? state.getValue(BuildCraftBlock.HORIZONTAL_FACING) : null;
    if (front != null) {
      faces = BoxQuads.mask(front);
    } else {
      faces = BoxQuads.ALL_FACES & ~BoxQuads.mask(Direction.UP) & ~BoxQuads.mask(Direction.DOWN);
    }

    var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
    VertexConsumer consumer = buffer.getBuffer(RenderType.cutout());
    for (int i = 0; i < suffixes.length; i++) {
      int level = provider.getLEDLevel(i);
      if (level <= 0) continue;
      TextureAtlasSprite sprite = atlas.apply(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "block/" + id.getPath() + "_block/" + suffixes[i]));
      // A machine without LED art (the Builder) is an ILEDProvider too: draw nothing rather than the missing texture.
      if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) continue;
      int light = LightTexture.pack(Math.min(15, level), Math.min(15, level));
      BoxQuads.box(poseStack.last(), consumer, sprite, -GROW, -GROW, -GROW, 1 + GROW, 1 + GROW, 1 + GROW,
        1, 1, 1, 1, light, faces);
    }
  }
}
