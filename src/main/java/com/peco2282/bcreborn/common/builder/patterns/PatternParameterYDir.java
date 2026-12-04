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
package com.peco2282.bcreborn.common.builder.patterns;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.peco2282.bcreborn.BCReborn;
import com.peco2282.bcreborn.api.statements.IStatement;
import com.peco2282.bcreborn.api.statements.IStatementContainer;
import com.peco2282.bcreborn.api.statements.IStatementParameter;
import com.peco2282.bcreborn.api.statements.StatementMouseClick;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

public class PatternParameterYDir implements IStatementParameter {
  public static final Codec<PatternParameterYDir> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    Codec.BOOL.fieldOf("up").forGetter(p -> p.up)
  ).apply(instance, PatternParameterYDir::new));
  public boolean up = false;

  public PatternParameterYDir() {
  }

  public PatternParameterYDir(boolean up) {
    this.up = up;
  }

  @Override
  public ResourceLocation getUniqueTag() {
    return BCReborn.getBasedLocation("filler_parameter_y_dir");
  }

  @Override
  @OnlyIn(Dist.CLIENT)
  public TextureAtlasSprite getIcon() {
    return up ? iconUp : iconDown;
  }

  @Override
  public ItemStack getItemStack() {
    return ItemStack.EMPTY;
  }

  @Override
  @OnlyIn(Dist.CLIENT)
  public void registerIcons(Function<ResourceLocation, TextureAtlasSprite> textureGetter) {
    // Original: stairs going up or down.
    iconUp = textureGetter.apply(com.peco2282.bcreborn.BCRebornCore.location("item/filler_parameter/stairs_ascend"));
    iconDown = textureGetter.apply(com.peco2282.bcreborn.BCRebornCore.location("item/filler_parameter/stairs_descend"));
  }

  private static TextureAtlasSprite iconUp;
  private static TextureAtlasSprite iconDown;

  @Override
  public String getDescription() {
    return "direction." + (up ? "up" : "down");
  }

  @Override
  public void onClick(@Nullable IStatementContainer source, @Nullable IStatement stmt, ItemStack stack, StatementMouseClick mouse) {
    up = !up;
  }

  @Override
  public void readFromNBT(CompoundTag compound) {
    up = compound.getBoolean("up");
  }

  @Override
  public void writeToNBT(CompoundTag compound) {
    compound.putBoolean("up", up);
  }

  @Override
  public IStatementParameter rotateLeft() {
    return this;
  }
}
