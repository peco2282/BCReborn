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
package com.peco2282.bcreborn.factory.block.entity;

import com.peco2282.bcreborn.api.core.BuildCraftAPI;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.common.utils.BlockUtils;
import com.peco2282.bcreborn.common.utils.Utils;
import com.peco2282.bcreborn.factory.FactoryBlockEntityTypes;
import com.peco2282.bcreborn.factory.block.FloodGateBlock;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

/**
 * Original {@code TileFloodGate}: every 16 ticks, a bucket from its 2-bucket tank becomes a fluid source on the
 * lowest open layer next to the gate or to the fluid it already placed (never above the gate, at most 64 blocks
 * away). It searches again later and later (128 to 16384 ticks) while it finds nowhere to fill. A redstone signal
 * stops it; the wrench blocks or opens a side (the top re-searches instead). Water in an ultra-warm dimension (the
 * nether) evaporates.
 */
public class FloodGateBlockEntity extends BuildCraftBlockEntity implements IFluidHandler {
  public static final int[] REBUILD_DELAY = {128, 256, 512, 1024, 2048, 4096, 8192, 16384};
  public static final int MAX_LIQUID = FluidType.BUCKET_VOLUME * 2;
  /** Original: at most 64 blocks away horizontally. */
  public static final int MAX_DISTANCE = 64;

  private final TreeMap<Integer, Deque<BlockPos>> pumpLayerQueues = new TreeMap<>();
  private final Set<BlockPos> visitedBlocks = new HashSet<>();
  private Deque<BlockPos> fluidsFound = new LinkedList<>();
  private final FluidTank tank = new FluidTank(MAX_LIQUID) {
    @Override
    protected void onContentsChanged() {
      setChanged();
    }
  };
  private final boolean[] blockedSides = new boolean[6];
  private final LazyOptional<IFluidHandler> fluidHandler = LazyOptional.of(() -> this);
  private int rebuildDelay;
  private int tick = Utils.RANDOM.nextInt();
  private boolean powered = false;

  public FloodGateBlockEntity(BlockPos pos, BlockState state) {
    super(FactoryBlockEntityTypes.FLOOD_GATE.get(), pos, state);
  }

  @Override
  public void tick(Level level, BlockPos pos, BlockState state) {
    if (level.isClientSide) return;
    // Also covers gates saved with closed sides before the model showed them.
    updateAppearance();
    if (powered) return;
    tick++;
    if (tick % 16 != 0) return;
    FluidStack toFill = tank.drain(FluidType.BUCKET_VOLUME, FluidAction.SIMULATE);
    if (toFill.getAmount() != FluidType.BUCKET_VOLUME) return;
    Fluid fluid = toFill.getFluid();
    BlockState fluidBlock = fluid.defaultFluidState().createLegacyBlock();
    if (fluidBlock.isAir()) return;
    if (fluid.isSame(Fluids.WATER) && level.dimensionType().ultraWarm()) {
      tank.drain(FluidType.BUCKET_VOLUME, FluidAction.EXECUTE);
      return;
    }
    if (tick % REBUILD_DELAY[rebuildDelay] == 0) {
      rebuildDelay = Math.min(rebuildDelay + 1, REBUILD_DELAY.length - 1);
      rebuildQueue();
    }
    BlockPos index = getNextIndexToFill(true);
    if (index != null && placeFluid(index, fluidBlock)) {
      tank.drain(FluidType.BUCKET_VOLUME, FluidAction.EXECUTE);
      rebuildDelay = 0;
    }
  }

  private boolean placeFluid(BlockPos pos, BlockState fluidBlock) {
    if (!canPlaceFluidAt(pos)) return false;
    boolean placed = getLevel().setBlock(pos, fluidBlock, 3);
    if (placed) {
      queueAdjacent(pos);
      expandQueue();
    }
    return placed;
  }

  @Nullable
  private BlockPos getNextIndexToFill(boolean remove) {
    while (!pumpLayerQueues.isEmpty()) {
      Deque<BlockPos> bottomLayer = pumpLayerQueues.firstEntry().getValue();
      if (bottomLayer.isEmpty()) {
        pumpLayerQueues.pollFirstEntry();
        continue;
      }
      return remove ? bottomLayer.pollFirst() : bottomLayer.peekFirst();
    }
    return null;
  }

  private Deque<BlockPos> getLayerQueue(int layer) {
    return pumpLayerQueues.computeIfAbsent(layer, k -> new LinkedList<>());
  }

  /** Original rebuildQueue(): searches again from the gate. Expensive, so it runs rarely. */
  public void rebuildQueue() {
    pumpLayerQueues.clear();
    visitedBlocks.clear();
    fluidsFound.clear();
    queueAdjacent(getBlockPos());
    expandQueue();
  }

  private void expandQueue() {
    if (tank.isEmpty()) return;
    while (!fluidsFound.isEmpty()) {
      Deque<BlockPos> toExpand = fluidsFound;
      fluidsFound = new LinkedList<>();
      for (BlockPos pos : toExpand) {
        queueAdjacent(pos);
      }
    }
  }

  /** Original: every side but up, and not the gate's blocked sides. */
  private void queueAdjacent(BlockPos pos) {
    if (tank.isEmpty()) return;
    for (Direction dir : Direction.values()) {
      if (dir != Direction.UP && !blockedSides[dir.ordinal()]) {
        queueForFilling(pos.relative(dir));
      }
    }
  }

  private void queueForFilling(BlockPos pos) {
    if (getLevel().isOutsideBuildHeight(pos) || !visitedBlocks.add(pos)) return;
    int dx = pos.getX() - getBlockPos().getX();
    int dz = pos.getZ() - getBlockPos().getZ();
    if (dx * dx + dz * dz > MAX_DISTANCE * MAX_DISTANCE || !getLevel().isLoaded(pos)) return;
    FluidState state = getLevel().getFluidState(pos);
    if (!state.isEmpty() && state.getType().isSame(tank.getFluid().getFluid())) {
      fluidsFound.add(pos);
    }
    if (canPlaceFluidAt(pos)) {
      getLayerQueue(pos.getY()).addLast(pos);
    }
  }

  private boolean canPlaceFluidAt(BlockPos pos) {
    return BuildCraftAPI.isSoftBlock(getLevel(), pos) && !BlockUtils.isFullFluidBlock(getLevel(), pos);
  }

  /** Original onNeighborBlockChange(): a redstone signal stops the gate; when it ends the gate searches again. */
  public void onNeighborBlockChange() {
    boolean p = getLevel().hasNeighborSignal(getBlockPos());
    if (powered != p) {
      powered = p;
      if (!p) rebuildQueue();
      setChanged();
    }
  }

  /** Original switchSide(): the wrench blocks or opens a side; the top cannot be blocked. */
  public void switchSide(Direction side) {
    if (side == Direction.UP) return;
    blockedSides[side.ordinal()] = !blockedSides[side.ordinal()];
    rebuildQueue();
    setChanged();
    if (level != null && !level.isClientSide) {
      updateAppearance();
      level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
    }
  }

  /** Puts the closed sides into the block state, which is what the model is chosen by. */
  private void updateAppearance() {
    BlockState state = getBlockState();
    BlockState shown = state;
    for (var closed : FloodGateBlock.CLOSED.entrySet()) {
      shown = shown.setValue(closed.getValue(), blockedSides[closed.getKey().ordinal()]);
    }
    if (shown != state) {
      level.setBlock(getBlockPos(), shown, Block.UPDATE_CLIENTS);
    }
  }

  public boolean isSideBlocked(int side) {
    return blockedSides[side];
  }

  public boolean isPowered() {
    return powered;
  }

  public FluidTank getTank() {
    return tank;
  }

  @Override
  public void load(CompoundTag data) {
    super.load(data);
    tank.readFromNBT(data.getCompound("tank"));
    rebuildDelay = data.getByte("rebuildDelay");
    powered = data.getBoolean("powered");
    for (int i = 0; i < 6; i++) {
      blockedSides[i] = data.getBoolean("blocked[" + i + "]");
    }
  }

  @Override
  public void saveAdditional(CompoundTag data) {
    super.saveAdditional(data);
    CompoundTag tankNbt = new CompoundTag();
    tank.writeToNBT(tankNbt);
    data.put("tank", tankNbt);
    data.putByte("rebuildDelay", (byte) rebuildDelay);
    data.putBoolean("powered", powered);
    for (int i = 0; i < 6; i++) {
      if (blockedSides[i]) data.putBoolean("blocked[" + i + "]", true);
    }
  }

  /** Original writeData(): the blocked sides, for the valve textures. */
  @Override
  public void writeData(FriendlyByteBuf stream) {
    super.writeData(stream);
    byte flags = 0;
    for (int i = 0; i < 6; i++) {
      if (blockedSides[i]) flags |= (byte) (1 << i);
    }
    stream.writeByte(flags);
  }

  @Override
  public void readData(FriendlyByteBuf stream) {
    super.readData(stream);
    byte flags = stream.readByte();
    for (int i = 0; i < 6; i++) {
      blockedSides[i] = (flags & (1 << i)) != 0;
    }
  }

  @Override
  public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
    if (cap == ForgeCapabilities.FLUID_HANDLER) return fluidHandler.cast();
    return super.getCapability(cap, side);
  }

  @Override
  public void invalidateCaps() {
    super.invalidateCaps();
    fluidHandler.invalidate();
  }

  // IFluidHandler: it only takes fluid in (original fill / no drain).
  @Override
  public int getTanks() {
    return 1;
  }

  @Override
  public FluidStack getFluidInTank(int index) {
    return tank.getFluid();
  }

  @Override
  public int getTankCapacity(int index) {
    return tank.getCapacity();
  }

  @Override
  public boolean isFluidValid(int index, FluidStack stack) {
    return true;
  }

  @Override
  public int fill(FluidStack resource, FluidAction action) {
    return tank.fill(resource, action);
  }

  @Override
  public FluidStack drain(FluidStack resource, FluidAction action) {
    return FluidStack.EMPTY;
  }

  @Override
  public FluidStack drain(int maxDrain, FluidAction action) {
    return FluidStack.EMPTY;
  }
}
