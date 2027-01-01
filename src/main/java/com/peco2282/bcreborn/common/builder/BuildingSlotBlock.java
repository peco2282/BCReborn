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

import com.peco2282.bcreborn.api.blueprints.*;
import com.peco2282.bcreborn.api.core.Position;
import com.peco2282.bcreborn.api.core.BCLog;
import com.peco2282.bcreborn.common.blueprint.IndexRequirementMap;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import java.util.LinkedList;

public class BuildingSlotBlock extends BuildingSlot {
  public int x, y, z;
  public SchematicBlockBase schematic;
  public Mode mode = Mode.Build;
  public int buildStage = 0;
  /** Original {@code internalRequirementRemovalListener}: unblocks the slots that wait for this one. */
  @Nullable
  public IndexRequirementMap internalRequirementRemovalListener;

  @Override
  public SchematicBlockBase getSchematic() {
    if (schematic == null) {
      return new SchematicMask(false);
    }
    return schematic;
  }

  @Override
  public Position getDestination() {
    // Original: the building item flies to the block centre.
    return new Position(x + 0.5, y + 0.5, z + 0.5);
  }

  /**
   * Original {@code BuildingSlotBlock.writeToWorld()}.
   * <ul>
   *   <li>Clear: an invalid block is set to air (the template builder already collected its drops).</li>
   *   <li>Build: places the schematic with the consumed stacks. This branch was missing, so builders and fillers
   *       consumed items without placing anything. A failure while placing sets the position back to air
   *       instead of leaving a half-written block.</li>
   * </ul>
   */
  @Override
  public boolean writeToWorld(IBuilderContext context) {
    if (internalRequirementRemovalListener != null) {
      internalRequirementRemovalListener.remove(this);
    }
    BlockPos pos = new BlockPos(x, y, z);
    if (mode == Mode.ClearIfInvalid) {
      if (!getSchematic().isAlreadyBuilt(context, x, y, z)) {
        // Original: dropBrokenBlocks breaks the block with its drops instead of removing it.
        if (com.peco2282.bcreborn.common.config.ConfigValues.orDefault(com.peco2282.bcreborn.builders.BuildersConfig::isDropBrokenBlocks, false)
          && context.world() instanceof net.minecraft.server.level.ServerLevel server) {
          return com.peco2282.bcreborn.common.utils.BlockUtils.breakBlock(server, pos);
        }
        context.world().setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        return true;
      }
      return false;
    }

    try {
      getSchematic().placeInWorld(context, x, y, z, stackConsumed == null ? new LinkedList<>() : stackConsumed);

      // Original: a placed block that does not match the schematic is removed (a bug in a schematic or a mod).
      if (!getSchematic().isAlreadyBuilt(context, x, y, z)) {
        net.minecraft.world.level.block.state.BlockState placed = context.world().getBlockState(pos);
        if (placed.isAir()) {
          return false;
        } else if (!(getSchematic() instanceof SchematicBlock block) || placed.is(block.state.getBlock())) {
          BCLog.logger.warn("Placed block does not match expectations! Most likely a bug in BuildCraft or a supported mod. Removed mismatched block.");
          BCLog.logger.warn("Location: {} - Block: {}", pos, placed);
          context.world().removeBlockEntity(pos);
          context.world().setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
          return true;
        } else {
          return false;
        }
      }

      // Original anti-cheat check: what the placed block would require must be among what the blueprint stored, or
      // the blueprint was corrupted / edited and the block is removed.
      if (!context.world().getBlockState(pos).isAir() && getSchematic().getBuildingPermission() == BuildingPermission.ALL
        && getSchematic() instanceof SchematicBlock block) {
        ItemStack[] stored = block.storedRequirements;
        block.storedRequirements = new ItemStack[0];
        block.storeRequirements(context, x, y, z);
        ItemStack[] actual = block.storedRequirements;
        block.storedRequirements = stored;
        for (ItemStack needed : actual) {
          boolean contains = false;
          for (ItemStack old : stored) {
            if (getSchematic().isItemMatchingRequirement(needed, old)) {
              contains = true;
              break;
            }
          }
          if (!contains) {
            BCLog.logger.warn("Blueprint has MISMATCHING REQUIREMENTS! Potential corrupted/hacked blueprint! Removed mismatched block.");
            BCLog.logger.warn("Location: {} - ItemStack: {}", pos, needed);
            context.world().removeBlockEntity(pos);
            context.world().setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            return true;
          }
        }
      }
      return true;
    } catch (Throwable t) {
      BCLog.logger.error("Failed to place a building slot at {}; setting it to air", pos, t);
      context.world().setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
      return false;
    }
  }

  /** Original {@code postProcessing()}. */
  @Override
  public void writeCompleted(IBuilderContext context, double complete) {
    if (mode == Mode.ClearIfInvalid) {
      // Original: the cracks grow while the tools work on the block (-1 takes them away when it is gone).
      BlockPos pos = new BlockPos(x, y, z);
      context.world().destroyBlockProgress(pos.hashCode(), pos, complete >= 1 ? -1 : (int) (complete * 10.0F) - 1);
    }
  }

  @Override
  public void postProcessing(IBuilderContext context) {
    getSchematic().postProcessing(context, x, y, z);
  }

  /** Original {@code getRequirements()}: clearing needs nothing, building needs the schematic's items. */
  @Override
  public LinkedList<ItemStack> getRequirements(IBuilderContext context) {
    LinkedList<ItemStack> req = new LinkedList<>();
    if (mode == Mode.Build) {
      getSchematic().getRequirementsForPlacement(context, req);
      if (getSchematic() instanceof SchematicBlock block) block.getContentRequirements(context, req);
    }
    return req;
  }

  /** Original {@code isAlreadyBuilt()}: the schematic compares itself with the world. */
  @Override
  public boolean isAlreadyBuilt(IBuilderContext context) {
    return getSchematic().isAlreadyBuilt(context, x, y, z);
  }

  @Override
  public void writeToNBT(CompoundTag nbt, MappingRegistry registry) {
    nbt.putInt("x", x);
    nbt.putInt("y", y);
    nbt.putInt("z", z);
    nbt.putByte("mode", (byte) mode.ordinal());
    nbt.putInt("buildStage", buildStage);
    // Original: the schematic and the consumed stacks travel with a flying building item through a save.
    if (schematic != null) {
      @SuppressWarnings("unchecked")
      SchematicFactory<SchematicBlockBase> factory = (SchematicFactory<SchematicBlockBase>) SchematicFactory.getFactory(schematic.getClass());
      if (factory != null) {
        CompoundTag schematicNBT = new CompoundTag();
        factory.saveSchematicToWorldNBT(schematicNBT, schematic, registry);
        nbt.put("schematic", schematicNBT);
      }
    }
    net.minecraft.nbt.ListTag stacks = new net.minecraft.nbt.ListTag();
    if (stackConsumed != null) {
      for (ItemStack stack : stackConsumed) stacks.add(stack.save(new CompoundTag()));
    }
    nbt.put("stackConsumed", stacks);
  }

  @Override
  public void readFromNBT(CompoundTag nbt, MappingRegistry registry) throws MappingNotFoundException {
    x = nbt.getInt("x");
    y = nbt.getInt("y");
    z = nbt.getInt("z");
    mode = Mode.values()[nbt.getByte("mode")];
    buildStage = nbt.getInt("buildStage");
    if (nbt.contains("schematic")) {
      schematic = (SchematicBlockBase) SchematicFactory.createSchematicFromWorldNBT(nbt.getCompound("schematic"), registry);
    }
    stackConsumed = new LinkedList<>();
    net.minecraft.nbt.ListTag stacks = nbt.getList("stackConsumed", net.minecraft.nbt.Tag.TAG_COMPOUND);
    for (int i = 0; i < stacks.size(); i++) stackConsumed.add(ItemStack.of(stacks.getCompound(i)));
  }

  /** Original: a clearing slot shows what it removed, a building slot what its schematic displays. */
  @Override
  public java.util.List<ItemStack> getStacksToDisplay() {
    return mode == Mode.ClearIfInvalid ? (stackConsumed == null ? new LinkedList<>() : stackConsumed)
      : getSchematic().getStacksToDisplay(stackConsumed);
  }

  @Override
  public int getEnergyRequirement() {
    return getSchematic().getEnergyRequirement(stackConsumed == null ? new LinkedList<>() : stackConsumed);
  }

  @Override
  public int buildTime() {
    return schematic == null ? 1 : schematic.buildTime();
  }

  public enum Mode {
    ClearIfInvalid, Build
  }
}
