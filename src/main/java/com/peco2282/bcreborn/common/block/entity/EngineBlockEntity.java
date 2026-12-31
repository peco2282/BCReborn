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

import com.peco2282.bcreborn.api.energy.IEnergyHandler;
import com.peco2282.bcreborn.api.power.IRedstoneEngine;
import com.peco2282.bcreborn.api.tiles.IDebuggable;
import com.peco2282.bcreborn.common.ResourceBuilder;
import com.peco2282.bcreborn.common.block.EngineBlock;
import com.peco2282.bcreborn.common.energy.EngineEnergyStorage;
import com.peco2282.bcreborn.core.CoreConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public abstract class EngineBlockEntity<T extends BlockEntity>
  extends BuildCraftBlockEntity
  implements IEnergyHandler, IDebuggable, com.peco2282.bcreborn.api.transport.IPipeConnection {
  public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
  public static final float MIN_HEAT = 20;
  public static final float IDEAL_HEAT = 100;
  public static final float MAX_HEAT = 250;
  /** Original {@code checkOrientation}: set on load and on a neighbour change; the engine then turns to a receiver. */
  private boolean checkOrientation = true;
  public boolean isRedstonePowered = false;
  public float progress;
  /** Original {@code currentOutput}: RF per tick a burning engine makes, shown in the engine ledger. */
  public int currentOutput;
  public float heat = MIN_HEAT;
  public EnergyStage energyStage = EnergyStage.BLUE;
  public Direction orientation = Direction.UP;
  // ピストンアニメーション用
  public float pistonProgress = 0.0f;
  public float prevPistonProgress = 0.0f;
  // Forge Energy capability
  protected EngineEnergyStorage<?> energyStorage;
  protected LazyOptional<IEnergyStorage> energyCap;
  protected int progressPart = 0;
  protected boolean isActive = false;
  private boolean isPumping = false; // Used for SMP synch

  public EngineBlockEntity(BlockEntityType<T> p_155228_, BlockPos p_155229_, BlockState p_155230_) {
    super(p_155228_, p_155229_, p_155230_);
    // デフォルト（サブクラスで上書き推奨）
    this.energyStorage = new EngineEnergyStorage<>(this).setMaxEnergy(20000).setMaxExtract(80);
    this.energyCap = LazyOptional.of(() -> new EngineEnergyView(this.energyStorage));
  }

  protected static int getBurningTime(ItemStack stack) {
    if (stack.isEmpty()) {
      return 0;
    }
    return ForgeHooks.getBurnTime(stack, null);
  }

  public Direction getOrientation() {
    orientation = getBlockState().getValue(EngineBlock.FACING);
    return orientation;
  }

  public EnergyStage getEnergyStage() {
    return energyStage;
  }

  protected abstract ResourceBuilder getEngineResource();

  public boolean isActive() {
    return isActive;
  }

  /**
   * Original {@code TileEngineBase.isActive()}: whether the engine may pump and send its stored power. It is true
   * for every engine (Iron: not while cooling down after losing its signal), so an engine whose fuel ran out still
   * empties its buffer. {@link #isActive()} is the burning flag shown on the block.
   */
  protected boolean canSendPower() {
    return true;
  }

  /** Original {@code TileEngineBase.overridePipeConnection}: no item or fluid pipe on the output face. */
  @Override
  public ConnectOverride overridePipeConnection(com.peco2282.bcreborn.transport.pipe.PipeType type, Direction with) {
    if (type == com.peco2282.bcreborn.transport.pipe.PipeType.ENERGY) return ConnectOverride.DEFAULT;
    Direction facing = getBlockState().hasProperty(EngineBlock.FACING) ? getBlockState().getValue(EngineBlock.FACING) : orientation;
    return with == facing ? ConnectOverride.DISCONNECT : ConnectOverride.DEFAULT;
  }

  public void setActive(boolean active) {
    if (isActive == active) return;
    isActive = active;
    setChanged();
    if (!getLevel().isClientSide) {
      BlockState state = getLevel().getBlockState(worldPosition);
      if (state.hasProperty(EngineBlock.ACTIVE)) {
        getLevel().setBlock(worldPosition, state.setValue(EngineBlock.ACTIVE, active), 3);
      }
    }
    if (isActive) onActivated();
    else onDeactivated();
  }

  public abstract boolean isFuelable(ItemStack stack);

  public abstract boolean isBurning();

  public abstract void updateProgress();

  public boolean isOverheated() {
    return energyStage.isOverheated();
  }


  /**
   * Original {@code TileEngineBase.overheat()}: the engine stops pumping and, if engines may explode, blows up.
   * Otherwise it stays overheated (losing 50 RF a tick) until a player resets it with a wrench.
   */
  public void overheat() {
    setPumping(false);
    if (CoreConfig.isCanEnginesExplode()) {
      explode();
    }
  }

  /**
   * A wrench used on the engine (server side). By default a player resets an overheated engine
   * ({@link #resetOverheat()}); otherwise the block turns the engine.
   *
   * @return whether the wrench was used up by the engine, so the block must not turn it
   */
  public boolean onWrenched(Player player) {
    return !(player instanceof net.minecraftforge.common.util.FakePlayer) && resetOverheat();
  }

  /**
   * Original {@code TileEngineBase.onBlockActivated()} with a wrench: a player (not a fake player) takes an
   * overheated engine back to the stage its heat gives.
   *
   * @return whether the engine was overheated and is reset
   */
  public boolean resetOverheat() {
    if (!isOverheated()) return false;
    energyStage = computeStageFromHeat(heat);
    setChanged();
    return true;
  }

  public void explode() {
    if (!getLevel().isClientSide) {
      getLevel().explode(null, worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D, 3.0F, Level.ExplosionInteraction.BLOCK);
      getLevel().removeBlock(worldPosition, false);
    }
  }

  public abstract void burning();

  public void onActivated() {
  }

  public void onDeactivated() {
  }

  @Override
  protected void tick(Level level, BlockPos pos, BlockState state) {
    if (level.isClientSide) {
      // Original TileEngineBase client loop: the client animates on its own from the synced pumping flag and
      // stage; the server never overwrites the piston position (that made the piston jump).
      if (progressPart != 0) {
        progress += getPistonSpeed();
        if (progress > 1) {
          progressPart = 0;
          progress = 0;
        }
      } else if (this.isPumping) {
        progressPart = 1;
      }
      updatePistonProgress();
      return;
    }

    // サーバーサイドのみ: BlockState の FACING から orientation を同期
    if (state.hasProperty(EngineBlock.FACING)) {
      orientation = state.getValue(EngineBlock.FACING);
    }
    // Original updateEntity(): when the output face has no receiver any more, turn to one (pipes first).
    if (checkOrientation) {
      checkOrientation = false;
      if (!isPoweredTile(orientation)) switchOrientation(true);
    }

    if (isOverheated()) {
      if (energyStorage != null) {
        energyStorage.loseEnergy(50);
      }
      updateHeatAndStage(false);
      return;
    }

    // 基本ループ
    checkRedstonePower();
    engineUpdate();

    boolean burning = isBurning();
    // サーバーサイドでの isActive 同期
    if (burning != isActive) {
      setActive(burning);
    }

    if (burning) burning();

    // 温度の更新と段階計算 (木エンジンなどは独自の updateHeatAndStage を持つ場合があるが、基本はこれ)
    if (!(this instanceof IRedstoneEngine)) updateHeatAndStage(burning);
    // Original updateEntity(): the tick in which the engine overheats ends here, so it neither pumps nor sends power.
    if (isOverheated() || isRemoved()) return;

    // ピストンロジック (TileEngineBase.updateEntity より)
    if (progressPart != 0) {
      progress += getPistonSpeed();

      if (progress > 0.5f && progressPart == 1) {
        progressPart = 2;
      } else if (progress >= 1) {
        progress = 0;
        progressPart = 0;
        onPistonCycled(); // サイクル完了時の処理
      }
    } else if (isRedstonePowered && canSendPower()) {
      // 実際には出力先があるかどうかのチェックが必要
      // Original: the piston only starts with a receiver there, and clients only see it move while power goes out.
      boolean hasReceiver = isPoweredTile(orientation);
      if (hasReceiver) progressPart = 1;
      setPumping(hasReceiver && canPushEnergy());
    } else {
      setPumping(false);
    }

    updateProgress();

    // TileEngineBase sends stored power every active tick. Wood engines retain
    // their special one-pulse-per-stroke behaviour in WoodEngineBlockEntity.
    if (!isRedstonePowered) {
      currentOutput = 0;
    } else if (!(this instanceof IRedstoneEngine) && canSendPower()) {
      pushEnergyToNeighbor();
    }

    // ピストンアニメーション更新
    updatePistonProgress();

  }

  /**
   * Called on the server when a piston stroke completes. Ordinary engines send power every active tick
   * (original {@code sendPower()}), so there is nothing to do here; the redstone engine overrides it.
   */
  protected void onPistonCycled() {
  }

  /** Original {@code getPowerToExtract() > 0}: there is power to send and the receiver has room for it. */
  protected boolean canPushEnergy() {
    return getPowerToExtract() > 0;
  }

  /** Original {@code getPowerToExtract()}: what the receiver would take of what the engine may send now. */
  private int getPowerToExtract() {
    if (level == null || energyStorage == null) return 0;
    int available = Math.min(energyStorage.getEnergyStored(), Math.min(energyStorage.getMaxExtract(), getCurrentOutputLimit()));
    if (available <= 0) return 0;
    BlockEntity target = level.getBlockEntity(worldPosition.relative(orientation));
    if (target == null) return 0;
    if (target instanceof EngineBlockEntity<?> engine) {
      return engine.receiveEnergyFromEngine(orientation.getOpposite(), available, true);
    }
    return target.getCapability(ForgeCapabilities.ENERGY, orientation.getOpposite())
      .map(storage -> storage.receiveEnergy(available, true)).orElse(0);
  }

  /**
   * The stored energy changed: saved with the chunk, but not sent to clients (original TileEngineBase only sent an
   * update when the stage or the pumping flag changed; the GUI reads the energy through its menu).
   */
  public void markEnergyChanged() {
    if (level != null) net.minecraft.world.level.block.entity.BlockEntity.setChanged(level, worldPosition, getBlockState());
  }

  /** A neighbour changed: check the output face on the next tick (original onNeighborUpdate). */
  public void onNeighborChanged() {
    checkOrientation = true;
  }

  /**
   * Original {@code isPoweredTile}: the neighbour on {@code side} takes power from this engine. Another engine takes
   * it through its back face ({@code IEngine.canReceiveFromEngine}), anything else through an energy receiver.
   */
  public boolean isPoweredTile(Direction side) {
    if (level == null) return false;
    BlockEntity be = level.getBlockEntity(worldPosition.relative(side));
    if (be == null) return false;
    if (be instanceof EngineBlockEntity<?> engine) return engine.getBlockState().getValue(EngineBlock.FACING) == side;
    // Original PipePowerWood.canConnectEnergy() is true on every side; its connection follows the engine's facing.
    if (be instanceof com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity pipe) {
      var module = pipe.getEnergyTransportModule();
      if (module != null && !pipe.hasPipePluggable(side.getOpposite())) return module.isSource();
      // Every other pipe that uses power (Wood, Emerald, Obsidian, Stripes), a power adapter and a robot station.
      return pipe.getCapability(ForgeCapabilities.ENERGY, side.getOpposite()).isPresent();
    }
    // Original canConnectEnergy(): a machine with a battery counts, also while the battery is full.
    return be.getCapability(ForgeCapabilities.ENERGY, side.getOpposite())
      .map(storage -> be instanceof BuildCraftBlockEntity || storage.canReceive()).orElse(false);
  }

  /** Original {@code switchOrientation}: turn to the next face with a receiver, pipes first if asked. */
  public boolean switchOrientation(boolean preferPipe) {
    return preferPipe && switchOrientationDo(true) || switchOrientationDo(false);
  }

  private boolean switchOrientationDo(boolean pipesOnly) {
    for (int i = orientation.ordinal() + 1; i <= orientation.ordinal() + 6; i++) {
      Direction side = Direction.values()[i % 6];
      if (pipesOnly && !(level.getBlockEntity(worldPosition.relative(side))
        instanceof com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity)) continue;
      if (isPoweredTile(side)) {
        orientation = side;
        BlockState state = getBlockState();
        if (state.hasProperty(EngineBlock.FACING) && state.getValue(EngineBlock.FACING) != side) {
          level.setBlock(worldPosition, state.setValue(EngineBlock.FACING, side), 3);
        }
        setChanged();
        return true;
      }
    }
    return false;
  }

  /**
   * Original {@code IEngine.receiveEnergyFromEngine}: an engine takes power from the engine behind it, up to its free
   * capacity.
   */
  public int receiveEnergyFromEngine(Direction from, int amount, boolean simulate) {
    if (energyStorage == null || from != orientation.getOpposite()) return 0;
    int space = energyStorage.getMaxEnergyStored() - energyStorage.getEnergyStored();
    int accepted = Math.max(0, Math.min(amount, space));
    if (!simulate && accepted > 0) energyStorage.generateEnergy(accepted, false);
    return accepted;
  }

  protected final void setPumping(boolean active) {
    if (this.isPumping == active) return;
    this.isPumping = active;
    setChanged();
  }

  protected void engineUpdate() {
    // デフォルトのエネルギー減少処理
    if (!isRedstonePowered) {
      energyStorage.loseEnergy(10);
    }
  }

  /**
   * Original {@code TileEngineBase.getPistonSpeed()}: on the server it follows the heat, on the client the synced
   * stage (0.02 / 0.04 / 0.08 / 0.16).
   */
  protected float getPistonSpeed() {
    if (level != null && !level.isClientSide) {
      return Math.max(0.16f * getHeatLevel(), 0.01f);
    }
    return switch (energyStage) {
      case BLUE -> 0.02f;
      case GREEN -> 0.04f;
      case YELLOW -> 0.08f;
      case RED -> 0.16f;
      default -> 0;
    };
  }

  protected void updatePistonProgress() {
    prevPistonProgress = pistonProgress;
    pistonProgress = progress;
  }

  public float getPistonProgress(float partialTick) {
    if (progressPart == 0) {
      return 0;
    }
    float interpolated = Mth.lerp(partialTick, prevPistonProgress, pistonProgress);
    // 0.0 -> 0.5 -> 1.0 -> 0.5 -> 0.0 の周期にするために 2倍して 1.0 で折り返す
    // progress が 0.0 ~ 1.0 の範囲で動くとき、以下の式で 0.0 ~ 1.0 ~ 0.0 になる
    if (interpolated > 0.5f) {
      return (1.0f - interpolated) * 2f;
    } else {
      return interpolated * 2f;
    }
  }

  public void checkRedstonePower() {
    boolean powered = getLevel().hasNeighborSignal(getBlockPos());
    if (isRedstonePowered != powered) {
      isRedstonePowered = powered;
      setChanged();
    }
  }

  protected void updateHeatAndStage(boolean burning) {
    // TileEngineBase.updateHeat(): ordinary engines derive heat directly from
    // their internal energy buffer. Combustion engines override this method.
    heat = MIN_HEAT + (MAX_HEAT - MIN_HEAT) * (float) getEnergyLevel();
    applyStage();
  }

  /**
   * Original {@code TileEngineBase.getEnergyStage()}: the stage follows the heat, except that an overheated engine
   * stays overheated until it is reset with a wrench ({@link #resetOverheat()}).
   */
  protected final void applyStage() {
    if (energyStage == EnergyStage.OVERHEAT) return;
    EnergyStage newStage = computeStageFromHeat(heat);
    if (newStage != energyStage) {
      energyStage = newStage;
      if (energyStage == EnergyStage.OVERHEAT) {
        overheat();
      }
      setChanged();
    }
  }

  public float getHeatLevel() {
    return (heat - MIN_HEAT) / (MAX_HEAT - MIN_HEAT);
  }

  public double getEnergyLevel() {
    return (double) getEnergyStored() / (double) getMaxEnergyStored();
  }

  protected EnergyStage computeStageFromHeat(float h) {
    float heatLevel = (h - MIN_HEAT) / (MAX_HEAT - MIN_HEAT);
    if (heatLevel < 0.25f) {
      return EnergyStage.BLUE;
    } else if (heatLevel < 0.5f) {
      return EnergyStage.GREEN;
    } else if (heatLevel < 0.75f) {
      return EnergyStage.YELLOW;
    } else if (heatLevel < 1f) {
      return EnergyStage.RED;
    } else {
      return EnergyStage.OVERHEAT;
    }
  }

  protected float getOutputMultiplier() {
    return 1.0f;
  }

  /** Maximum power emitted per tick, matching TileEngineBase's output limit. */
  protected int getCurrentOutputLimit() {
    return energyStorage == null ? 0 : energyStorage.getMaxExtract();
  }

  public int getEnergyStored() {
    return energyStorage != null ? energyStorage.getEnergyStored() : 0;
  }

  // GUI 用: 最大エネルギー容量の公開
  public int getMaxEnergyStored() {
    return energyStorage != null ? energyStorage.getMaxEnergyStored() : 0;
  }

  protected void pushEnergyToNeighbor() {
    if (level == null || level.isClientSide || !isPoweredTile(orientation)) return;
    int toSend = getPowerToExtract();
    setPumping(toSend > 0);
    if (toSend <= 0) return;
    BlockEntity target = level.getBlockEntity(worldPosition.relative(orientation));
    if (target == null) return;
    int accepted = target instanceof EngineBlockEntity<?> engine
      ? engine.receiveEnergyFromEngine(orientation.getOpposite(), toSend, false)
      : target.getCapability(ForgeCapabilities.ENERGY, orientation.getOpposite())
        .map(storage -> storage.receiveEnergy(toSend, false)).orElse(0);
    if (accepted > 0) energyStorage.extractEnergy(accepted, false);
  }

  // サブクラス用：容量と最大出力量を調整
  protected void configureEnergy(int maxEnergy, int maxExtract) {
    if (this.energyStorage != null) {
      this.energyStorage.setMaxEnergy(maxEnergy).setMaxExtract(maxExtract);
    }
  }

  @Override
  public void load(CompoundTag data) {
    super.load(data);
    if (data.contains("isActive")) {
      isActive = data.getBoolean("isActive");
    }
    if (data.contains("isPumping")) {
      isPumping = data.getBoolean("isPumping");
    }

    orientation = Direction.values()[data.getByte("orientation")];
    // The client runs its own piston animation; update packets must not reset it.
    if (level == null || !level.isClientSide) {
      progress = data.getFloat("progress");
      progressPart = data.getInt("progressPart");
    }
    heat = data.getFloat("heat");
    if (data.contains("clientStage")) {
      energyStage = EnergyStage.VALUES[data.getByte("clientStage")];
    }
    if (data.contains("engineEnergy")) {
      energyStorage.readTag(data.getCompound("engineEnergy"));
    }
  }

  /** Original description packet: a client that starts to track the engine gets its stage too. */
  @Override
  public CompoundTag getUpdateTag() {
    CompoundTag tag = super.getUpdateTag();
    tag.putByte("clientStage", (byte) energyStage.ordinal());
    return tag;
  }

  @Override
  public void saveAdditional(CompoundTag data) {
    super.saveAdditional(data);
    data.putBoolean("isActive", isActive);
    data.putBoolean("isPumping", isPumping);

    data.putByte("orientation", (byte) orientation.ordinal());
    data.putFloat("progress", progress);
    data.putInt("progressPart", progressPart);
    data.putFloat("heat", heat);
    if (energyStorage != null) {
      CompoundTag tag = new CompoundTag();
      energyStorage.writeTag(tag);
      data.put("engineEnergy", tag);
    }
  }

  @Override
  public void readData(FriendlyByteBuf stream) {
    int flags = stream.readUnsignedByte();
    energyStage = EnergyStage.values()[flags & 0x07];
    isPumping = (flags & 0x08) != 0;
    isRedstonePowered = (flags & 0x10) != 0;
    isActive = (flags & 0x20) != 0;

    orientation = Direction.values()[stream.readByte()];
  }

  @Override
  public void writeData(FriendlyByteBuf stream) {
    int flags = energyStage.ordinal();
    if (isPumping) flags |= 0x08;
    if (isRedstonePowered) flags |= 0x10;
    if (isActive) flags |= 0x20;
    stream.writeByte(flags);

    stream.writeByte(orientation.ordinal());
  }

  @Override
  public <C> LazyOptional<C> getCapability(Capability<C> cap, @Nullable Direction side) {
    if (cap == ForgeCapabilities.ENERGY) {
      // Original canConnectEnergy / getEnergyStored(from): only the output face, and nothing can be pulled out.
      Direction facing = getBlockState().hasProperty(EngineBlock.FACING) ? getBlockState().getValue(EngineBlock.FACING) : orientation;
      return side == null || side == facing ? energyCap.cast() : LazyOptional.empty();
    }
    return super.getCapability(cap, side);
  }

  @Override
  public void getDebugInfo(List<String> info, Direction side, ItemStack debugger, Player player) {
    info.add("Engine Info:");
    info.add("  Stage      : " + energyStage.name());
    info.add(String.format("  Heat       : %.1f / %.1f", heat, MAX_HEAT));
    info.add("  Active     : " + isActive);
    info.add("  Powered    : " + isRedstonePowered);
    info.add(String.format("  Storage    : %d / %d RF", energyStorage.getEnergyStored(), energyStorage.getMaxEnergyStored()));
    info.add(String.format("  Generated  : %d RF/tick (%d RF/s)", energyStorage.getLastTickGenerated(), energyStorage.getLastTickGenerated() * 20));
    info.add(String.format("  Extracted  : %d RF/tick (%d RF/s)", energyStorage.getLastTickExtracted(), energyStorage.getLastTickExtracted() * 20));
    info.add(String.format("  Multiplier : %.2f", getOutputMultiplier()));
  }

  public enum EnergyStage {
    BLUE, GREEN, YELLOW, RED, OVERHEAT;
    public static final EnergyStage[] VALUES = values();

    public boolean isOverheated() {
      return this == OVERHEAT;
    }
  }

  /** What the engine shows outside: its stored power, nothing to put in and nothing to pull out. */
  private record EngineEnergyView(IEnergyStorage storage) implements IEnergyStorage {
    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
      return 0;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
      return 0;
    }

    @Override
    public int getEnergyStored() {
      return storage.getEnergyStored();
    }

    @Override
    public int getMaxEnergyStored() {
      return storage.getMaxEnergyStored();
    }

    @Override
    public boolean canExtract() {
      return false;
    }

    @Override
    public boolean canReceive() {
      return false;
    }
  }

  /** The engine's own buffer (tests and the engine GUI). */
  public com.peco2282.bcreborn.common.energy.EngineEnergyStorage<?> getEngineStorage() {
    return energyStorage;
  }
}
