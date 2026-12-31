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

import com.peco2282.bcreborn.core.CoreConfig;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.behaviour.FluidPipeBehaviour;
import com.peco2282.bcreborn.transport.pipe.behaviour.PipeBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/**
 * 流体パイプの輸送ロジックを担うモジュール。
 * <p>
 * originalの PipeTransportFluids を参考に、TTL/TransferState による逆流防止と
 * 異種流体混入防止を実装する。BCReborn のシンプル設計に合わせ、7セクション方式は
 * 採用せず単一 FluidTank を使用するが、方向ごとの TransferState で逆流を防ぐ。
 */
public class FluidTransportModule {

  // 入力状態の持続時間 (tick)
  public static final short INPUT_TTL = 60;
  // 出力状態の持続時間 (tick)
  public static final short OUTPUT_TTL = 80;
  // 出力失敗後のクールダウン (tick)
  public static final short OUTPUT_COOLDOWN = 30;
  private final PipeBlockEntity pipe;
  private final TransferState[] transferState = new TransferState[6];
  private final short[] inputTTL = new short[6];
  private final short[] outputTTL = new short[6];
  private final short[] outputCooldown = new short[6];
  /** Share of the remaining difference the displayed amount covers each client tick. */
  private static final float RENDER_EASING = 0.25f;
  private FluidStack flowFluid = FluidStack.EMPTY;
  private FluidStack renderFluid = FluidStack.EMPTY;
  private float renderAmount;
  private float prevRenderAmount;

  public FluidTransportModule(PipeBlockEntity pipe) {
    this.pipe = pipe;
    for (int i = 0; i < 6; i++) {
      transferState[i] = TransferState.None;
      inputTTL[i] = 0;
      outputTTL[i] = OUTPUT_TTL;
      outputCooldown[i] = 0;
    }
  }

  /**
   * 毎tick呼び出される流体輸送処理。
   * TTL管理と逆流防止を行いながら接続先へ流体を転送する。
   */
  public void tick(Level level, BlockPos pos) {
    if (level.isClientSide) return;

    FluidTank tank = pipe.getFluidTank();
    if (tank == null) return;

    FluidStack before = tank.getFluid().copy();
    int moved = transfer(level, pos, tank);
    // The tank is often empty again by the time the client is told about it (filled and drained within one
    // tick), so what passed through is synced as well and the renderer shows the larger of the two.
    if (moved != flowFluid.getAmount()) {
      flowFluid = moved > 0 ? new FluidStack(before, moved) : FluidStack.EMPTY;
      pipe.setChangedWithoutSync();
    }
    syncDisplay(level);
  }

  // ---- Sync ----

  /** The largest flow since the last check: a flow that comes and goes between two checks must not flicker. */
  private FluidStack recentFlow = FluidStack.EMPTY;
  private FluidStack sentFluid = FluidStack.EMPTY;
  private FluidStack sentFlow = FluidStack.EMPTY;
  private TransferState[] sentStates;
  private long lastSync = Long.MIN_VALUE;

  /** Original {@code networkSyncTracker}: the clients are told at most every {@code updateFactor / 2} ticks. */
  private void syncDisplay(Level level) {
    if (flowFluid.getAmount() > recentFlow.getAmount()) recentFlow = flowFluid.copy();
    long now = level.getGameTime();
    if (lastSync != Long.MIN_VALUE && now - lastSync < Math.max(1, CoreConfig.getUpdateFactor() / 2)) return;
    lastSync = now;
    FluidStack flow = recentFlow;
    recentFlow = FluidStack.EMPTY;
    FluidStack stored = pipe.getFluidTank().getFluid();
    if (stored.isFluidStackIdentical(sentFluid) && flow.isFluidStackIdentical(sentFlow)
      && java.util.Arrays.equals(transferState, sentStates)) {
      return;
    }
    sentFluid = stored.copy();
    sentFlow = flow;
    sentStates = transferState.clone();
    pipe.syncTransport();
  }

  public void writeSync(FriendlyByteBuf buffer) {
    buffer.writeFluidStack(pipe.getFluidTank().getFluid());
    buffer.writeFluidStack(sentFlow);
    for (TransferState state : transferState) buffer.writeEnum(state);
  }

  public void readSync(FriendlyByteBuf buffer) {
    pipe.getFluidTank().setFluid(buffer.readFluidStack());
    flowFluid = buffer.readFluidStack();
    for (int i = 0; i < transferState.length; i++) transferState[i] = buffer.readEnum(TransferState.class);
  }

  /** @return the amount that left the pipe this tick (mB) */
  private int transfer(Level level, BlockPos pos, FluidTank tank) {
    // TTL を更新し、出力可能な方向を決定する
    int outputCount = computeTransferStates(level, pos);

    FluidStack stored = tank.getFluid();
    if (stored.isEmpty()) {
      // タンクが空になったら出力状態をリセット
      resetOutputStates();
      return 0;
    }

    if (outputCount == 0) return 0;

    PipeBehaviour behaviour = pipe.getBehaviour();

    // Candidate outputs: Output state, allowed by the behaviour (Iron), connected and not closed by a valve.
    java.util.List<Direction> candidates = new java.util.ArrayList<>();
    for (Direction dir : Direction.values()) {
      if (transferState[dir.ordinal()] != TransferState.Output) continue;
      if (behaviour instanceof FluidPipeBehaviour fb && !fb.canOutputFluid(pipe, dir)) continue;
      if (!isConnected(pos, dir)) continue;
      if (!pipe.isOutputOpen(dir)) continue; // original valve
      if (level.getBlockEntity(pos.relative(dir)) == null) continue;
      candidates.add(dir);
    }
    if (candidates.isEmpty()) return 0;
    // Original PipeEventFluid.FindDest: Diamond filters and Clay machine priority pick the sides and their shares.
    java.util.Map<Direction, Integer> destinations;
    if (behaviour instanceof FluidPipeBehaviour fb) {
      destinations = fb.findDestinations(pipe, stored, candidates);
    } else {
      destinations = new java.util.EnumMap<>(Direction.class);
      for (Direction dir : candidates) destinations.put(dir, 1);
    }
    int totalWeight = destinations.values().stream().mapToInt(Integer::intValue).sum();
    if (totalWeight <= 0) return 0;

    // Original moveFromCenter(): each output carries up to the flow rate; with less fluid they share it by weight.
    int flowRate = pipe.getPipeMaterial().getFluidTransferRate();
    double full = Math.min((double) flowRate * totalWeight, stored.getAmount()) / flowRate / totalWeight;
    int[] moved = {0};

    for (var entry : destinations.entrySet()) {
      Direction dir = entry.getKey();
      final int idx = dir.ordinal();
      final int amount = Math.max(1, Math.min(flowRate, (int) (flowRate * full * entry.getValue() + 1.0E-6)));
      BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
      if (neighbor == null) continue;
      FluidStack current = tank.getFluid();
      if (current.isEmpty()) break;
      neighbor.getCapability(ForgeCapabilities.FLUID_HANDLER, dir.getOpposite()).ifPresent(handler -> {
        FluidStack toSend = new FluidStack(current, Math.min(amount, current.getAmount()));
        int canFill = handler.fill(toSend, IFluidHandler.FluidAction.SIMULATE);
        if (canFill <= 0) {
          // 受け入れ不可 → outputTTL を減らす
          outputTTL[idx]--;
        } else {
          int filled = handler.fill(new FluidStack(current, canFill), IFluidHandler.FluidAction.EXECUTE);
          if (filled > 0) {
            tank.drain(filled, IFluidHandler.FluidAction.EXECUTE);
            moved[0] += filled;
            pipe.setChangedWithoutSync();
          }
        }
      });
    }
    return moved[0];
  }

  // ---- Client display ----

  /**
   * Client only: eases the displayed amount towards the synced one, so the fluid rises and falls instead of
   * jumping, and keeps showing the last fluid while it drains away.
   */
  public void clientTick() {
    FluidTank tank = pipe.getFluidTank();
    if (tank == null) return;
    FluidStack stored = tank.getFluid();
    if (!stored.isEmpty()) {
      renderFluid = stored;
    } else if (!flowFluid.isEmpty()) {
      renderFluid = flowFluid;
    }
    float target = Math.max(stored.getAmount(), flowFluid.getAmount());
    prevRenderAmount = renderAmount;
    renderAmount += (target - renderAmount) * RENDER_EASING;
    if (Math.abs(target - renderAmount) < 0.5f) renderAmount = target;
    if (renderAmount <= 0.0f && prevRenderAmount <= 0.0f) renderFluid = FluidStack.EMPTY;
  }

  /** Client only: the fluid to draw; empty if there is nothing to draw. */
  public FluidStack getRenderFluid() {
    return renderFluid;
  }

  /**
   * Client only: how full the pipe looks, 0..1. A pipe that passes its full transfer rate every tick looks full,
   * and so does a pipe that is backed up.
   */
  public float getRenderFill(float partialTick) {
    float amount = prevRenderAmount + (renderAmount - prevRenderAmount) * partialTick;
    return Math.max(0.0f, Math.min(1.0f, amount / pipe.getPipeMaterial().getFluidTransferRate()));
  }

  /** The fluid that left the pipe in the last tick (synced to the client); empty if nothing moved. */
  public FluidStack getFlowFluid() {
    return flowFluid;
  }

  /**
   * 各方向の TransferState と TTL を更新し、出力可能な方向数を返す。
   */
  private int computeTransferStates(Level level, BlockPos pos) {
    int outputCount = 0;
    Direction[] directions = Direction.values();

    for (int i = 0; i < directions.length; i++) {
      Direction dir = directions[i];

      // Input 状態の TTL 管理
      if (transferState[i] == TransferState.Input) {
        if (inputTTL[i] > 0) {
          inputTTL[i]--;
        } else {
          transferState[i] = TransferState.None;
        }
        continue;
      }

      // 接続されていない方向はスキップ
      if (!isConnected(pos, dir)) {
        transferState[i] = TransferState.None;
        continue;
      }

      // クールダウン中はスキップ
      if (outputCooldown[i] > 0) {
        outputCooldown[i]--;
        continue;
      }

      // outputTTL 切れ → クールダウンへ
      if (outputTTL[i] <= 0) {
        transferState[i] = TransferState.None;
        outputCooldown[i] = OUTPUT_COOLDOWN;
        outputTTL[i] = OUTPUT_TTL;
        continue;
      }

      // 受け入れ可能か確認
      BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
      if (neighbor == null) continue;

      boolean canReceive = neighbor.getCapability(ForgeCapabilities.FLUID_HANDLER, dir.getOpposite()).isPresent();
      if (canReceive) {
        transferState[i] = TransferState.Output;
        outputCount++;
      }
    }

    return outputCount;
  }

  /**
   * 外部から流体が流入した際に呼び出す（fill() 時）。
   * 入力方向を Input 状態にして逆流を防ぐ。
   */
  /** Fluid that came in through each side this tick (original section {@code incoming}, limited to the flow rate). */
  private final int[] incoming = new int[6];
  private long incomingTick = Long.MIN_VALUE;

  /** Original {@code PipeTransportFluids.fill}: a side takes at most the flow rate per tick. */
  public int incomingSpace(Direction from) {
    Level level = pipe.getLevel();
    if (level != null && level.getGameTime() != incomingTick) {
      incomingTick = level.getGameTime();
      java.util.Arrays.fill(incoming, 0);
    }
    return Math.max(0, pipe.getPipeMaterial().getFluidTransferRate() - incoming[from.ordinal()]);
  }

  public void addIncoming(Direction from, int amount) {
    incomingSpace(from);
    incoming[from.ordinal()] += amount;
  }

  public void onFluidFilled(Direction from) {
    int i = from.ordinal();
    transferState[i] = TransferState.Input;
    inputTTL[i] = INPUT_TTL;
  }

  /**
   * 指定方向が接続されているか確認する。
   */
  private boolean isConnected(BlockPos pos, Direction dir) {
    var blockState = pipe.getBlockState();
    var prop = PipeBlock.PROPERTY_MAP.get(dir);
    if (prop == null) return false;
    return blockState.getValue(prop);
  }

  /** An empty pipe has no outputs. Original: an input stays one until its time is up, so no fluid flows back into it. */
  private void resetOutputStates() {
    for (int i = 0; i < 6; i++) {
      if (transferState[i] == TransferState.Output) transferState[i] = TransferState.None;
    }
  }

  public TransferState getTransferState(Direction dir) {
    return transferState[dir.ordinal()];
  }

  public void save(CompoundTag tag) {
    CompoundTag fluidModuleTag = new CompoundTag();
    for (int i = 0; i < 6; i++) {
      fluidModuleTag.putInt("transferState[" + i + "]", transferState[i].ordinal());
      fluidModuleTag.putShort("inputTTL[" + i + "]", inputTTL[i]);
      fluidModuleTag.putShort("outputTTL[" + i + "]", outputTTL[i]);
      fluidModuleTag.putShort("outputCooldown[" + i + "]", outputCooldown[i]);
    }
    if (!flowFluid.isEmpty()) {
      fluidModuleTag.put("flow", flowFluid.writeToNBT(new CompoundTag()));
    }
    tag.put("FluidModule", fluidModuleTag);
  }

  // ---- NBT ----

  public void load(CompoundTag tag) {
    if (!tag.contains("FluidModule")) return;
    CompoundTag fluidModuleTag = tag.getCompound("FluidModule");
    flowFluid = fluidModuleTag.contains("flow") ? FluidStack.loadFluidStackFromNBT(fluidModuleTag.getCompound("flow")) : FluidStack.EMPTY;
    for (int i = 0; i < 6; i++) {
      if (fluidModuleTag.contains("transferState[" + i + "]")) {
        int ordinal = fluidModuleTag.getInt("transferState[" + i + "]");
        transferState[i] = TransferState.values()[ordinal];
      }
      if (fluidModuleTag.contains("inputTTL[" + i + "]")) {
        inputTTL[i] = fluidModuleTag.getShort("inputTTL[" + i + "]");
      }
      if (fluidModuleTag.contains("outputTTL[" + i + "]")) {
        outputTTL[i] = fluidModuleTag.getShort("outputTTL[" + i + "]");
      }
      if (fluidModuleTag.contains("outputCooldown[" + i + "]")) {
        outputCooldown[i] = fluidModuleTag.getShort("outputCooldown[" + i + "]");
      }
    }
  }

  /**
   * 各方向の転送状態。
   * Input: この方向から流体が流入中（逆流防止のため出力禁止）
   * Output: この方向へ流体を出力中
   * None: 未使用
   */
  public enum TransferState {
    None, Input, Output
  }
}
