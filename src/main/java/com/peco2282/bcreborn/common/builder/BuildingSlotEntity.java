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
package com.peco2282.bcreborn.common.builder;

import com.peco2282.bcreborn.api.blueprints.IBuilderContext;
import com.peco2282.bcreborn.api.blueprints.MappingNotFoundException;
import com.peco2282.bcreborn.api.blueprints.MappingRegistry;
import com.peco2282.bcreborn.api.blueprints.SchematicEntity;
import com.peco2282.bcreborn.api.blueprints.SchematicFactory;
import com.peco2282.bcreborn.api.core.Position;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.LinkedList;

/**
 * Original {@code BuildingSlotEntity}: an entity of a blueprint (item frame, painting, minecart). It was a stub that
 * never placed anything, so blueprint entities were never built.
 */
public class BuildingSlotEntity extends BuildingSlot {

  public SchematicEntity schematic;

  /** Set by builders to identify in which order entities are built (unique within a blueprint). */
  public int sequenceNumber;

  @Override
  public boolean writeToWorld(IBuilderContext context) {
    schematic.writeToWorld(context);
    return true;
  }

  @Override
  public Position getDestination() {
    ListTag pos = schematic.entityNBT.getList("Pos", Tag.TAG_DOUBLE);
    return new Position(pos.getDouble(0), pos.getDouble(1), pos.getDouble(2));
  }

  @Override
  public LinkedList<ItemStack> getRequirements(IBuilderContext context) {
    LinkedList<ItemStack> results = new LinkedList<>();
    Collections.addAll(results, schematic.storedRequirements);
    return results;
  }

  @Override
  public SchematicEntity getSchematic() {
    return schematic;
  }

  @Override
  public boolean isAlreadyBuilt(IBuilderContext context) {
    return schematic.isAlreadyBuilt(context);
  }

  @Override
  public void writeToNBT(CompoundTag nbt, MappingRegistry registry) {
    CompoundTag schematicNBT = new CompoundTag();
    @SuppressWarnings("unchecked")
    SchematicFactory<SchematicEntity> factory = (SchematicFactory<SchematicEntity>) SchematicFactory.getFactory(schematic.getClass());
    if (factory != null) factory.saveSchematicToWorldNBT(schematicNBT, schematic, registry);
    nbt.put("schematic", schematicNBT);
  }

  @Override
  public void readFromNBT(CompoundTag nbt, MappingRegistry registry) throws MappingNotFoundException {
    schematic = (SchematicEntity) SchematicFactory.createSchematicFromWorldNBT(nbt.getCompound("schematic"), registry);
  }

  @Override
  public int getEnergyRequirement() {
    return schematic.getEnergyRequirement(stackConsumed == null ? new LinkedList<>() : stackConsumed);
  }

  @Override
  public int buildTime() {
    return schematic.buildTime();
  }
}
