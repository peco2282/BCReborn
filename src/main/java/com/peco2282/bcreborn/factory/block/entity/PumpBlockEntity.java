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

import com.peco2282.bcreborn.api.core.SafeTimeTracker;
import com.peco2282.bcreborn.api.power.IRedstoneEngineReceiver;
import com.peco2282.bcreborn.api.tiles.IHasWork;
import com.peco2282.bcreborn.common.block.BlockEntityBuffer;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.common.internal.ILEDProvider;
import com.peco2282.bcreborn.common.item.EnergyStorage;
import com.peco2282.bcreborn.common.utils.BlockUtils;
import com.peco2282.bcreborn.common.utils.Utils;
import com.peco2282.bcreborn.core.CoreConfig;
import com.peco2282.bcreborn.energy.EnergyConfig;
import com.peco2282.bcreborn.energy.fluids.SingleUseTank;
import com.peco2282.bcreborn.energy.fluids.Tank;
import com.peco2282.bcreborn.energy.fluids.TankUtils;
import com.peco2282.bcreborn.factory.FactoryBlockEntityTypes;
import it.unimi.dsi.fastutil.ints.Int2ObjectRBTreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.*;

public class PumpBlockEntity extends BuildCraftBlockEntity implements IHasWork, IFluidHandler, IRedstoneEngineReceiver, ILEDProvider, IEnergyStorage {

  public static final int REBUID_DELAY = 512;
  public static int MAX_LIQUID = 16000;
  //  private EntityBlock tube;
  private final Int2ObjectRBTreeMap<Deque<BlockPos>> pumpLayerQueues = new Int2ObjectRBTreeMap<>();
  private final SafeTimeTracker TIMER = new SafeTimeTracker(REBUID_DELAY);
  // tick % 16 => min. 16 ticks per network update
  private final SafeTimeTracker updateTracker = new SafeTimeTracker(Math.max(16, CoreConfig.getUpdateFactor()));
  public Tank tank = new SingleUseTank("tank", MAX_LIQUID);
  private double tubeY = Double.NaN;
  private int aimY = -1;
  private int tick = Utils.RANDOM.nextInt(32);
  private int tickPumped = tick - 20;
  private int numFluidBlocksFound = 0;
  private boolean powered = false;
  private int ledState;


  public PumpBlockEntity(BlockPos pos, BlockState state) {
    super(FactoryBlockEntityTypes.PUMP.get(), pos, state);
    this.setBattery(new EnergyStorage(1000, 150, 0));
  }

  @Override
  public void tick(Level level, BlockPos pos, BlockState state) {
    if (level.isClientSide) {
      return;
    }

    // Original: a regular update, or the LEDs keep the state of the last pumped block.
    if (updateTracker.markTimeIfDelay(level)) {
      setChanged();
    }

    if (powered) {
      pumpLayerQueues.clear();
      tubeY = Double.NaN;
      aimY = -1;
      pushToConsumers(); // original: the signal stops the pumping, not the tank
      return;
    }

    if (Double.isNaN(tubeY)) {
      tubeY = pos.getY();
      aimY = pos.getY(); // original createTube(): the scan every 128 ticks finds the fluid below
      setChanged();
    }

    pushToConsumers();

    // Original TilePump.updateEntity(): the tube moves down 0.01 a tick for free until it reaches aimY.
    if (tubeY - aimY > 0.01) {
      tubeY = Math.max(aimY, tubeY - 0.01);
      setChanged();
      return;
    }
    tubeY = aimY;

    tick++;
    // One attempt every 16 ticks: a source block (1000 mB) for 100 RF.
    if (tick % 16 != 0) {
      return;
    }

    BlockPos index = getNextIndexToPump(false);
    FluidStack fluidToPump = index != BlockPos.ZERO ? BlockUtils.drainBlock(level, index, false) : FluidStack.EMPTY;
    if (!fluidToPump.isEmpty()) {
      if (isFluidAllowed(fluidToPump.getFluid()) && tank.fill(fluidToPump, FluidAction.SIMULATE) == fluidToPump.getAmount()
        && getBattery().useEnergy(100, 100, false) > 0) {
        // Water is not removed from a pool of 9 or more sources unless pumpsConsumeWater is on.
        if (fluidToPump.getFluid() != Fluids.WATER || EnergyConfig.isPumpsConsumeWater() || numFluidBlocksFound < 9) {
          index = getNextIndexToPump(true);
          if (index != BlockPos.ZERO) BlockUtils.drainBlock(level, index, true);
        }
        tank.fill(fluidToPump, FluidAction.EXECUTE);
        tickPumped = tick;
        setChanged();
      }
    } else if (tick % 128 == 0) {
      rebuildQueue();
      if (getNextIndexToPump(false) == BlockPos.ZERO) {
        // Original: scan down from the pump for the next fluid, stopping at the first solid block.
        for (int y = pos.getY() - 1; y > level.getMinBuildHeight(); y--) {
          BlockPos p = pos.atY(y);
          if (isPumpableFluid(p)) {
            aimY = y;
            setChanged();
            return;
          } else if (isBlocked(p)) {
            return;
          }
        }
      }
    }
  }

  public void onNeighborBlockChange(Block block) {
    boolean p = getLevel().hasNeighborSignal(getBlockPos());

    if (powered != p) {
      powered = p;
      setChanged();
    }
  }

  // blocksMotion() is the 1.7 Material.blocksMovement() the original checked; 1.20.1 has no replacement.
  @SuppressWarnings("deprecation")
  private boolean isBlocked(BlockPos pos) {
    BlockState state = getLevel().getBlockState(pos);

    return state.blocksMotion();
  }

  private void pushToConsumers() {
    if (cache == null) {
      cache = BlockEntityBuffer.makeBuffer(getLevel(), getBlockPos().getX(), getBlockPos().getY(), getBlockPos().getZ(), false);
    }

    TankUtils.pushFluidToConsumers(tank, 400, cache);
  }

  private BlockPos getNextIndexToPump(boolean remove) {
    if (pumpLayerQueues.isEmpty()) {
      if (TIMER.markTimeIfDelay(getLevel())) {
        rebuildQueue();
      }

      return BlockPos.ZERO;
    }

    int lastKey = pumpLayerQueues.lastIntKey();
    Deque<BlockPos> topLayer = pumpLayerQueues.get(lastKey);

    if (topLayer != null) {
      if (topLayer.isEmpty()) {
        pumpLayerQueues.remove(lastKey);
        return getNextIndexToPump(remove);
      }

      if (remove) {
        return topLayer.pollLast();
      } else {
        return topLayer.peekLast();
      }
    } else {
      return BlockPos.ZERO;
    }
  }

  private Deque<BlockPos> getLayerQueue(int layer) {
    return pumpLayerQueues.computeIfAbsent(layer, k -> new LinkedList<>());
  }

  /** Original wrench action: the tank may take another fluid, and the pool is searched again. */
  public void restart() {
    if (tank instanceof SingleUseTank single) single.reset();
    rebuildQueue();
  }

  public void rebuildQueue() {
    numFluidBlocksFound = 0;
    pumpLayerQueues.clear();

    if (aimY < getLevel().getMinBuildHeight()) {
      return;
    }

    BlockPos tubePos = getBlockPos().atY(aimY);
    Fluid pumpingFluid = fluidAt(tubePos);

    if (pumpingFluid == Fluids.EMPTY) {
      return;
    }

    if (tank instanceof SingleUseTank sut) {
      if (sut.getAcceptedFluid() != null && pumpingFluid != sut.getAcceptedFluid()) {
        return;
      }
    }

    Set<BlockPos> visitedBlocks = new HashSet<>();
    Deque<BlockPos> fluidsFound = new LinkedList<>();
    queueForPumping(tubePos, visitedBlocks, fluidsFound, pumpingFluid);

    // Original: breadth first, upwards and sideways only; for water, 9 drainable blocks are enough to know the
    // pool is infinite.
    while (!fluidsFound.isEmpty()) {
      Deque<BlockPos> fluidsToExpand = fluidsFound;
      fluidsFound = new LinkedList<>();
      for (BlockPos index : fluidsToExpand) {
        queueForPumping(index.above(), visitedBlocks, fluidsFound, pumpingFluid);
        queueForPumping(index.east(), visitedBlocks, fluidsFound, pumpingFluid);
        queueForPumping(index.west(), visitedBlocks, fluidsFound, pumpingFluid);
        queueForPumping(index.south(), visitedBlocks, fluidsFound, pumpingFluid);
        queueForPumping(index.north(), visitedBlocks, fluidsFound, pumpingFluid);
        if (pumpingFluid == Fluids.WATER && !EnergyConfig.isPumpsConsumeWater() && numFluidBlocksFound >= 9) {
          return;
        }
      }
    }
  }

  public void queueForPumping(BlockPos pos, Set<BlockPos> visitedBlocks, Deque<BlockPos> fluidsToExpand, Fluid pumpingFluid) {
    // 高さが管の先端より高い場所は吸わない（仕様：高い順に吸うが、管の先端が基準点）
    // 元のBuildCraftでは管の先端の層から開始し、上の層も地続きなら吸う。
    // ただし、現在の実装では aimY を基準点としている。
    if (pos.getY() < getLevel().getMinBuildHeight() || pos.getY() > getLevel().getMaxBuildHeight()) {
      return;
    }

    if (visitedBlocks.add(pos)) {
      // 半径64ブロックの範囲制限（水平方向のみ。垂直方向は制限なし、あるいは管の長さによる）
      long dx = pos.getX() - getBlockPos().getX();
      long dz = pos.getZ() - getBlockPos().getZ();
      if (dx * dx + dz * dz > 64 * 64) {
        return;
      }

      Block block = getLevel().getBlockState(pos).getBlock();
      Fluid fluidAt = fluidAt(pos);

      if (fluidAt == pumpingFluid) {
        fluidsToExpand.add(pos);
      }
      if (canDrainBlock(block, pos, pumpingFluid)) {
        getLayerQueue(pos.getY()).add(pos);
        numFluidBlocksFound++;
      }
    }
  }

  private boolean isPumpableFluid(BlockPos pos) {
    Fluid fluid = fluidAt(pos);

    if (fluid == Fluids.EMPTY || !isFluidAllowed(fluid)) {
      return false;
    } else {
      if (tank instanceof SingleUseTank sut) {
        return sut.getAcceptedFluid() == null || sut.getAcceptedFluid() == fluid;
      }
      return true;
    }
  }

  /** The fluid of a block as its source, so that flowing parts of a pool belong to it (one block each in 1.7.10). */
  private Fluid fluidAt(BlockPos pos) {
    Fluid fluid = getLevel().getFluidState(pos).getType();
    return fluid instanceof net.minecraft.world.level.material.FlowingFluid flowing ? flowing.getSource() : fluid;
  }

  private boolean canDrainBlock(Block block, BlockPos pos, Fluid fluid) {
    if (!isFluidAllowed(fluid)) return false;
    FluidStack fluidStack = BlockUtils.drainBlock(block, getLevel(), pos, false);

    if (fluidStack.isEmpty() || fluidStack.getAmount() <= 0) {
      return false;
    } else {
      return fluidStack.getFluid() == fluid;
    }
  }

  /** Original: the pumpDimensionControl setting decides which fluids may be pumped in which dimension. */
  private boolean isFluidAllowed(Fluid fluid) {
    return com.peco2282.bcreborn.factory.PumpDimensionList
      .current(com.peco2282.bcreborn.energy.EnergyConfig.getPumpDimensionControl()).isFluidAllowed(fluid, getLevel().dimension());
  }


  @Override
  public void load(CompoundTag data) {
    super.load(data);
    tank.readFromNBT(data.getCompound("tank"));
    powered = data.getBoolean("powered");
    aimY = data.getInt("aimY");
    tubeY = data.getDouble("tubeY");
  }

  @Override
  public void saveAdditional(CompoundTag data) {
    super.saveAdditional(data);
    CompoundTag tankNbt = new CompoundTag();
    tank.writeToNBT(tankNbt);
    data.put("tank", tankNbt);
    data.putBoolean("powered", powered);
    data.putInt("aimY", aimY);
    data.putDouble("tubeY", tubeY);
  }

  @Override
  public EnergyStorage getBattery() {
    return Objects.requireNonNull(super.getBattery());
  }

  @Override
  public int receiveEnergy(int maxReceive, boolean simulate) {
    return getBattery().receiveEnergy(maxReceive, simulate);
  }

  @Override
  public int extractEnergy(int maxExtract, boolean simulate) {
    return getBattery().extractEnergy(maxExtract, simulate);
  }

  @Override
  public int getEnergyStored() {
    return getBattery().getEnergyStored();
  }

  @Override
  public int getMaxEnergyStored() {
    return getBattery().getMaxEnergyStored();
  }

  @Override
  public boolean canExtract() {
    return getBattery().canExtract();
  }

  @Override
  public boolean canReceive() {
    return getBattery().canReceive();
  }

  /** Original {@code hasWork()}: there is a pumpable fluid block queued. */
  @Override
  public boolean hasWork() {
    BlockPos next = getNextIndexToPump(false);
    return next != BlockPos.ZERO && isPumpableFluid(next);
  }

  @Override
  public int getTanks() {
    return 1;
  }

  @Override
  public FluidStack getFluidInTank(int tank) {
    return this.tank.getFluid();
  }

  @Override
  public int getTankCapacity(int tank) {
    return this.tank.getCapacity();
  }

  @Override
  public boolean isFluidValid(int tank, FluidStack stack) {
    return true;
  }

  @Override
  public int fill(FluidStack resource, FluidAction action) {
    return 0; // Pump doesn't accept fluid
  }

  @Override
  public FluidStack drain(FluidStack resource, FluidAction action) {
    return tank.drain(resource, action);
  }

  @Override
  public FluidStack drain(int maxDrain, FluidAction action) {
    return tank.drain(maxDrain, action);
  }

  // Original: the pump is an IFluidHandler on every side, so pipes connect to it and gates read its tank.
  private net.minecraftforge.common.util.LazyOptional<IFluidHandler> fluidHandler =
    net.minecraftforge.common.util.LazyOptional.of(() -> this);

  @Override
  public <T> net.minecraftforge.common.util.LazyOptional<T> getCapability(
    net.minecraftforge.common.capabilities.Capability<T> cap, @org.jetbrains.annotations.Nullable Direction side) {
    if (cap == net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER && !isRemoved()) return fluidHandler.cast();
    return super.getCapability(cap, side);
  }

  @Override
  public void invalidateCaps() {
    super.invalidateCaps();
    fluidHandler.invalidate();
  }

  @Override
  public void reviveCaps() {
    super.reviveCaps();
    fluidHandler = net.minecraftforge.common.util.LazyOptional.of(() -> this);
  }

  /** Original: a redstone engine can drive the pump unless pumpsNeedRealPower is on. */
  @Override
  public boolean canConnectRedstoneEngine(Direction side) {
    return !com.peco2282.bcreborn.common.config.ConfigValues.orDefault(com.peco2282.bcreborn.energy.EnergyConfig::isPumpsNeedRealPower, false);
  }

  @Override
  public int getLEDLevel(int led) {
    if (led == 0) { // Red LED
      return ledState & 15;
    } else { // Green LED
      return (ledState >> 4) > 0 ? 15 : 0;
    }
  }


  @Override
  public net.minecraft.world.phys.AABB getRenderBoundingBox() {
    return new net.minecraft.world.phys.AABB(worldPosition).expandTowards(0, -getTubeHeight() - 1, 0);
  }

  public double getTubeHeight() {
    if (Double.isNaN(tubeY)) {
      return 0.0;
    }
    return Math.max(0.0, getBlockPos().getY() - tubeY);
  }

  @Override
  public void writeData(FriendlyByteBuf stream) {
    super.writeData(stream);
    stream.writeDouble(tubeY);
    stream.writeShort(aimY);
    stream.writeBoolean(powered);
    ledState = ((tick - tickPumped) < 48 ? 16 : 0) | (getBattery().getEnergyStored() * 15 / getBattery().getMaxEnergyStored());
    stream.writeByte(ledState);
  }

  @Override
  public void readData(FriendlyByteBuf stream) {
    super.readData(stream);
    tubeY = stream.readDouble();
    aimY = stream.readShort();
    powered = stream.readBoolean();
    ledState = stream.readByte();
  }

}
