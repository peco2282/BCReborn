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
package com.peco2282.bcreborn.api.robots;

import net.minecraft.world.level.Level;

/**
 * Interface for providing access to the robot registry for a specific world.
 */
public interface IRobotRegistryProvider {
  /**
   * Returns the robot registry for the given world.
   *
   * @param world The world.
   * @return The robot registry.
   */
  @org.jetbrains.annotations.Nullable
  IRobotRegistry getRegistry(Level world);
}
