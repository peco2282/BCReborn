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
package com.peco2282.bcreborn.builders.statements;

import com.peco2282.bcreborn.BCRebornBuilders;
import com.peco2282.bcreborn.api.statements.IActionExternal;
import com.peco2282.bcreborn.api.statements.IStatement;
import com.peco2282.bcreborn.api.statements.IStatementContainer;
import com.peco2282.bcreborn.api.statements.IStatementParameter;
import com.peco2282.bcreborn.builders.block.entity.FillerBlockEntity;
import com.peco2282.bcreborn.common.builder.patterns.FillerPattern;
import com.peco2282.bcreborn.common.utils.StringUtils;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.function.Function;

public record ActionFiller(FillerPattern pattern) implements IActionExternal {

  @Override
  public String getDescription() {
    return "Pattern: " + StringUtils.localize(pattern.getDescription());
  }

  @Override
  public ResourceLocation getUniqueTag() {
    // The pattern id's path only: a whole "namespace:path" in a path is not a valid ResourceLocation.
    return BCRebornBuilders.location("filler." + pattern.getUniqueTag().getPath());
  }

  @Override
  @OnlyIn(Dist.CLIENT)
  public TextureAtlasSprite getIcon() {
    return pattern.getIcon();
  }

  @Override
  @OnlyIn(Dist.CLIENT)
  public void registerIcons(Function<ResourceLocation, TextureAtlasSprite> textureGetter) {
    pattern.registerIcons(textureGetter);
  }

  @Override
  public int minParameters() {
    return pattern.minParameters();
  }

  @Override
  public int maxParameters() {
    return pattern.maxParameters();
  }

  @org.jetbrains.annotations.Nullable
  @Override
  public IStatementParameter createParameter(int index) {
    return pattern.createParameter(index);
  }

  @Override
  public IStatement rotateLeft() {
    return this;
  }

  @Override
  public void actionActivate(BlockEntity target, Direction side,
                             IStatementContainer source, IStatementParameter[] parameters) {
    // Original: the gate switches the filler to this action's pattern and parameters (it was commented out).
    if (target instanceof FillerBlockEntity filler) {
      filler.setPatternFromGate(pattern, parameters);
    }
  }
}
