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
package com.peco2282.bcreborn.transport.recipes;

import com.google.gson.JsonObject;
import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.transport.TransportConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

/**
 * A recipe condition on a transport config switch, for the original recipes that a config key turns on
 * ({@code slimeballWaterproofRecipe}). The config is a common one, so it is loaded before the recipes.
 */
public record TransportConfigCondition(String key) implements ICondition {
  public static final String SLIMEBALL_SEALANT = "slimeballWaterproofRecipe";
  public static final ResourceLocation ID = BCRebornTransport.location("config");

  @Override
  public ResourceLocation getID() {
    return ID;
  }

  @Override
  public boolean test(IContext context) {
    return SLIMEBALL_SEALANT.equals(key) && TransportConfig.isSlimeballWaterproofRecipe();
  }

  public static final IConditionSerializer<TransportConfigCondition> SERIALIZER = new IConditionSerializer<>() {
    @Override
    public void write(JsonObject json, TransportConfigCondition value) {
      json.addProperty("key", value.key());
    }

    @Override
    public TransportConfigCondition read(JsonObject json) {
      return new TransportConfigCondition(GsonHelper.getAsString(json, "key"));
    }

    @Override
    public ResourceLocation getID() {
      return ID;
    }
  };
}
