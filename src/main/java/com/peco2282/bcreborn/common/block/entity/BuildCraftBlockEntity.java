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
package com.peco2282.bcreborn.common.block.entity;

import com.peco2282.bcreborn.api.core.IBufferSerializable;
import com.peco2282.bcreborn.api.energy.IEnergyHandler;
import com.peco2282.bcreborn.api.tiles.IControllable;
import com.peco2282.bcreborn.common.ResourceBuilder;
import com.peco2282.bcreborn.common.block.BlockEntityBuffer;
import com.peco2282.bcreborn.common.item.EnergyStorage;
import com.peco2282.bcreborn.common.packet.BCNetworkManager;
import com.peco2282.bcreborn.api.core.INBTSerializable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;

public abstract class BuildCraftBlockEntity extends BlockEntity implements IEnergyHandler, IBufferSerializable, INBTSerializable {
  private final String owner = "[BuildCraft]";
  protected boolean init = false;
  protected IControllable.Mode mode;
  protected BlockEntityBuffer[] cache;
  protected HashSet<Player> guiWatchers = new HashSet<>();
  private int receivedTick, extractedTick;
  private long worldTimeEnergyReceive;
  @Nullable
  private EnergyStorage battery;
  /** The slots of a machine that is a {@link Container}, by side; the last one is for a caller without a side. */
  @SuppressWarnings("unchecked")
  private final LazyOptional<IItemHandler>[] itemHandlers = new LazyOptional[Direction.values().length + 1];

  public BuildCraftBlockEntity(BlockEntityType<?> p_155228_, BlockPos p_155229_, BlockState p_155230_) {
    super(p_155228_, p_155229_, p_155230_);
  }

  public static <T extends BuildCraftBlockEntity> BlockEntityTicker<T> ticker() {
    return (level, blockPos, blockState, blockEntity) -> {
      if (!blockEntity.init && !blockEntity.isRemoved()) {
        blockEntity.initialize();
        blockEntity.init = true;
      }
      blockEntity.tick(level, blockPos, blockState);
    };
  }

  protected static ResourceBuilder getResource(String path) {
    return ResourceBuilder.create(path);
  }

  protected static ResourceBuilder getResource(String ns, String path) {
    return ResourceBuilder.create(ns, path);
  }

  protected static ResourceBuilder getChildResource(ResourceLocation root, String path) {
    return ResourceBuilder.create(root.getNamespace(), root.getPath()).addPath(path);
  }

  protected static ResourceBuilder getChildResource(ResourceLocation root, ResourceLocation child) {
    if (root.getNamespace().equals(child.getNamespace())) {
      return getChildResource(root, child.getPath());
    } else {
      throw new IllegalArgumentException("Cannot get child resource from different namespaces: " + root.getNamespace() + " apply " + child.getNamespace() + "!");
    }
  }

  @Nullable
  public EnergyStorage getBattery() {
    return battery;
  }

  public void setBattery(@Nullable EnergyStorage battery) {
    this.battery = battery;
    if (battery != null) {
      battery.setReceiveListener(() -> {
        if (level != null) worldTimeEnergyReceive = level.getGameTime();
      });
    }
  }

  public Level getLevel() {
    //noinspection DataFlowIssue
    return super.level;
  }

  public void initialize() {
  }

  protected BlockState getBlockState(BlockPos pos) {
    //noinspection DataFlowIssue
    return level.getBlockState(pos);
  }

  protected BlockEntity getBlockEntity(BlockPos pos) {
    //noinspection DataFlowIssue
    return level.getBlockEntity(pos);
  }

  protected boolean hasNeighborSignal(BlockPos pos) {
    //noinspection DataFlowIssue
    return level.hasNeighborSignal(pos);
  }

  @Override
  public CompoundTag serializeNBT() {
    CompoundTag nbt = super.serializeNBT();
    writeTag(nbt);
    return nbt;
  }

  @Override
  public void deserializeNBT(CompoundTag nbt) {
    readTag(nbt);
  }

  @Override
  public void writeTag(CompoundTag nbt) {
    saveAdditional(nbt);
  }

  @Override
  public void readTag(CompoundTag nbt) {
    load(nbt);
  }

  @Override
  public void setRemoved() {
    init = false;
    super.setRemoved();
  }

  protected abstract void tick(Level level, BlockPos pos, BlockState state);

  public boolean stillValid(Player player) {
    if (this.getLevel().getBlockEntity(this.worldPosition) != this) {
      return false;
    }
    return player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D, this.worldPosition.getZ() + 0.5D) <= 64.0D;
  }

  @Override
  protected void saveAdditional(CompoundTag nbt) {
    super.saveAdditional(nbt);
    if (battery != null) {
      CompoundTag batteryNBT = new CompoundTag();
      battery.write(batteryNBT);
      nbt.put("battery", batteryNBT);
    }
    if (mode != null) {
      nbt.putByte("lastMode", (byte) mode.ordinal());
    }
  }

  @Override
  public void load(CompoundTag nbt) {
    super.load(nbt);
    if (battery != null) {
      battery.read(nbt.getCompound("battery"));
    }
    if (nbt.contains("lastMode")) {
      mode = IControllable.Mode.values()[nbt.getByte("lastMode")];
    }
  }

  protected int getTicksSinceEnergyReceived() {
    return (int) (getLevel().getGameTime() - worldTimeEnergyReceive);
  }

  @Override
  public int hashCode() {
    var pos = getBlockPos();
    return (pos.getX() * 37 + pos.getY()) * 37 + pos.getZ();
  }

  @Override
  public void readData(FriendlyByteBuf data) {
  }

  @Override
  public void writeData(FriendlyByteBuf data) {
  }

  @Override
  public CompoundTag getUpdateTag() {
    return this.saveWithFullMetadata();
  }

  @Override
  public Packet<ClientGamePacketListener> getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  @Override
  public void setChanged() {
    super.setChanged();
    if (level != null) {
      if (!level.isClientSide) {
        BCNetworkManager.sendBlockEntityUpdate(this, getBlockPos(), this::writeData);
      }
      level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
    }
  }

  /**
   * Marks the block entity for saving without sending it to the clients, for state that changes all the time and is
   * synced with its own small packet ({@link #setChanged()} sends the whole tag).
   */
  public void setChangedWithoutSync() {
    super.setChanged();
  }

  @Override
  public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
    if (cap == ForgeCapabilities.ENERGY && this.getBattery() != null) {
      var energy = this.getBattery();
      return LazyOptional.of(() -> energy).cast();
    }
    // Original pipes and hoppers reach every IInventory; machines with narrower rules answer before this.
    if (cap == ForgeCapabilities.ITEM_HANDLER && this instanceof Container container && !isRemoved()) {
      int index = side == null ? itemHandlers.length - 1 : side.ordinal();
      if (itemHandlers[index] == null || !itemHandlers[index].isPresent()) {
        itemHandlers[index] = LazyOptional.of(() -> container instanceof WorldlyContainer sided
          ? new SidedInvWrapper(sided, side) : new InvWrapper(container));
      }
      return itemHandlers[index].cast();
    }
    return super.getCapability(cap, side);
  }

  @Override
  public void invalidateCaps() {
    super.invalidateCaps();
    for (LazyOptional<IItemHandler> handler : itemHandlers) {
      if (handler != null) handler.invalidate();
    }
  }
}
