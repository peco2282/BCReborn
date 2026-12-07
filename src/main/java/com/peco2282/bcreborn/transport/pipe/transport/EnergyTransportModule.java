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
package com.peco2282.bcreborn.transport.pipe.transport;

import org.jetbrains.annotations.Nullable;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.Arrays;

/**
 * オリジナル BuildCraft 1.7.10 の PipeTransportPower に沿ったエネルギー輸送モジュール。
 * <p>
 * 設計方針:
 * - 各方向に internalPower（現tick）と internalNextPower（次tick）のダブルバッファを持つ（double精度）。
 * - powerQuery（現tick需要）と nextPowerQuery（次tick需要）で需要を1tick遅延集計する。
 * - tick ごとに internalPower を比例配分して隣接パイプ/機械へ送電する。
 * - powerResistance による損失計算を receiveEnergy 時に適用する。
 * - displayPower は移動平均（10tick）でクライアント表示用に保持する。
 * - maxPower を超えた場合はオーバーロードとしてカウントする。
 * - 全エネルギー転送はこのモジュールが一元管理する（Behaviour の transferEnergy() は使用しない）。
 */
public class EnergyTransportModule {

  private static final int OVERLOAD_TICKS = 60;
  private static final int AVERAGE_WINDOW = 10;

  private final PipeBlockEntity pipe;
  private final int[][] powerHistory = new int[6][AVERAGE_WINDOW];
  // 抵抗値（損失率）— PipeMaterial から初期化
  private final float powerResistance;
  // ダブルバッファ: 現tick / 次tick（double精度でoriginalに合わせる）
  private final double[] internalPower = new double[6];
  private final double[] internalNextPower = new double[6];
  public int[] nextPowerQuery = new int[6];
  // クライアント表示用移動平均（10tick窓）
  public short[] displayPower = new short[6];
  // 需要バッファ: 現tick / 次tick
  private int[] powerQuery = new int[6];
  private int historyIndex = 0;
  // オーバーロードカウンタ
  private int overload = 0;
  // 最大容量 (RF/tick) — PipeMaterial から初期化
  private int maxPower;
  // 最後にステップした worldTime（同一tick内の二重ステップ防止）
  private long currentDate = Long.MIN_VALUE;

  // デバッグ用: 直近1tickで送電されたエネルギー量
  private double lastTickSent = 0;
  private double lastTickReceived = 0;
  private double currentTickSent = 0;
  private double currentTickReceived = 0;

  public EnergyTransportModule(PipeBlockEntity pipe) {
    this(pipe, pipe.getPipeMaterial());
  }

  public EnergyTransportModule(PipeBlockEntity pipe, PipeMaterial material) {
    this.pipe = pipe;
    this.maxPower = material.getEnergyTransferRate();
    this.powerResistance = material.getPowerResistance();
  }

  // ---- 公開API ----

  /**
   * 毎tick呼び出されるメインロジック。
   * PipeBlockEntity.tick() から呼ぶこと。
   * Behaviour の transferEnergy() は呼ばないこと（責務重複を避けるため）。
   */
  public void tick(Level level, BlockPos pos) {
    if (level.isClientSide) return;

    step(level);

    double[] transferred = new double[6];

    // 1. internalPower を隣接へ比例配分して送電
    currentTickSent = 0;
    currentTickReceived = 0;

    boolean[] receivers = new boolean[6];
    for (Direction dir : Direction.values()) {
      if (!canTransfer(dir)) continue;
      IEnergyStorage plugged = pluggableReceiver(dir);
      if (plugged != null) {
        receivers[dir.ordinal()] = plugged.canReceive();
        continue;
      }
      BlockPos neighborPos = pos.relative(dir);
      if (!level.isLoaded(neighborPos)) continue;
      BlockEntity neighbor = level.getBlockEntity(neighborPos);
      if (neighbor instanceof PipeBlockEntity other && other.getTransportType() == PipeType.ENERGY) {
        receivers[dir.ordinal()] = other.getEnergyTransportModule() != null;
      } else if (neighbor != null) {
        IEnergyStorage handler = neighbor.getCapability(ForgeCapabilities.ENERGY, dir.getOpposite()).resolve().orElse(null);
        receivers[dir.ordinal()] = handler != null && handler.canReceive();
      }
    }
    for (int i = 0; i < 6; i++) {
      if (internalPower[i] <= 0) continue;

      int currentQuerySum = 0;
      for (int j = 0; j < 6; j++) {
        if (j != i && receivers[j] && powerQuery[j] > 0) {
          currentQuerySum += powerQuery[j];
        }
      }
      if (currentQuerySum <= 0) continue;
      double toDistribute = internalPower[i];
      for (int j = 0; j < 6; j++) {
        if (j == i || !receivers[j] || powerQuery[j] <= 0 || toDistribute <= 0) continue;

        Direction outDir = Direction.from3DDataValue(j);
        IEnergyStorage plugged = pluggableReceiver(outDir);
        if (plugged != null) {
          if (!pipe.isOutputOpen(outDir)) continue; // original valve
          double pluggedShare = Math.min(toDistribute * powerQuery[j] / (double) currentQuerySum, toDistribute);
          currentQuerySum -= powerQuery[j];
          int accepted = plugged.receiveEnergy((int) pluggedShare, false);
          internalPower[i] -= accepted;
          toDistribute -= accepted;
          currentTickSent += accepted;
          transferred[i] += accepted;
          transferred[j] += accepted;
          continue;
        }
        BlockPos neighborPos = pos.relative(outDir);
        if (!level.isLoaded(neighborPos)) continue;
        if (!pipe.isOutputOpen(outDir)) continue; // original valve

        BlockEntity be = level.getBlockEntity(neighborPos);
        if (be == null) continue;

        // 比例配分量を計算（double精度）
        double share = Math.min(
          toDistribute * powerQuery[j] / (double) currentQuerySum,
          toDistribute
        );

        currentQuerySum -= powerQuery[j];
        if (be instanceof PipeBlockEntity neighborPipe
          && neighborPipe.getTransportType() == PipeType.ENERGY) {
          // 隣接エネルギーパイプへ転送
          EnergyTransportModule neighborModule = neighborPipe.getEnergyTransportModule();
          if (neighborModule != null) {
            double accepted = neighborModule.receiveEnergy(outDir.getOpposite(), share);
            internalPower[i] -= accepted;
            toDistribute -= accepted;
            currentTickSent += accepted;
            transferred[i] += accepted;
            transferred[j] += accepted;
          }
        } else {
          // 一般機械（IEnergyStorage）へ転送
          Direction incomingFace = outDir.getOpposite();
          //noinspection DataFlowIssue
          IEnergyStorage handler = be.getCapability(ForgeCapabilities.ENERGY, incomingFace).resolve().orElse(null);
          //noinspection ConstantValue
          if (handler != null && handler.canReceive()) {
            int iShare = (int) share;
            int accepted = handler.receiveEnergy(iShare, false);
            internalPower[i] -= accepted;
            toDistribute -= accepted;
            currentTickSent += accepted;
            transferred[i] += accepted;
            transferred[j] += accepted;
          }
        }
      }
    }

    // 2. displayPower 更新（移動平均）
    for (int i = 0; i < 6; i++) {
      powerHistory[i][historyIndex] = (int) Math.ceil(transferred[i]);
    }
    historyIndex = (historyIndex + 1) % AVERAGE_WINDOW;

    short highestPower = 0;
    for (int i = 0; i < 6; i++) {
      int sum = 0;
      for (int k = 0; k < AVERAGE_WINDOW; k++) {
        sum += powerHistory[i][k];
      }
      displayPower[i] = (short) Math.min(Short.MAX_VALUE, Math.round(sum / (double) AVERAGE_WINDOW));
      if (displayPower[i] > highestPower) highestPower = displayPower[i];
    }

    // 3. オーバーロード判定
    if (highestPower > maxPower * 0.95f) {
      overload = Math.min(overload + 1, OVERLOAD_TICKS);
    } else {
      overload = Math.max(overload - 1, 0);
    }

    // 4. 隣接機械から需要を収集（次tick用）
    for (Direction dir : Direction.values()) {
      if (!canTransfer(dir)) continue;
      IEnergyStorage plugged = pluggableReceiver(dir);
      if (plugged != null) {
        if (plugged.canReceive()) {
          int request = plugged.receiveEnergy(maxPower, true);
          if (request > 0) {
            requestEnergy(dir, request);
          }
        }
        continue;
      }
      BlockPos neighborPos = pos.relative(dir);
      if (!level.isLoaded(neighborPos)) continue;

      BlockEntity be = level.getBlockEntity(neighborPos);
      if (be == null) continue;

      // 隣接エネルギーパイプは需要収集対象外（パイプ間は requestEnergy で伝播）
      if (be instanceof PipeBlockEntity neighborPipe
        && neighborPipe.getTransportType() == PipeType.ENERGY) {
        continue;
      }

      Direction incomingFace = dir.getOpposite();
      //noinspection DataFlowIssue
      IEnergyStorage handler = be.getCapability(ForgeCapabilities.ENERGY, incomingFace).resolve().orElse(null);
      //noinspection ConstantValue
      if (handler != null) {
        if (handler.canReceive()) {
          // 機械が受け入れ可能な最大量を問い合わせる
          // パイプの転送上限までの需要を問い合わせる。
          int request = handler.receiveEnergy(maxPower, true); // simulate
          if (request > 0) {
            requestEnergy(dir, request);
          }
        }
      }
    }

    // 各面には、その面自身を除く需要だけを伝える。架空の需要は生成しない。
    for (int i = 0; i < 6; i++) {
      long query = 0;
      for (int j = 0; j < 6; j++) {
        if (j != i && canTransfer(Direction.from3DDataValue(j))) query += powerQuery[j];
      }
      int request = (int) Math.min(query, maxPower);
      Direction dir = Direction.from3DDataValue(i);
      if (!canTransfer(dir)) continue;
      BlockPos neighborPos = pos.relative(dir);
      if (request <= 0 || !level.isLoaded(neighborPos)) continue;
      if (level.getBlockEntity(neighborPos) instanceof PipeBlockEntity neighbor
        && neighbor.getTransportType() == PipeType.ENERGY
        && neighbor.getEnergyTransportModule() != null) {
        neighbor.getEnergyTransportModule().requestEnergy(dir.getOpposite(), request);
      }
    }
    pipe.setChanged();
  }

  /**
   * 外部（エンジン等）またはパイプからエネルギーを受け取る。
   * powerResistance による損失を適用してから internalNextPower に積む。
   *
   * @param from   エネルギーが入ってきた方向
   * @param amount 受け取るRF量（double精度）
   * @return 消費した入力RF量（損失前）
   */
  public double receiveEnergy(Direction from, double amount) {
    if (!canTransfer(from) || amount <= 0 || !Double.isFinite(amount)) return 0;
    if (!pipe.isInputOpen(from)) return 0; // original valve
    int side = from.get3DDataValue();

    Level level = pipe.getLevel();
    if (level != null) {
      step(level);
    }

    double actualInput = receivableEnergy(from, amount);
    internalNextPower[side] = Math.min(maxPower, internalNextPower[side] + actualInput * (1.0 - powerResistance));
    currentTickReceived += actualInput;
    if (actualInput > 0) pipe.setChanged();
    return actualInput;
  }

  /** No stepping or other mutation: SIMULATE observes the buffer EXECUTE will use. */
  public double receivableEnergy(Direction from, double amount) {
    if (!canTransfer(from) || amount <= 0 || !Double.isFinite(amount)) return 0;
    double efficiency = 1.0 - powerResistance;
    if (efficiency <= 0) return 0;
    Level level = pipe.getLevel();
    boolean newTick = level != null && currentDate != level.getGameTime();
    double stored = newTick ? 0 : internalNextPower[from.get3DDataValue()];
    return Math.max(0, Math.min(amount, (maxPower - stored) / efficiency));
  }

  /**
   * int版 receiveEnergy（外部capability経由用）。
   */
  public int receiveEnergy(Direction from, int amount) {
    return receiveEnergy(from, amount, false);
  }

  public int receiveEnergy(Direction from, int amount, boolean simulate) {
    int accepted = (int) receivableEnergy(from, amount);
    // Commit only whole input FE, so fractional space cannot create uncharged power.
    if (!simulate && accepted > 0) receiveEnergy(from, (double) accepted);
    return accepted;
  }

  /**
   * 需要を登録する（次tick用）。
   * 隣接パイプから伝播されてくる。
   *
   * @param from   需要が来た方向
   * @param amount 要求RF量
   */
  public void requestEnergy(Direction from, int amount) {
    if (!canTransfer(from)) return;
    Level level = pipe.getLevel();
    if (level != null) {
      step(level);
    }
    int side = from.get3DDataValue();
    nextPowerQuery[side] = (int) Math.min(maxPower, (long) nextPowerQuery[side] + Math.max(0, amount));
  }

  /**
   * Original PipeTransportPower.getEnergyProvider(): a pluggable that takes energy (the robot station) is the
   * receiver on its side, instead of the neighbouring block.
   */
  @Nullable
  private IEnergyStorage pluggableReceiver(Direction side) {
    return pipe.getPipePluggable(side) instanceof IEnergyStorage storage ? storage : null;
  }

  public boolean canTransfer(Direction side) {
    return pluggableReceiver(side) != null || pipe.canTransferEnergy(side);
  }

  public boolean isOverloaded() {
    return overload >= OVERLOAD_TICKS;
  }

  public int getOverload() {
    return overload;
  }

  public double[] getInternalPower() {
    return Arrays.copyOf(internalPower, 6);
  }

  public int getMaxPower() {
    return maxPower;
  }

  /**
   * 最大転送量を動的に変更する（鉄パイプのレンチ操作用）。
   */
  public void setMaxPower(int maxPower) {
    this.maxPower = maxPower;
  }

  public float getPowerResistance() {
    return powerResistance;
  }

  // ---- ダブルバッファのステップ ----

  /**
   * 同一worldTime内では一度だけステップする。
   * internalPower ← internalNextPower、powerQuery ← nextPowerQuery を入れ替える。
   */
  private void step(Level level) {
    if (level == null) return;
    long worldTime = level.getGameTime();
    if (currentDate == worldTime) return;
    currentDate = worldTime;

    // バッファスワップ
    // 前のtickで internalNextPower に蓄積されたエネルギーを internalPower に移動し、
    // internalNextPower をクリアして今tickの受信用にする。
    for (int i = 0; i < 6; i++) {
      internalPower[i] = internalNextPower[i];
      internalNextPower[i] = 0;
    }

    powerQuery = nextPowerQuery;
    nextPowerQuery = new int[6];

    lastTickSent = currentTickSent;
    lastTickReceived = currentTickReceived;
    currentTickSent = 0;
    currentTickReceived = 0;
  }

  public double getLastTickSent() {
    return lastTickSent;
  }

  public double getLastTickReceived() {
    return lastTickReceived;
  }

  // ---- NBT ----

  public void save(CompoundTag tag) {
    CompoundTag energyTag = new CompoundTag();
    for (int i = 0; i < 6; i++) {
      energyTag.putShort("displayPower" + i, displayPower[i]);
      energyTag.putDouble("internalPower" + i, internalPower[i]);
      energyTag.putDouble("internalNextPower" + i, internalNextPower[i]);
      energyTag.putInt("powerQuery" + i, powerQuery[i]);
      energyTag.putInt("nextPowerQuery" + i, nextPowerQuery[i]);
    }
    energyTag.putInt("overload", overload);
    tag.put("EnergyTransport", energyTag);
  }

  public void load(CompoundTag tag) {
    if (!tag.contains("EnergyTransport")) return;
    CompoundTag energyTag = tag.getCompound("EnergyTransport");
    for (int i = 0; i < 6; i++) {
      displayPower[i] = energyTag.getShort("displayPower" + i);
      // 後方互換: 旧int形式も読み込める
      if (energyTag.contains("internalPower" + i, 6 /* DOUBLE */)) {
        internalPower[i] = energyTag.getDouble("internalPower" + i);
        internalNextPower[i] = energyTag.getDouble("internalNextPower" + i);
      } else {
        internalPower[i] = energyTag.getInt("internalPower" + i);
        internalNextPower[i] = energyTag.getInt("internalNextPower" + i);
      }
      powerQuery[i] = energyTag.getInt("powerQuery" + i);
      nextPowerQuery[i] = energyTag.getInt("nextPowerQuery" + i);
    }
    overload = energyTag.getInt("overload");
    currentDate = Long.MIN_VALUE;
  }
}
