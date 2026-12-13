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
package com.peco2282.bcreborn.silicon.block.entity;

import com.peco2282.bcreborn.api.core.Position;
import com.peco2282.bcreborn.api.core.SafeTimeTracker;
import com.peco2282.bcreborn.api.power.ILaserTarget;
import com.peco2282.bcreborn.api.power.ILaserTargetBlock;
import com.peco2282.bcreborn.api.tiles.IControllable;
import com.peco2282.bcreborn.api.tiles.IHasWork;
import com.peco2282.bcreborn.common.LaserData;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.common.item.EnergyStorage;
import com.peco2282.bcreborn.silicon.SiliconBlockEntityTypes;
import com.peco2282.bcreborn.silicon.block.LaserBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.LinkedList;
import java.util.List;

public class LaserBlockEntity extends BuildCraftBlockEntity implements IHasWork, IControllable {

  private static final float LASER_OFFSET = 2.0F / 16.0F;
  private final SafeTimeTracker laserTickTracker = new SafeTimeTracker(10);
  private final SafeTimeTracker searchTracker = new SafeTimeTracker(100, 100);
  public LaserData laser = new LaserData();
  private ILaserTarget laserTarget;

  /** The table this laser powers, or null (GameTests). */
  public @org.jetbrains.annotations.Nullable ILaserTarget getLaserTarget() {
    return laserTarget;
  }

  public LaserBlockEntity(BlockPos pos, BlockState state) {
    super(SiliconBlockEntityTypes.LASER.get(), pos, state);
    this.setBattery(new EnergyStorage(10000, 250, 0));
  }

  /** The battery is set in the constructor and never removed, so it is never null here. */
  @Override
  public com.peco2282.bcreborn.common.item.EnergyStorage getBattery() {
    return java.util.Objects.requireNonNull(super.getBattery());
  }

  @Override
  public void initialize() {
    super.initialize();

    if (laser == null) {
      laser = new LaserData();
    }

    laser.isVisible = false;
    laser.head = new Position(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
    laser.tail = new Position(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
    laser.isGlowing = true;
  }

  /** Original {@code powerAverage}: the power sent in each of the last 100 ticks. */
  private final int[] powerHistory = new int[100];
  private int powerHistoryIndex;
  private int sentThisTick;

  /** The average power sent over the last 100 ticks (RF a tick). */
  public double getPowerAverage() {
    long sum = 0;
    for (int p : powerHistory) sum += p;
    return sum / (double) powerHistory.length;
  }

  /** Original {@code TileLaser.getTexture()}: laser_1 up to 10 RF/t, laser_2 up to 20, laser_3 up to 30, laser_4 above. */
  public static com.peco2282.bcreborn.common.LaserKind kindFor(double average) {
    if (average <= 10) return com.peco2282.bcreborn.common.LaserKind.Red;
    if (average <= 20) return com.peco2282.bcreborn.common.LaserKind.Yellow;
    if (average <= 30) return com.peco2282.bcreborn.common.LaserKind.Green;
    return com.peco2282.bcreborn.common.LaserKind.Blue;
  }

  @Override
  protected void tick(Level level, BlockPos pos, BlockState state) {
    laser.iterateTexture();

    if (level.isClientSide) {
      return;
    }
    powerHistory[powerHistoryIndex] = sentThisTick;
    powerHistoryIndex = (powerHistoryIndex + 1) % powerHistory.length;
    sentThisTick = 0;

    if (mode == Mode.Off) {
      removeLaser();
      return;
    }

    if (canFindTable()) {
      findTable();
    }

    if (!isValidTable()) {
      removeLaser();
      return;
    }

    if (getBattery().getEnergyStored() == 0) {
      removeLaser();
      return;
    }

    if (laser != null) {
      laser.isVisible = true;

      if (canUpdateLaser()) {
        updateLaser();
      }

      int maxPower = getMaxPowerSent();
      int powerToTransfer = getBattery().useEnergy(0, maxPower, true);

      if (powerToTransfer > 0) {
        laserTarget.receiveLaserEnergy(powerToTransfer);
        getBattery().useEnergy(0, powerToTransfer, false);
        onPowerSent(powerToTransfer);
      }
    }
  }

  protected int getMaxPowerSent() {
    return 40;
  }

  protected void onPowerSent(int power) {
    sentThisTick += power;
  }

  protected boolean canFindTable() {
    return searchTracker.markTimeIfDelay(getLevel());
  }

  protected boolean canUpdateLaser() {
    return laserTickTracker.markTimeIfDelay(getLevel());
  }

  protected boolean isValidTable() {
    if (laserTarget == null || laserTarget.isInvalidTarget()) {
      return false;
    }
    if (!laserTarget.requiresLaserEnergy()) {
      return false;
    }

    BlockEntity tile = getLevel().getBlockEntity(new BlockPos((int) laserTarget.getXCoord(), (int) laserTarget.getYCoord(), (int) laserTarget.getZCoord()));
    return tile == laserTarget;
  }

  /**
   * Original {@code TileLaser.findTable()}: the tables needing energy within 5 blocks in front of the laser head
   * (the box is cut at the laser's own plane on the side it faces), one of them at random.
   */
  public void findTable() {
    laserTarget = null;
    int minX = worldPosition.getX() - 5, maxX = worldPosition.getX() + 5;
    int minY = worldPosition.getY() - 5, maxY = worldPosition.getY() + 5;
    int minZ = worldPosition.getZ() - 5, maxZ = worldPosition.getZ() + 5;
    switch (getBlockState().getValue(LaserBlock.FACING)) {
      case WEST -> maxX = worldPosition.getX();
      case EAST -> minX = worldPosition.getX();
      case DOWN -> maxY = worldPosition.getY();
      case UP -> minY = worldPosition.getY();
      case NORTH -> maxZ = worldPosition.getZ();
      case SOUTH -> minZ = worldPosition.getZ();
    }
    minY = Math.max(minY, getLevel().getMinBuildHeight());
    maxY = Math.min(maxY, getLevel().getMaxBuildHeight() - 1);

    List<ILaserTarget> targets = new LinkedList<>();
    for (int y = minY; y <= maxY; y++) {
      for (int x = minX; x <= maxX; x++) {
        for (int z = minZ; z <= maxZ; z++) {
          BlockPos p = new BlockPos(x, y, z);
          if (getLevel().getBlockState(p).getBlock() instanceof ILaserTargetBlock
            && getLevel().getBlockEntity(p) instanceof ILaserTarget table && table.requiresLaserEnergy()) {
            targets.add(table);
          }
        }
      }
    }
    if (targets.isEmpty()) return;
    laserTarget = targets.get(getLevel().random.nextInt(targets.size()));
    updateLaser();
  }

  protected void updateLaser() {
    if (laserTarget == null) {
      return;
    }

    laser.head = new Position(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5);

    switch (getBlockState().getValue(LaserBlock.FACING)) {
      case DOWN -> laser.head.y -= LASER_OFFSET;
      case UP -> laser.head.y += LASER_OFFSET;
      case NORTH -> laser.head.z -= LASER_OFFSET;
      case SOUTH -> laser.head.z += LASER_OFFSET;
      case WEST -> laser.head.x -= LASER_OFFSET;
      case EAST -> laser.head.x += LASER_OFFSET;
    }

    // Original TileLaser.updateLaser(): the beam end dances over the table (a new random point every re-aim, 10
    // ticks) at 9/16 height, and its colour follows the power sent.
    var random = getLevel().random;
    laser.tail = new Position(laserTarget.getXCoord() + 0.475 + (random.nextFloat() - 0.5) / 5F,
      laserTarget.getYCoord() + 9F / 16F, laserTarget.getZCoord() + 0.475 + (random.nextFloat() - 0.5) / 5F);
    laser.kind = kindFor(getPowerAverage());
    laser.isVisible = true;

    sendNetworkUpdate();
  }

  protected void removeLaser() {
    if (laser.isVisible) {
      laser.isVisible = false;
      sendNetworkUpdate();
    }
  }

  protected void sendNetworkUpdate() {
    if (!getLevel().isClientSide) {
      getLevel().sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
  }

  @Override
  public void load(CompoundTag nbt) {
    super.load(nbt);
    if (nbt.contains("laser")) {
      laser.readTag(nbt.getCompound("laser"));
    }
  }

  @Override
  public void saveAdditional(CompoundTag nbt) {
    super.saveAdditional(nbt);
    CompoundTag laserNbt = new CompoundTag();
    laser.writeTag(laserNbt);
    nbt.put("laser", laserNbt);
  }

  @Override
  public void readData(FriendlyByteBuf stream) {
    super.readData(stream);
    laser.readData(stream);
  }

  @Override
  public void writeData(FriendlyByteBuf stream) {
    super.writeData(stream);
    laser.writeData(stream);
  }

  @Override
  public boolean hasWork() {
    return isValidTable() && getBattery().getEnergyStored() > 0;
  }

  @Override
  public AABB getRenderBoundingBox() {
    return new AABB(worldPosition).inflate(10);
  }

  @Override
  public Mode getControlMode() {
    return mode;
  }

  @Override
  public void setControlMode(Mode mode) {
    this.mode = mode;
  }

  @Override
  public boolean acceptsControlMode(Mode mode) {
    return mode == Mode.On || mode == Mode.Off;
  }
}
