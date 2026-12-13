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
package com.peco2282.bcreborn.core.block.entity;

import com.peco2282.bcreborn.api.power.IRedstoneEngine;
import com.peco2282.bcreborn.api.power.IRedstoneEngineReceiver;
import com.peco2282.bcreborn.common.ResourceBuilder;
import com.peco2282.bcreborn.common.block.entity.EngineBlockEntity;
import com.peco2282.bcreborn.core.CoreBlockEntityTypes;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

public class WoodEngineBlockEntity extends EngineBlockEntity<WoodEngineBlockEntity> implements IRedstoneEngine {
  private boolean hasSent;

  public WoodEngineBlockEntity(BlockPos pos, BlockState state) {
    super(CoreBlockEntityTypes.WOODEN_ENGINE.get(), pos, state);
    configureEnergy(1000, 10);
  }

  @Override
  protected ResourceBuilder getEngineResource() {
    return ResourceBuilder.core().addPath("wood_engine");
  }

  @Override
  public boolean isFuelable(ItemStack stack) {
    return false;
  }

  @Override
  public boolean isBurning() {
    return isRedstonePowered;
  }

  @Override
  protected void engineUpdate() {
    super.engineUpdate();
    // BuildCraft 7.1.27 の内部 RF 値をそのまま使用する。
    if (isRedstonePowered && getLevel().getGameTime() % 16 == 0) {
      energyStorage.generateEnergy(10, false);
    }
    heat = MIN_HEAT + (MAX_HEAT - MIN_HEAT) * (float) getEnergyLevel();
    EnergyStage stage = computeStageFromHeat(heat);
    if (stage != energyStage) {
      energyStage = stage;
      setChanged();
    }
  }

  @Override
  public void burning() {
    // 発電は engineUpdate、送電はピストンの伸長時に行う。
  }

  @Override
  public void updateProgress() {
    if (progressPart != 0 && progress >= 0.5f && !hasSent && isRedstonePowered) {
      hasSent = true;
      pushEnergyToNeighbor();
      setChanged();
    }
  }

  @Override
  protected void onPistonCycled() {
    hasSent = false;
  }

  /** Original TileEngineWood: only redstone engine receivers (and non-power pipes) take its pulses. */
  @Override
  public boolean isPoweredTile(Direction side) {
    return getReceiver(side) != null;
  }

  @Nullable
  private IEnergyStorage getReceiver() {
    return getReceiver(orientation);
  }

  @Nullable
  private IEnergyStorage getReceiver(Direction side) {
    if (level == null) return null;
    BlockEntity target = level.getBlockEntity(worldPosition.relative(side));
    Direction face = side.getOpposite();
    if (target instanceof IRedstoneEngineReceiver receiver && receiver.canConnectRedstoneEngine(face)) {
      return receiver;
    }
    // TileGenericPipe の木エンジン受け入れ条件。電力パイプは対象外。
    if (target instanceof PipeBlockEntity pipe && pipe.getTransportType() != PipeType.ENERGY) {
      return pipe.getCapability(ForgeCapabilities.ENERGY, face).resolve().orElse(null);
    }
    // Original PipePowerWood is an IRedstoneEngineReceiver: the pulse lets it pull from its other sources.
    if (target instanceof PipeBlockEntity pipe && pipe.getEnergyTransportModule() != null && pipe.getEnergyTransportModule().isSource()) {
      var module = pipe.getEnergyTransportModule();
      return new net.minecraftforge.energy.IEnergyStorage() {
        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
          return module.receiveFromOutside(face, maxReceive, simulate);
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
          return 0;
        }

        @Override
        public int getEnergyStored() {
          return module.getSourceEnergy();
        }

        @Override
        public int getMaxEnergyStored() {
          return 40960;
        }

        @Override
        public boolean canExtract() {
          return false;
        }

        @Override
        public boolean canReceive() {
          return true;
        }
      };
    }
    return null;
  }

  @Override
  protected boolean canPushEnergy() {
    IEnergyStorage receiver = getReceiver();
    return receiver != null && receiver.canReceive()
      && receiver.receiveEnergy(Math.min(10, getEnergyStored()), true) > 0;
  }

  @Override
  protected void pushEnergyToNeighbor() {
    if (level == null || level.isClientSide) return;
    IEnergyStorage receiver = getReceiver();
    if (receiver == null) {
      // Original TileEngineWood discards its entire pulse buffer if the
      // redstone-engine receiver disappears during an active piston stroke.
      energyStorage.clearEnergy();
      return;
    }
    int available = energyStorage.extractEnergy(10, true);
    int accepted = receiver.receiveEnergy(available, false);
    energyStorage.extractEnergy(accepted, false);
  }

  @Override
  public <C> LazyOptional<C> getCapability(Capability<C> cap, @Nullable Direction side) {
    // 外部のFE機械・木エネルギーパイプによる吸い出しを許可しない。
    if (cap == ForgeCapabilities.ENERGY) return LazyOptional.empty();
    return super.getCapability(cap, side);
  }

  @Override
  protected EnergyStage computeStageFromHeat(float h) {
    double energy = getEnergyLevel();
    if (energy < 0.33) return EnergyStage.BLUE;
    if (energy < 0.66) return EnergyStage.GREEN;
    if (energy < 0.75) return EnergyStage.YELLOW;
    return EnergyStage.RED;
  }

  @Override
  protected float getPistonSpeed() {
    if (!isActive()) return 0;
    if (level != null && !level.isClientSide) return Math.max(0.08f * getHeatLevel(), 0.01f);
    // Original TileEngineWood.getPistonSpeed() on the client: by the synced stage.
    return switch (energyStage) {
      case BLUE -> 0.01f;
      case GREEN -> 0.02f;
      case YELLOW -> 0.04f;
      case RED -> 0.08f;
      default -> 0;
    };
  }

  @Override
  public void load(CompoundTag tag) {
    super.load(tag);
    configureEnergy(1000, 10);
    hasSent = tag.getBoolean("woodHasSent");
  }

  @Override
  public void saveAdditional(CompoundTag tag) {
    super.saveAdditional(tag);
    tag.putBoolean("woodHasSent", hasSent);
  }

  /** Original {@code TileEngineWood.overridePipeConnection}: no pipe connects to a redstone engine. */
  @Override
  public ConnectOverride overridePipeConnection(com.peco2282.bcreborn.transport.pipe.PipeType type, net.minecraft.core.Direction with) {
    return ConnectOverride.DISCONNECT;
  }
}
