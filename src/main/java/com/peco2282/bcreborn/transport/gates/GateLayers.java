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
package com.peco2282.bcreborn.transport.gates;

import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.api.gates.IGateExpansion;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * The pictures a gate is made of, from the bottom up (original {@code GateItemRenderer} and {@code PipeRendererTESR.
 * renderGate}): the logic, the material (none for redstone) and one overlay per expansion.
 */
public final class GateLayers {
  /** The folder of the item models, one per layer. */
  public static final String MODEL_FOLDER = "item/gate_layer/";

  private GateLayers() {
  }

  /** The item models of a gate item, in drawing order. */
  public static List<ResourceLocation> itemModels(ItemStack stack) {
    List<ResourceLocation> models = new ArrayList<>();
    models.add(logicModel(ItemGate.getLogic(stack)));
    GateDefinition.GateMaterial material = ItemGate.getMaterial(stack);
    if (material != GateDefinition.GateMaterial.REDSTONE) models.add(materialModel(material));
    for (IGateExpansion expansion : sorted(ItemGate.getInstalledExpansions(stack))) models.add(expansionModel(expansion));
    return models;
  }

  /**
   * Every item model of this mod's gates. The expansions are named here because models load while the registry of
   * expansions is still being filled; an addon registers {@link #expansionModel} for its own expansions.
   */
  public static List<ResourceLocation> allItemModels() {
    List<ResourceLocation> models = new ArrayList<>();
    for (GateDefinition.GateLogic logic : GateDefinition.GateLogic.VALUES) models.add(logicModel(logic));
    for (GateDefinition.GateMaterial material : GateDefinition.GateMaterial.VALUES) {
      if (material != GateDefinition.GateMaterial.REDSTONE) models.add(materialModel(material));
    }
    for (IGateExpansion expansion : List.of(GateExpansionPulsar.INSTANCE, GateExpansionTimer.INSTANCE,
      GateExpansionRedstoneFader.INSTANCE, GateExpansionLightSensor.INSTANCE)) models.add(expansionModel(expansion));
    return models;
  }

  /** The front of a placed gate: lit or dark. */
  public static ResourceLocation frontTexture(GateDefinition.GateLogic logic, boolean lit) {
    return BCRebornTransport.location("block/gates/gate_" + logic.getTag() + (lit ? "_lit" : "_dark"));
  }

  /** The body of a placed gate. */
  public static ResourceLocation bodyTexture(GateDefinition.GateLogic logic) {
    return BCRebornTransport.location("block/gates/gate_" + logic.getTag());
  }

  public static ResourceLocation materialTexture(GateDefinition.GateMaterial material) {
    return BCRebornTransport.location("block/gates/gate_material_" + material.getTag());
  }

  public static ResourceLocation expansionTexture(IGateExpansion expansion) {
    return expansion.getUniqueIdentifier().withPrefix("block/gates/gate_expansion_");
  }

  private static ResourceLocation logicModel(GateDefinition.GateLogic logic) {
    return BCRebornTransport.location(MODEL_FOLDER + "logic_" + logic.getTag());
  }

  private static ResourceLocation materialModel(GateDefinition.GateMaterial material) {
    return BCRebornTransport.location(MODEL_FOLDER + "material_" + material.getTag());
  }

  public static ResourceLocation expansionModel(IGateExpansion expansion) {
    return expansion.getUniqueIdentifier().withPrefix(MODEL_FOLDER + "expansion_");
  }

  /** The installed expansions are a set; a fixed order keeps the picture stable. */
  private static List<IGateExpansion> sorted(Collection<IGateExpansion> expansions) {
    return expansions.stream().sorted(Comparator.comparing(IGateExpansion::getUniqueIdentifier)).toList();
  }
}
