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
package com.peco2282.bcreborn.builders.schematics;


import com.peco2282.bcreborn.api.blueprints.IBuilderContext;
import com.peco2282.bcreborn.api.blueprints.SchematicEntity;
import com.peco2282.bcreborn.api.blueprints.Translation;
import com.peco2282.bcreborn.api.core.Position;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;


public class SchematicHanging extends SchematicEntity {

  private final Item baseItem;

  public SchematicHanging(Item baseItem) {
    this.baseItem = baseItem;
  }

  @Override
  public void translateToBlueprint(Translation transform) {
    super.translateToBlueprint(transform);

    Position pos = new Position(entityNBT.getInt("TileX"), entityNBT.getInt("TileY"), entityNBT.getInt("TileZ"));
    pos = transform.translate(pos);
    entityNBT.putInt("TileX", (int) pos.x);
    entityNBT.putInt("TileY", (int) pos.y);
    entityNBT.putInt("TileZ", (int) pos.z);
  }

  @Override
  public void translateToWorld(Translation transform) {
    super.translateToWorld(transform);

    Position pos = new Position(entityNBT.getInt("TileX"), entityNBT.getInt("TileY"), entityNBT.getInt("TileZ"));
    pos = transform.translate(pos);
    entityNBT.putInt("TileX", (int) pos.x);
    entityNBT.putInt("TileY", (int) pos.y);
    entityNBT.putInt("TileZ", (int) pos.z);
  }

  @Override
  public void rotateLeft(IBuilderContext context) {
    super.rotateLeft(context);

    Position pos = new Position(entityNBT.getInt("TileX"), entityNBT.getInt("TileY"), entityNBT.getInt("TileZ"));
    pos = context.rotatePositionLeft(pos);
    entityNBT.putInt("TileX", (int) pos.x);
    entityNBT.putInt("TileY", (int) pos.y);
    entityNBT.putInt("TileZ", (int) pos.z);

    // 1.20: a painting saves "facing" (horizontal index), an item frame "Facing" (index of all six sides).
    if (entityNBT.contains("facing")) {
      entityNBT.putByte("facing", (byte) Direction.from2DDataValue(entityNBT.getByte("facing")).getClockWise().get2DDataValue());
    }
    if (entityNBT.contains("Facing")) {
      Direction facing = Direction.from3DDataValue(entityNBT.getByte("Facing"));
      if (facing.getAxis().isHorizontal()) entityNBT.putByte("Facing", (byte) facing.getClockWise().get3DDataValue());
    }
  }

  @Override
  public void readFromWorld(IBuilderContext context, Entity entity) {
    super.readFromWorld(context, entity);

    if (baseItem == Items.ITEM_FRAME) {
      CompoundTag tag = entityNBT.getCompound("Item");
      ItemStack stack = ItemStack.of(tag);

      if (!stack.isEmpty()) {
        storedRequirements = new ItemStack[2];
        storedRequirements[0] = new ItemStack(baseItem);
        storedRequirements[1] = stack;
      } else {
        storedRequirements = new ItemStack[1];
        storedRequirements[0] = new ItemStack(baseItem);
      }
    } else {
      storedRequirements = new ItemStack[1];
      storedRequirements[0] = new ItemStack(baseItem);
    }
  }

  @Override
  public boolean isAlreadyBuilt(IBuilderContext context) {
    BlockPos position = new BlockPos(entityNBT.getInt("TileX"), entityNBT.getInt("TileY"), entityNBT.getInt("TileZ"));
    Direction facing = entityNBT.contains("facing") ? Direction.from2DDataValue(entityNBT.getByte("facing"))
      : Direction.from3DDataValue(entityNBT.getByte("Facing"));
    for (HangingEntity hanging : context.world().getEntitiesOfClass(HangingEntity.class, new AABB(position).inflate(1))) {
      if (hanging.getPos().equals(position) && hanging.getDirection() == facing) {
        return true;
      }
    }
    return false;
  }
}
