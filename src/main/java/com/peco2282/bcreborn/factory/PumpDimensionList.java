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
package com.peco2282.bcreborn.factory;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Original {@code PumpDimensionList}: which fluids a pump may take in which dimension, from the
 * {@code pumpDimensionControl} setting. Entries are comma separated, {@code +/dimension/fluid} allows and
 * {@code -/dimension/fluid} forbids, {@code *} matches anything; later entries win, and nothing matching means no.
 *
 * <p>Dimensions are ids ({@code minecraft:the_nether}) or the original numbers ({@code -1} nether, {@code 0}
 * overworld, {@code 1} end). Fluids are ids ({@code minecraft:lava}) or the original names ({@code lava}, matched
 * against the id's path, ignoring case).
 */
public final class PumpDimensionList {
  private static final Logger LOGGER = LogUtils.getLogger();
  /** The original default: everything allowed; the second entry only shows the format. */
  public static final String DEFAULT = "+/*/*,+/-1/lava";

  @Nullable
  private static PumpDimensionList cached;
  @Nullable
  private static String cachedText;

  private record Entry(boolean allow, @Nullable ResourceLocation dimension, @Nullable String fluid) {
    boolean matches(ResourceLocation fluidId, ResourceLocation dimensionId) {
      if (dimension != null && !dimension.equals(dimensionId)) return false;
      if (fluid == null) return true;
      return fluid.contains(":") ? fluid.equals(fluidId.toString()) : fluid.equals(fluidId.getPath());
    }
  }

  private final List<Entry> entries = new ArrayList<>();

  /**
   * @throws IllegalArgumentException for an entry that does not start with {@code +/} or {@code -/}, or lacks the
   *                                  second {@code /} (the original messages)
   */
  public PumpDimensionList(String text) {
    for (String raw : text.trim().split(",")) {
      String entry = raw.trim();
      boolean allow;
      if (entry.startsWith("+/")) {
        allow = true;
      } else if (entry.startsWith("-/")) {
        allow = false;
      } else {
        throw new IllegalArgumentException("Malformed pumpDimensionControl entry: " + entry + " (must start with +/ or -/)");
      }
      String rest = entry.substring(2);
      int slash = rest.indexOf('/');
      if (slash < 0) {
        throw new IllegalArgumentException("Malformed pumpDimensionControl entry: " + rest + " (missing second /)");
      }
      String dim = rest.substring(0, slash);
      String fluid = rest.substring(slash + 1).toLowerCase(Locale.ROOT);
      // Original: each entry goes to the front, so later entries are checked first.
      entries.add(0, new Entry(allow, "*".equals(dim) ? null : dimension(dim), "*".equals(fluid) ? null : fluid));
    }
  }

  private static ResourceLocation dimension(String text) {
    return switch (text) {
      case "-1" -> Level.NETHER.location();
      case "0" -> Level.OVERWORLD.location();
      case "1" -> Level.END.location();
      default -> new ResourceLocation(text.toLowerCase(Locale.ROOT));
    };
  }

  /** Original {@code isFluidAllowed()}: the first matching entry decides; nothing matching means no. */
  public boolean isFluidAllowed(Fluid fluid, ResourceKey<Level> dimension) {
    ResourceLocation fluidId = BuiltInRegistries.FLUID.getKey(fluid);
    for (Entry entry : entries) {
      if (entry.matches(fluidId, dimension.location())) return entry.allow();
    }
    return false;
  }

  /** The list for the current setting, parsed again when it changes; a malformed setting allows everything. */
  public static PumpDimensionList current(String setting) {
    if (cached == null || !setting.equals(cachedText)) {
      try {
        cached = new PumpDimensionList(setting);
      } catch (IllegalArgumentException e) {
        LOGGER.error("{}; pumps use the default \"{}\"", e.getMessage(), DEFAULT);
        cached = new PumpDimensionList(DEFAULT);
      }
      cachedText = setting;
    }
    return cached;
  }
}
