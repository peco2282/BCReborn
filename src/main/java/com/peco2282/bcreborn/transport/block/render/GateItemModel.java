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

import com.peco2282.bcreborn.transport.gates.GateLayers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.model.BakedModelWrapper;

import java.util.List;

/**
 * The gate item (original {@code GateItemRenderer}): the stack's logic, material and expansions are separate models
 * drawn over each other, so every combination has its own look.
 */
@OnlyIn(Dist.CLIENT)
public class GateItemModel extends BakedModelWrapper<BakedModel> {
  /** @param base the plain gate model; gives the transforms */
  public GateItemModel(BakedModel base) {
    super(base);
  }

  /** The wrapped model would otherwise replace this one with itself before {@link #applyTransform}. */
  @Override
  public BakedModel applyTransform(net.minecraft.world.item.ItemDisplayContext context, com.mojang.blaze3d.vertex.PoseStack poseStack,
                                   boolean leftHand) {
    originalModel.applyTransform(context, poseStack, leftHand);
    return this;
  }

  @Override
  public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
    var models = Minecraft.getInstance().getModelManager();
    return GateLayers.itemModels(stack).stream().map(models::getModel).toList();
  }
}
