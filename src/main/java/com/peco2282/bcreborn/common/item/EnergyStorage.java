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
package com.peco2282.bcreborn.common.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.StringJoiner;

public class EnergyStorage implements IEnergyStorage {
  private int energy, maxEnergy, maxReceive, maxExtract;

  // デバッグ用
  private int lastTickReceived = 0;
  private int lastTickExtracted = 0;
  private int currentTickReceived = 0;
  private int currentTickExtracted = 0;
  private long lastUpdateTick = -1;

  public EnergyStorage(int maxEnergy, int maxReceive, int maxExtract) {
    this(maxEnergy, maxReceive, maxExtract, 0);
  }

  public EnergyStorage(int maxEnergy, int maxReceive, int maxExtract, int energy) {
    this.maxEnergy = maxEnergy;
    this.maxReceive = maxReceive;
    this.maxExtract = maxExtract;
    this.energy = energy;
  }

  private Runnable receiveListener = () -> {
  };

  /** Runs whenever energy is put in (original {@code TileBuildCraft.receiveEnergy} noted the time). */
  public void setReceiveListener(Runnable listener) {
    this.receiveListener = listener;
  }

  private void updateTick(long currentTick) {
    if (lastUpdateTick != currentTick) {
      lastTickReceived = currentTickReceived;
      lastTickExtracted = currentTickExtracted;
      currentTickReceived = 0;
      currentTickExtracted = 0;
      lastUpdateTick = currentTick;
    }
  }

  public int getLastTickReceived(long currentTick) {
    updateTick(currentTick);
    return lastTickReceived;
  }

  public int getLastTickExtracted(long currentTick) {
    updateTick(currentTick);
    return lastTickExtracted;
  }

  public void read(CompoundTag tag) {
    if (tag.contains("energy") && tag.contains("maxEnergy") && tag.contains("maxReceive") && tag.contains("maxExtract")
      && tag.getInt("maxEnergy") > 0) {
      this.energy = tag.getInt("energy");
      this.maxEnergy = tag.getInt("maxEnergy");
      this.maxReceive = tag.getInt("maxReceive");
      this.maxExtract = tag.getInt("maxExtract");
    }
  }

  public void write(CompoundTag tag) {
    tag.putInt("energy", this.energy);
    tag.putInt("maxEnergy", this.maxEnergy);
    tag.putInt("maxReceive", this.maxReceive);
    tag.putInt("maxExtract", this.maxExtract);
  }

  public int addEnergy(int minReceive, int maxReceive, boolean simulate) {
    int amountReceived = Math.min(maxReceive, maxEnergy - energy);

    if (amountReceived < minReceive) {
      return 0;
    }

    if (!simulate) {
      energy += amountReceived;
      currentTickReceived += amountReceived;
      if (amountReceived > 0) receiveListener.run();
    }

    return amountReceived;
  }

  public int useEnergy(int minExtract, int maxExtract, boolean simulate) {
    int amountExtracted = Math.min(maxExtract, energy);

    if (amountExtracted < minExtract) {
      return 0;
    }

    if (!simulate) {
      energy -= amountExtracted;
      currentTickExtracted += amountExtracted;
    }

    return amountExtracted;
  }

  public int receiveEnergy(int maxReceive, boolean simulate) {
    return addEnergy(0, Math.min(maxReceive, this.maxReceive), simulate);
  }

  public int extractEnergy(int maxExtract, boolean simulate) {
    return useEnergy(0, Math.min(maxExtract, this.maxExtract), simulate);
  }

  public int getEnergyStored() {
    return energy;
  }

  public int getMaxEnergyStored() {
    return maxEnergy;
  }

  @Override
  public boolean canExtract() {
    return energy > 0;
  }

  @Override
  public boolean canReceive() {
    return energy < maxEnergy;
  }

  public int getMaxEnergyReceive() {
    return maxReceive;
  }

  public int getMaxEnergyExtract() {
    return maxExtract;
  }

  public void setEnergy(int iEnergy) {
    energy = iEnergy;

    if (energy < 0) {
      energy = 0;
    } else if (energy > maxEnergy) {
      energy = maxEnergy;
    }
  }

  @Override
  public String toString() {
    return new StringJoiner(", ", EnergyStorage.class.getSimpleName() + "[", "]")
      .add("energy=" + energy)
      .add("maxEnergy=" + maxEnergy)
      .add("maxReceive=" + maxReceive)
      .add("maxExtract=" + maxExtract)
      .toString();
  }
}
