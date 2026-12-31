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
package com.peco2282.bcreborn.transport.schematics;

import com.peco2282.bcreborn.api.blueprints.*;
import com.peco2282.bcreborn.api.statements.IStatement;
import com.peco2282.bcreborn.api.statements.IStatementParameter;
import com.peco2282.bcreborn.api.statements.StatementManager;
import com.peco2282.bcreborn.api.transport.pluggable.PipePluggable;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;

public class SchematicPipe extends SchematicBlockEntity {

  public static final int MAX_STATEMENTS = 8;
  public static final int MAX_PARAMETERS = 3;

  private final BuildingPermission permission = BuildingPermission.ALL;

  @Override
  public boolean isAlreadyBuilt(IBuilderContext context, int x, int y, int z) {
    BlockPos pos = new BlockPos(x, y, z);
    PipeBlockEntity pipe = PipeBlock.getPipe(context.world(), pos);

    // The pipe kind is its block (the original kept a pipeId item id in the tile NBT).
    return PipeBlock.isValid(pipe) && pipe.getBlockState().is(state.getBlock());
  }

  private Item getPipeItem(PipeBlockEntity pipe) {
    RegistryObject<PipeBlock> block = TransportBlocks.find(pipe.getTransportType(), pipe.getPipeMaterial());
    if (block != null) {
      return block.get().asItem();
    }
    return Items.AIR;
  }

  /**
   * The blueprint's left turn (original ForgeDirection.getRotation(UP), the same as SchematicBlock.turnLeft): east
   * becomes south; up and down stay (Direction.getClockWise throws for them).
   */
  static Direction turn(Direction dir) {
    return dir.getAxis() == Direction.Axis.Y ? dir : dir.getClockWise();
  }

  private static void turnDirectionKey(CompoundTag tag, String key) {
    if (tag.contains(key)) tag.putInt(key, turn(Direction.from3DDataValue(tag.getInt(key))).get3DDataValue());
  }

  @Override
  public void rotateLeft(IBuilderContext context) {
    // Pluggables (gates, facades, plugs, lenses) are in the "SideProperties" tag, one key per side.
    if (tileNBT.contains("SideProperties")) {
      CompoundTag sides = tileNBT.getCompound("SideProperties");
      CompoundTag rotated = new CompoundTag();
      for (Direction dir : Direction.values()) {
        String key = "pluggable[" + dir.ordinal() + "]";
        if (sides.contains(key)) {
          CompoundTag pluggable = sides.getCompound(key);
          // The statements of a gate are in its own tag (GatePluggable.writeTag).
          if (pluggable.contains("gate")) rotateGateLeft(pluggable.getCompound("gate"));
          rotated.put("pluggable[" + turn(dir).ordinal() + "]", pluggable);
        }
      }
      tileNBT.put("SideProperties", rotated);
    }
    // Original BptPipeRotatable / BptPipeFiltered: the Iron output, the extraction side and the Diamond filters.
    turnDirectionKey(tileNBT, "IronPipeOutput");
    turnDirectionKey(tileNBT, "ExtractionSide");
    if (tileNBT.contains("Filters")) {
      for (var entry : tileNBT.getList("Filters", 10)) {
        turnDirectionKey((CompoundTag) entry, "Dir");
      }
    }
    Item pipeItem = state.getBlock().asItem();
    if (BptPipeExtension.contains(pipeItem)) {
      BptPipeExtension.get(pipeItem).rotateLeft(this, context);
    }
  }

  private void rotateGateLeft(CompoundTag gateNBT) {
    for (int i = 0; i < MAX_STATEMENTS; ++i) {
      if (gateNBT.contains("trigger[" + i + "]")) {
        IStatement t = StatementManager.getStatement(ResourceLocation.parse(gateNBT.getString("trigger[" + i + "]")));
        IStatement rotated = t == null ? null : t.rotateLeft();
        if (rotated != null) {
          gateNBT.putString("trigger[" + i + "]", rotated.getUniqueTag().toString());
        }
      }

      if (gateNBT.contains("action[" + i + "]")) {
        IStatement a = StatementManager.getStatement(ResourceLocation.parse(gateNBT.getString("action[" + i + "]")));
        IStatement rotated = a == null ? null : a.rotateLeft();
        if (rotated != null) {
          gateNBT.putString("action[" + i + "]", rotated.getUniqueTag().toString());
        }
      }

      for (int j = 0; j < MAX_PARAMETERS; ++j) {
        if (gateNBT.contains("triggerParameters[" + i + "][" + j + "]")) {
          CompoundTag cpt = gateNBT.getCompound("triggerParameters[" + i + "][" + j + "]");
          IStatementParameter parameter = StatementManager.createParameter(cpt.getString("kind"));
          parameter.readFromNBT(cpt);
          IStatementParameter rotated = parameter.rotateLeft();
          if (rotated != null) {
            rotated.writeToNBT(cpt);
            gateNBT.put("triggerParameters[" + i + "][" + j + "]", cpt);
          }
        }

        if (gateNBT.contains("actionParameters[" + i + "][" + j + "]")) {
          CompoundTag cpt = gateNBT.getCompound("actionParameters[" + i + "][" + j + "]");
          IStatementParameter parameter = StatementManager.createParameter(cpt.getString("kind"));
          parameter.readFromNBT(cpt);
          IStatementParameter rotated = parameter.rotateLeft();
          if (rotated != null) {
            rotated.writeToNBT(cpt);
            gateNBT.put("actionParameters[" + i + "][" + j + "]", cpt);
          }
        }
      }
    }

    if (gateNBT.contains("direction")) {
      int dir = gateNBT.getInt("direction");
      gateNBT.putInt("direction", turn(Direction.values()[dir]).ordinal());
    }
  }

  @Override
  public void placeInWorld(IBuilderContext context, int x, int y, int z, LinkedList<ItemStack> stacks) {
    BlockPos pos = new BlockPos(x, y, z);
    context.world().setBlock(pos, state, 3);

    BlockEntity tile = context.world().getBlockEntity(pos);
    if (tile != null) {
      tileNBT.putInt("x", x);
      tileNBT.putInt("y", y);
      tileNBT.putInt("z", z);
      tile.load(tileNBT);
    }
  }

  @Override
  public void initializeFromObjectAt(IBuilderContext context, int x, int y, int z) {
    BlockPos pos = new BlockPos(x, y, z);
    PipeBlockEntity pipe = PipeBlock.getPipe(context.world(), pos);

    if (PipeBlock.isValid(pipe)) {
      tileNBT = pipe.saveWithFullMetadata();

      // Original: remove the pipe contents, so the Builder does not recreate the items, fluid and power in flight.
      tileNBT.remove("TravelingItems");
      tileNBT.remove("Fluid");
      tileNBT.remove("FluidModule");
      tileNBT.remove("EnergyTransport");
      tileNBT.remove("Energy");
    }
  }

  @Override
  public void storeRequirements(IBuilderContext context, int x, int y, int z) {
    BlockPos pos = new BlockPos(x, y, z);
    PipeBlockEntity pipe = PipeBlock.getPipe(context.world(), pos);

    if (PipeBlock.isValid(pipe)) {
      ArrayList<ItemStack> items = computeItemDrop(pipe);
      // The pipe keeps its glass colour; installed wires are needed too (original Pipe.computeItemDrop).
      for (var wire : com.peco2282.bcreborn.api.transport.PipeWire.VALUES) {
        if (pipe.isWired(wire)) items.add(wire.getStack());
      }
      storedRequirements = new ItemStack[items.size() + 1];
      items.toArray(storedRequirements);
      storedRequirements[storedRequirements.length - 1] =
        com.peco2282.bcreborn.transport.pipe.PipeGlassColor.with(new ItemStack(getPipeItem(pipe)), pipe.getGlassColor());
    }
  }

  private ArrayList<ItemStack> computeItemDrop(PipeBlockEntity pipe) {
    ArrayList<ItemStack> list = new ArrayList<>();
    try {
      PipeBlockEntity.SideProperties props = pipe.sideProperties;

      for (PipePluggable<?> pluggable : props.pluggables) {
        if (pluggable != null) {
          // NOTE: This might still fail if pluggable.getDropItems expects IPipeBlockEntity
          // We may need to pass a proxy or a dummy IPipeBlockEntity if PipeBlockEntity doesn't implement it yet.
          Collections.addAll(list, pluggable.getDropItems(pipe));
        }
      }
    } catch (Exception e) {
      com.peco2282.bcreborn.api.core.BCLog.logger.error("SchematicPipe.computeItemDrop failed", e);
    }
    return list;
  }

  @Override
  public void postProcessing(IBuilderContext context, int x, int y, int z) {
    Item pipeItem = state.getBlock().asItem();

    if (BptPipeExtension.contains(pipeItem)) {
      BptPipeExtension.get(pipeItem).postProcessing(this, context);
    }
  }

  @Override
  public BuildingStage getBuildStage() {
    return BuildingStage.STANDALONE;
  }

  @Override
  public void idsToBlueprint(MappingRegistry registry) {
    super.idsToBlueprint(registry);

    if (tileNBT.contains("pipeId")) {
      Item item = Item.byId(tileNBT.getInt("pipeId"));
      tileNBT.putInt("pipeId", registry.getIdForItem(item));
    }
  }

  @Override
  public void idsToWorld(MappingRegistry registry) {
    super.idsToWorld(registry);

    if (tileNBT.contains("pipeId")) {
      try {
        Item item = registry.getItemForId(tileNBT.getInt("pipeId"));
        tileNBT.putInt("pipeId", Item.getId(item));
      } catch (MappingNotFoundException e) {
        tileNBT.remove("pipeId");
      }
    }
  }

  @Override
  public void writeSchematicToNBT(CompoundTag nbt, MappingRegistry registry) {
    super.writeSchematicToNBT(nbt, registry);
    nbt.putInt("version", 2);
  }

  @Override
  public void readSchematicFromNBT(CompoundTag nbt, MappingRegistry registry) {
    super.readSchematicFromNBT(nbt, registry);

    if (!nbt.contains("version") || nbt.getInt("version") < 2) {
      // Schematics previous to the fixes in version 2 had item id
      // translation badly broken. We need to flush out information that
      // would be otherwise corrupted - that is the inventory (with the
      // old formalism "items") and gate parameters.
      tileNBT.remove("items");

      if (tileNBT.contains("Gate")) {
        CompoundTag gateNBT = tileNBT.getCompound("Gate");

        for (int i = 0; i < 8; ++i) {
          if (gateNBT.contains("triggerParameters[" + i + "]")) {
            CompoundTag parameterNBT = gateNBT.getCompound("triggerParameters[" + i + "]");

            if (parameterNBT.contains("stack")) {
              parameterNBT.remove("stack");
            }
          }
        }
      }
    }
  }

  @Override
  public BuildingPermission getBuildingPermission() {
    return permission;
  }
}
