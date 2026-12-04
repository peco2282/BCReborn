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
package com.peco2282.bcreborn.common.config;

import java.util.function.Supplier;

/**
 * Reads a config value, or a default while the config is not loaded yet (data generation, very early mod loading),
 * where {@code ForgeConfigSpec.ConfigValue.get()} would throw.
 */
public final class ConfigValues {
  private ConfigValues() {
  }

  public static <T> T orDefault(Supplier<T> value, T fallback) {
    try {
      T result = value.get();
      return result == null ? fallback : result;
    } catch (IllegalStateException | NullPointerException e) {
      return fallback;
    }
  }
}
