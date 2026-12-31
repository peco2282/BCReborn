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
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.factory.FactoryBlockEntityTypes;
import com.peco2282.bcreborn.factory.block.TankBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

public class TankBlockEntity extends BuildCraftBlockEntity implements IFluidHandler {
  public final FluidTank tank = new FluidTank(16000);
  public boolean hasUpdate = false;

  /** Original {@code getFluidLightLevel()}: the light level of the fluid inside, 0 when empty. */
  public int getFluidLightLevel() {
    var fluid = tank.getFluid();
    return fluid.isEmpty() ? 0 : fluid.getFluid().getFluidType().getLightLevel(fluid);
  }
  public boolean hasNetworkUpdate = false;
  public SafeTimeTracker tracker = new SafeTimeTracker(2L * com.peco2282.bcreborn.core.CoreConfig.getUpdateFactor());
  private int cachedComparatorOverride = 0;

  public TankBlockEntity(BlockPos pos, BlockState state) {
    super(FactoryBlockEntityTypes.TANK.get(), pos, state);
  }

  @Nullable
  public static TankBlockEntity getTankBelow(TankBlockEntity tile) {
    BlockEntity below = tile.getLevel().getBlockEntity(tile.getBlockPos().below());
    if (below instanceof TankBlockEntity) {
      return (TankBlockEntity) below;
    }
    return null;
  }

  @Nullable
  public static TankBlockEntity getTankAbove(TankBlockEntity tile) {
    BlockEntity above = tile.getLevel().getBlockEntity(tile.getBlockPos().above());
    if (above instanceof TankBlockEntity) {
      return (TankBlockEntity) above;
    }
    return null;
  }

  @Override
  public void initialize() {
    super.initialize();
    updateComparators();
    // Tanks of older worlds were saved before the block state followed the tank below.
    BlockState state = getBlockState();
    boolean stacked = TankBlock.isOnTank(getLevel(), worldPosition);
    if (!getLevel().isClientSide && state.hasProperty(TankBlock.IS_STACKED) && state.getValue(TankBlock.IS_STACKED) != stacked) {
      getLevel().setBlock(worldPosition, state.setValue(TankBlock.IS_STACKED, stacked), 2);
    }
  }

  /** Original: refresh the cached value of the column when a fill or drain changed it. */
  private void updateComparatorsIfChanged(int before) {
    if (before != calculateComparatorInputOverride()) updateComparators();
  }

  public void updateComparators() {
    int co = calculateComparatorInputOverride();
    TankBlockEntity uTank = getBottomTank();
    while (uTank != null) {
      uTank.cachedComparatorOverride = co;
      uTank.hasUpdate = true;
      uTank = getTankAbove(uTank);
    }
  }

  @Override
  public void readData(FriendlyByteBuf data) {
    super.readData(data);
    tank.setFluid(data.readFluidStack());
  }

  @Override
  public void writeData(FriendlyByteBuf data) {
    super.writeData(data);
    data.writeFluidStack(tank.getFluid());
  }

  @Override
  public void tick(Level level, BlockPos pos, BlockState state) {
    if (level.isClientSide) {
      return;
    }

    if (tank.getFluidAmount() > 0) {
      moveFluidBelow();
    }

    // Original: the tank glows with its fluid (lava).
    int light = Math.max(0, Math.min(15, getFluidLightLevel()));
    // The state given to the ticker is the one from before initialize().
    BlockState current = getBlockState();
    if (current.hasProperty(TankBlock.LIGHT) && current.getValue(TankBlock.LIGHT) != light) {
      level.setBlock(pos, current.setValue(TankBlock.LIGHT, light), 3);
    }

    if (hasUpdate) {
      // Original BlockUtils.onComparatorUpdate().
      level.updateNeighbourForOutputSignal(pos, state.getBlock());
      hasUpdate = false;
    }

    if (hasNetworkUpdate && tracker.markTimeIfDelay(level)) {
      setChanged();
      hasNetworkUpdate = false;
    }
  }

  @Override
  public void load(CompoundTag nbt) {
    super.load(nbt);
    tank.readFromNBT(nbt.getCompound("tank"));
  }

  @Override
  protected void saveAdditional(CompoundTag nbt) {
    super.saveAdditional(nbt);
    CompoundTag tankNbt = new CompoundTag();
    tank.writeToNBT(tankNbt);
    nbt.put("tank", tankNbt);
  }

  public TankBlockEntity getBottomTank() {
    TankBlockEntity lastTank = this;
    while (true) {
      TankBlockEntity below = getTankBelow(lastTank);
      if (below != null) {
        lastTank = below;
      } else {
        break;
      }
    }
    return lastTank;
  }

  public TankBlockEntity getTopTank() {
    TankBlockEntity lastTank = this;
    while (true) {
      TankBlockEntity above = getTankAbove(lastTank);
      if (above != null) {
        lastTank = above;
      } else {
        break;
      }
    }
    return lastTank;
  }

  public void moveFluidBelow() {
    TankBlockEntity below = getTankBelow(this);
    if (below == null) return;

    int oldComparator = getComparatorInputOverride();
    int used = below.tank.fill(tank.getFluid(), FluidAction.EXECUTE);

    if (used > 0) {
      hasNetworkUpdate = true;
      below.hasNetworkUpdate = true;
      tank.drain(used, FluidAction.EXECUTE);
      if (oldComparator != calculateComparatorInputOverride()) {
        updateComparators();
      }
    }
  }

  @Override
  public int getTanks() {
    return 1;
  }

  @Override
  public FluidStack getFluidInTank(int tank) {
    return column().fluid();
  }

  @Override
  public int getTankCapacity(int tank) {
    return column().capacity();
  }

  @Override
  public boolean isFluidValid(int tank, FluidStack stack) {
    return this.tank.isFluidValid(stack);
  }

  @Override
  public int fill(FluidStack resource, FluidAction action) {
    if (resource.isEmpty()) return 0;
    int before = getComparatorInputOverride();
    int filled = fillColumn(resource, action);
    if (filled > 0 && action.execute()) updateComparatorsIfChanged(before);
    return filled;
  }

  private int fillColumn(FluidStack resource, FluidAction action) {
    TankBlockEntity bottom = getBottomTank();
    // Original TileTank.fill(): the whole column refuses a fluid other than the one in its bottom tank.
    FluidStack bottomFluid = bottom.tank.getFluid();
    if (!bottomFluid.isEmpty() && !bottomFluid.isFluidEqual(resource)) return 0;
    // A column whose bottom is empty must not hold another fluid higher up either.
    int totalFilled = 0;
    FluidStack toFill = resource.copy();
    TankBlockEntity current = bottom;
    while (current != null && !toFill.isEmpty()) {
      int filled = current.tank.fill(toFill, action);
      toFill.shrink(filled);
      totalFilled += filled;
      if (filled > 0 && action.execute()) current.hasNetworkUpdate = true;
      current = getTankAbove(current);
    }
    return totalFilled;
  }

  @Override
  public FluidStack drain(FluidStack resource, FluidAction action) {
    int before = getComparatorInputOverride();
    FluidStack drained = resource.isFluidEqual(getBottomTank().tank.getFluid()) ? drainBottom(resource.getAmount(), action) : FluidStack.EMPTY;
    if (!drained.isEmpty() && action.execute()) updateComparatorsIfChanged(before);
    return drained;
  }

  @Override
  public FluidStack drain(int maxDrain, FluidAction action) {
    int before = getComparatorInputOverride();
    FluidStack drained = drainBottom(maxDrain, action);
    if (!drained.isEmpty() && action.execute()) updateComparatorsIfChanged(before);
    return drained;
  }

  /** Original {@code drain()}: from the bottom tank; the tanks above flow down in the next ticks. */
  private FluidStack drainBottom(int maxDrain, FluidAction action) {
    TankBlockEntity bottom = getBottomTank();
    FluidStack drained = bottom.tank.drain(maxDrain, action);
    if (!drained.isEmpty() && action.execute()) bottom.hasNetworkUpdate = true;
    return drained;
  }

  /** Original {@code TileTank.calculateComparatorInputOverride()}: how full the counted column is, 0 to 15. */
  public int calculateComparatorInputOverride() {
    Column column = column();
    return (int) ((long) column.fluid().getAmount() * 15 / column.capacity());
  }

  /** The fluid of a column and the room of the tanks counted for it. */
  private record Column(FluidStack fluid, int capacity) {
  }

  /**
   * Original {@code getTankInfo()}: the fluid of the whole column, counted from the bottom tank up to the first tank
   * with another fluid; an empty bottom tank stands for itself only.
   */
  private Column column() {
    TankBlockEntity tile = getBottomTank();
    FluidStack fluid = tile.tank.getFluid().copy();
    int capacity = tile.tank.getCapacity();
    if (fluid.isEmpty()) return new Column(FluidStack.EMPTY, capacity);
    for (tile = getTankAbove(tile); tile != null; tile = getTankAbove(tile)) {
      FluidStack liquid = tile.tank.getFluid();
      if (!liquid.isEmpty()) {
        if (!liquid.isFluidEqual(fluid)) break;
        fluid.grow(liquid.getAmount());
      }
      capacity += tile.tank.getCapacity();
    }
    return new Column(fluid, capacity);
  }

  public int getComparatorInputOverride() {
    return cachedComparatorOverride;
  }

  @Override
  public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
    if (cap == ForgeCapabilities.FLUID_HANDLER) {
      return LazyOptional.of(() -> this).cast();
    }
    return super.getCapability(cap, side);
  }
}
