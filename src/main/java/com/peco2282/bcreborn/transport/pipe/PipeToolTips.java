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

import com.peco2282.bcreborn.common.GeneralConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * Original {@code PipeToolTipManager}: a pipe item shows the lines of {@code tip.<PipeClass>}, the power or fluid it
 * carries per tick ({@code %d RF/t} / {@code %d mB/t}, unless hidden by the display settings), and, while shift is
 * held, the lines of {@code tip.shift.<PipeClass>}. The keys keep the original pipe class names.
 */
public final class PipeToolTips {
  private PipeToolTips() {
  }

  /** The original pipe class name, e.g. {@code PipeItemsWood}, {@code PipePowerIron}, {@code PipeStructureCobblestone}. */
  public static String className(PipeType type, PipeMaterial material) {
    String kind = switch (type) {
      case ITEM -> "Items";
      case FLUID -> "Fluids";
      case ENERGY -> "Power";
      case STRUCTURE -> "Structure";
    };
    String name = material.getSerializedName();
    return "Pipe" + kind + name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
  }

  /**
   * The tooltip lines, in the original order.
   *
   * @param translate  turns a key into its text (with {@code \n} for line breaks)
   * @param hasKey     whether a key has a translation
   */
  public static List<String> lines(PipeType type, PipeMaterial material, boolean shift,
                                   UnaryOperator<String> translate, Predicate<String> hasKey) {
    List<String> lines = new ArrayList<>();
    String name = className(type, material);
    addLines("tip." + name, lines, translate, hasKey);
    if (type == PipeType.ENERGY && !GeneralConfig.isHidePowerValues()) {
      lines.add(String.format(Locale.ROOT, "%d RF/t", material.getEnergyTransferRate()));
    } else if (type == PipeType.FLUID && !GeneralConfig.isHideFluidValues()) {
      lines.add(String.format(Locale.ROOT, "%d mB/t", material.getFluidTransferRate()));
    }
    if (shift) addLines("tip.shift." + name, lines, translate, hasKey);
    return lines;
  }

  private static void addLines(String key, List<String> lines, UnaryOperator<String> translate, Predicate<String> hasKey) {
    if (!hasKey.test(key)) return;
    for (String line : translate.apply(key).split("\\\\n|\n")) {
      if (!line.isEmpty()) lines.add(line);
    }
  }
}
