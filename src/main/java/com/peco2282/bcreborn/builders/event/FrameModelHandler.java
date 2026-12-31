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
package com.peco2282.bcreborn.builders.event;

import com.peco2282.bcreborn.BCRebornBuilders;
import com.peco2282.bcreborn.builders.BuildersBlock;
import com.peco2282.bcreborn.builders.block.FrameBlock;
import com.peco2282.bcreborn.common.render.TwoWayModel;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Original {@code RenderFrame}: the frames of the quarry are drawn like pipes. In a class of its own because the
 * dedicated server links {@link BCRebornBuildersEvent}, which must not mention client-only types in a lambda.
 */
@Mod.EventBusSubscriber(modid = BCRebornBuilders.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FrameModelHandler {
  private static final float INNER_BRIGHTNESS = 0.8f;

  private FrameModelHandler() {
  }

  @SubscribeEvent
  public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
    for (BlockState state : BuildersBlock.FRAME.get().getStateDefinition().getPossibleStates()) {
      event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state),
        (location, model) -> new TwoWayModel(model, FrameBlock.PROPERTY_MAP, INNER_BRIGHTNESS, true));
    }
  }
}
