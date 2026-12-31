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
package com.peco2282.bcreborn.builders.block.entity;

import com.peco2282.bcreborn.api.core.Position;
import com.peco2282.bcreborn.builders.BuildersBlockEntityTypes;
import com.peco2282.bcreborn.builders.block.ConstructionMarkerBlock;
import com.peco2282.bcreborn.builders.item.BlueprintItem;
import com.peco2282.bcreborn.common.Box;
import com.peco2282.bcreborn.common.LaserData;
import com.peco2282.bcreborn.common.LaserKind;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.common.blueprint.*;
import com.peco2282.bcreborn.common.builder.BuildingItem;
import com.peco2282.bcreborn.common.builder.IBuildingItemsProvider;
import com.peco2282.bcreborn.common.internal.IBoxProvider;
import com.peco2282.bcreborn.common.packet.BCNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ConstructionMarkerBlockEntity extends BuildCraftBlockEntity implements IBuildingItemsProvider, IBoxProvider {
  public static Set<ConstructionMarkerBlockEntity> currentMarkers = new HashSet<>();
  private final ArrayList<BuildingItem> buildersInAction = new ArrayList<>();
  public LaserData laser;
  public Box box = new Box();
  public BptBuilderBase bluePrintBuilder;
  public BptContext bptContext;
  private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
  private CompoundTag initNBT;
  /** Original {@code direction}: which way the blueprint is built, chosen by whoever placed the marker. */
  @org.jetbrains.annotations.Nullable
  private Direction direction;

  public ConstructionMarkerBlockEntity(BlockPos pos, BlockState state) {
    super(BuildersBlockEntityTypes.CONSTRUCTION_MARKER.get(), pos, state);
  }

  /** The way the blueprint is built; {@link Direction#UP} if none was chosen (original {@code UNKNOWN}). */
  public Direction getDirection() {
    if (direction != null) return direction;
    // Markers placed before the direction was stored kept it in the block state.
    BlockState state = getBlockState();
    if (state.hasProperty(ConstructionMarkerBlock.FACING)) {
      Direction facing = state.getValue(ConstructionMarkerBlock.FACING);
      if (facing.getAxis().isHorizontal()) return facing;
    }
    return Direction.UP;
  }

  public void setDirection(Direction direction) {
    this.direction = direction;
    laser = null;
    setChanged();
  }

  public ItemStack getBlueprint() {
    return items.get(0);
  }

  public void setBlueprint(ItemStack stack) {
    items.set(0, stack);
    setChanged();
    if (!getLevel().isClientSide) {
      getLevel().sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
  }

  public boolean hasBlueprint() {
    return !items.get(0).isEmpty();
  }

  public ItemStack removeBlueprint() {
    ItemStack stack = items.get(0);
    items.set(0, ItemStack.EMPTY);
    setChanged();
    if (level != null && !level.isClientSide) {
      level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
    return stack;
  }

  @Override
  public void initialize() {
    super.initialize();
    box.kind = Box.Kind.BLUE_STRIPES;

    if (getLevel().isClientSide) {
      if (box.isInitialized()) {
        box.createLaserData();
      }
      BCNetworkManager.sendUploadBuildersInAction(getBlockPos());
    }
  }

  @Override
  protected void tick(Level level, BlockPos pos, BlockState state) {
    BuildingItem toRemove = null;

    for (BuildingItem i : buildersInAction) {
      i.update();

      if (i.isDone) {
        toRemove = i;
      }
    }

    if (toRemove != null) {
      buildersInAction.remove(toRemove);
    }

    if (level.isClientSide) {
      return;
    }

    ItemStack itemBlueprint = getBlueprint();
    if (!itemBlueprint.isEmpty() && BlueprintItem.getId(itemBlueprint) != null && bluePrintBuilder == null) {
      BlueprintBase bpt = BlueprintItem.loadBlueprint(itemBlueprint);
      BlockPos pos1 = getBlockPos();
      if (bpt instanceof Blueprint && bpt.adjustToWorld(getLevel(), pos1.getX(), pos1.getY(), pos1.getZ(), getDirection()) instanceof Blueprint adjusted) {
        bluePrintBuilder = new BptBuilderBlueprint(adjusted, getLevel(), pos1.getX(), pos1.getY(), pos1.getZ());
        bptContext = bluePrintBuilder.getContext();
        box.initialize(bluePrintBuilder.xMin(), bluePrintBuilder.yMin(), bluePrintBuilder.zMin(), bluePrintBuilder.xMax(), bluePrintBuilder.yMax(), bluePrintBuilder.zMax());
        setChanged();
      } else {
        return;
      }
    }

    Direction direction = getDirection();
    if (laser == null && direction != Direction.UP) {
      BlockPos pos2 = getBlockPos();
      laser = new LaserData();
      laser.head = new Position(pos2.getX() + 0.5F, pos2.getY() + 0.5F, pos2.getZ() + 0.5F);
      laser.tail = new Position(pos2.getX() + 0.5F + direction.getStepX() * 0.5F,
        pos2.getY() + 0.5F + direction.getStepY() * 0.5F,
        pos2.getZ() + 0.5F + direction.getStepZ() * 0.5F);
      laser.isVisible = true;
      laser.kind = LaserKind.Stripes;
      setChanged();
    }

    if (initNBT != null) {
      if (bluePrintBuilder != null) {
        bluePrintBuilder.loadBuildStateToNBT(initNBT.getCompound("builderState"), this);
      }

      initNBT = null;
    }
  }

  @Override
  public void load(CompoundTag nbt) {
    super.load(nbt);
    items = NonNullList.withSize(1, ItemStack.EMPTY);
    ContainerHelper.loadAllItems(nbt, items);

    direction = nbt.contains("direction") ? Direction.from3DDataValue(nbt.getByte("direction")) : null;

    if (nbt.contains("bptBuilder")) {
      initNBT = nbt.getCompound("bptBuilder").copy();
    }
  }

  /** Original description packet: a player who comes to the marker later gets its box and direction laser too. */
  @Override
  public CompoundTag getUpdateTag() {
    CompoundTag nbt = super.getUpdateTag();
    if (box.isInitialized()) {
      CompoundTag boxTag = new CompoundTag();
      box.writeTag(boxTag);
      nbt.put("clientBox", boxTag);
    }
    if (laser != null) nbt.put("clientLaser", laser.toNBT());
    return nbt;
  }

  @Override
  public void handleUpdateTag(CompoundTag nbt) {
    super.handleUpdateTag(nbt);
    if (nbt.contains("clientBox")) {
      box.initialize(nbt.getCompound("clientBox"));
      box.createLaserData();
    }
    laser = nbt.contains("clientLaser") ? new LaserData(nbt.getCompound("clientLaser")) : null;
  }

  @Override
  protected void saveAdditional(CompoundTag nbt) {
    super.saveAdditional(nbt);
    ContainerHelper.saveAllItems(nbt, items);
    if (direction != null) {
      nbt.putByte("direction", (byte) direction.get3DDataValue());
    }

    CompoundTag bptNBT = new CompoundTag();
    if (bluePrintBuilder != null) {
      CompoundTag builderCpt = new CompoundTag();
      bluePrintBuilder.saveBuildStateToNBT(builderCpt, this);
      bptNBT.put("builderState", builderCpt);
    }
    nbt.put("bptBuilder", bptNBT);
  }

  @Override
  public List<BuildingItem> getBuilders() {
    return buildersInAction;
  }


  @Override
  public void setRemoved() {
    super.setRemoved();
    if (level != null && !level.isClientSide) {
      currentMarkers.remove(this);
    }
  }

  @Override
  public void onLoad() {
    super.onLoad();
    if (level != null && !level.isClientSide) {
      currentMarkers.add(this);
    }
  }

  public boolean needsToBuild() {
    return !isRemoved() && bluePrintBuilder != null && !bluePrintBuilder.isDone(this);
  }

  public BptContext getContext() {
    return bptContext;
  }

  @Override
  public void addAndLaunchBuildingItem(BuildingItem item) {
    buildersInAction.add(item);
    BCNetworkManager.sendNearLaunchItem(getBlockPos().getCenter(), getLevel().dimension(), getBlockPos(), item);
  }

  @Override
  public Box getBox() {
    return box;
  }

  @Override
  public AABB getRenderBoundingBox() {
    Box renderBox = new Box(this).extendToEncompass(box);

    return renderBox.expand(50).getBoundingBox();
  }

  @Override
  public void writeData(FriendlyByteBuf data) {
    box.writeData(data);
    ItemStack itemBlueprint = getBlueprint();
    data.writeByte((laser != null ? 1 : 0) | (!itemBlueprint.isEmpty() ? 2 : 0));
    if (laser != null) {
      laser.writeData(data);
    }
    if (!itemBlueprint.isEmpty()) {
      data.writeItem(itemBlueprint);
    }
  }

  @Override
  public void readData(FriendlyByteBuf data) {
    box.readData(data);
    if (box.isInitialized()) {
      box.createLaserData();
    }
    int flags = data.readUnsignedByte();
    if ((flags & 1) != 0) {
      laser = new LaserData();
      laser.readData(data);
    } else {
      laser = null;
    }
    if ((flags & 2) != 0) {
      setBlueprint(data.readItem());
    } else {
      setBlueprint(ItemStack.EMPTY);
    }
  }

  public void sendBuildersInAction(ServerPlayer player, BlockPos pos) {
    for (BuildingItem i : buildersInAction) {
      BCNetworkManager.sendLaunchItem(player, pos, i);
    }
  }
}
