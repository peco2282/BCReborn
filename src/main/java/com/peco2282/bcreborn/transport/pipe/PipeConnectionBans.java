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
package com.peco2282.bcreborn.transport.pipe;

import java.util.EnumSet;
import java.util.Set;

/**
 * Original {@code PipeConnectionBans}: which kinds of pipe never join. Kept as one table, per transport type,
 * and checked from both sides by {@code PipeBlock.canConnectTo}.
 * <ul>
 *   <li>Item: Stone, Cobblestone and Quartz do not join each other (but join their own kind); Wood, Emerald, Emzuli
 *       join none of the three, nor their own kind; Obsidian does not join Obsidian.</li>
 *   <li>Fluid: Stone, Cobblestone and Quartz do not join each other; Wood and Emerald join neither each other nor
 *       their own kind.</li>
 *   <li>Energy: Wood and Emerald join neither each other nor their own kind.</li>
 * </ul>
 */
public final class PipeConnectionBans {
  private static final Set<PipeMaterial> STONE_FAMILY = EnumSet.of(PipeMaterial.STONE, PipeMaterial.COBBLESTONE, PipeMaterial.QUARTZ);
  private static final Set<PipeMaterial> ITEM_WOOD_FAMILY = EnumSet.of(PipeMaterial.WOOD, PipeMaterial.EMERALD, PipeMaterial.EMZULI);
  private static final Set<PipeMaterial> WOOD_AND_EMERALD = EnumSet.of(PipeMaterial.WOOD, PipeMaterial.EMERALD);

  private PipeConnectionBans() {
  }

  public static boolean canConnect(PipeType type, PipeMaterial a, PipeMaterial b) {
    return switch (type) {
      case ITEM -> !(a != b && STONE_FAMILY.contains(a) && STONE_FAMILY.contains(b))
        && !(ITEM_WOOD_FAMILY.contains(a) && ITEM_WOOD_FAMILY.contains(b))
        && !(a == PipeMaterial.OBSIDIAN && b == PipeMaterial.OBSIDIAN);
      case FLUID -> !(a != b && STONE_FAMILY.contains(a) && STONE_FAMILY.contains(b))
        && !(WOOD_AND_EMERALD.contains(a) && WOOD_AND_EMERALD.contains(b));
      case ENERGY -> !(WOOD_AND_EMERALD.contains(a) && WOOD_AND_EMERALD.contains(b));
      default -> true;
    };
  }
}
