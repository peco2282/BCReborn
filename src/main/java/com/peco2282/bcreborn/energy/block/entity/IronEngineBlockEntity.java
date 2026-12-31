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
package com.peco2282.bcreborn.energy.block.entity;

import com.peco2282.bcreborn.api.fuels.BuildcraftFuelRegistry;
import com.peco2282.bcreborn.api.fuels.ICoolant;
import com.peco2282.bcreborn.api.fuels.IFuel;
import com.peco2282.bcreborn.common.ResourceBuilder;
import com.peco2282.bcreborn.energy.EnergyBlockEntityTypes;
import com.peco2282.bcreborn.energy.fluids.Tank;
import com.peco2282.bcreborn.energy.fluids.TankManager;
import com.peco2282.bcreborn.energy.menu.IronEngineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class IronEngineBlockEntity extends EngineBlockEntityContainer<IronEngineBlockEntity> implements IFluidHandler, com.peco2282.bcreborn.core.statements.IBlockDefaultTriggers {

  @Override
  public boolean blockInventoryTriggers(Direction side) {
    return false;
  }

  /** Original: the engine offers its own fuel triggers instead of the tank ones. */
  @Override
  public boolean blockFluidHandlerTriggers(Direction side) {
    return true;
  }


  public static final float HEAT_PER_FE = 0.00023F;
  public static final float COOLDOWN_RATE = 0.05F;
  public static final int MAX_COOLANT_PER_TICK = 40;

  public static final int TANK_FUEL = 0;
  public static final int TANK_COOLANT = 1;

  private final TankManager<Tank> tankManager = new TankManager<>(
    new Tank("fuel", 10000),
    new Tank("coolant", 10000)
  );

  private int burnTime = 0;
  private int totalBurnTime = 0;
  private int penaltyCoolingTime = 0;
  /** Original {@code coolingBuffer}: cooling drawn from the coolant tank and not used yet. */
  private float coolingBuffer = 0.0f;
  /** Original {@code lastPowered}: whether the engine burned with a redstone signal last tick. */
  private boolean lastPowered = false;
  private IFuel currentFuel;
  private ResourceLocation currentFuelId;

  public IronEngineBlockEntity(BlockPos p_155229_, BlockState p_155230_) {
    super(EnergyBlockEntityTypes.IRON_ENGINE.get(), p_155229_, p_155230_, 1);
    configureEnergy(100000, Integer.MAX_VALUE);
  }

  @Override
  protected ResourceBuilder getEngineResource() {
    return ResourceBuilder.energy("iron_engine");
  }

  @Override
  public boolean isFuelable(ItemStack stack) {
    return false;
  }

  /** Original {@code TileEngineIron.getPistonSpeed()}: 0.07 * heat on the server, 0.04 to 0.07 by stage on the client. */
  @Override
  protected float getPistonSpeed() {
    if (level != null && !level.isClientSide) return Math.max(0.07f * getHeatLevel(), 0.01f);
    return switch (energyStage) {
      case BLUE -> 0.04f;
      case GREEN -> 0.05f;
      case YELLOW -> 0.06f;
      case RED -> 0.07f;
      default -> 0;
    };
  }

  /** Original {@code TileEngineIron.isActive()}: no power is sent during the cooling penalty. */
  @Override
  protected boolean canSendPower() {
    return penaltyCoolingTime <= 0;
  }

  @Override
  public boolean isBurning() {
    return isRedstonePowered && burnTime > 0 && currentFuel != null && penaltyCoolingTime <= 0 && !isOverheated();
  }

  /**
   * Original {@code TileEngineIron.isItemValidForSlot}: a solid coolant (ice, packed ice) or a container of a fluid
   * the engine takes.
   */
  @Override
  public boolean canPlaceItem(int slot, ItemStack stack) {
    if (stack.isEmpty()) return false;
    if (BuildcraftFuelRegistry.getCoolantManager().getSolidCoolant(com.peco2282.bcreborn.api.core.StackKey.stack(stack.copyWithCount(1))) != null) {
      return true;
    }
    return net.minecraftforge.fluids.FluidUtil.getFluidContained(stack)
      .map(fluid -> isFluidValid(TANK_FUEL, fluid) || isFluidValid(TANK_COOLANT, fluid)).orElse(false);
  }

  /**
   * Original {@code engineUpdate()}: a fluid container in the slot is emptied into the tanks, and above 40 heat a
   * solid coolant melts into coolant.
   */
  private void useSlotItem() {
    ItemStack stack = getItem(0);
    if (stack.isEmpty()) return;
    FluidStack liquid = net.minecraftforge.fluids.FluidUtil.getFluidContained(stack).orElse(FluidStack.EMPTY);
    if (liquid.isEmpty() && heat > MIN_HEAT * 2) {
      var coolant = BuildcraftFuelRegistry.getCoolantManager().getSolidCoolant(com.peco2282.bcreborn.api.core.StackKey.stack(stack.copyWithCount(1)));
      if (coolant != null) liquid = coolant.getFluidFromSolidCoolant(stack.copyWithCount(1));
    }
    if (liquid == null || liquid.isEmpty()) return;
    if (fill(liquid, FluidAction.SIMULATE) == liquid.getAmount()) {
      fill(liquid, FluidAction.EXECUTE);
      // Original InvUtils.consumeItem(): a bucket leaves the empty bucket behind.
      if (stack.getCount() == 1 && stack.hasCraftingRemainingItem()) {
        setItem(0, stack.getCraftingRemainingItem());
      } else {
        stack.shrink(1);
        setItem(0, stack);
      }
    }
  }

  @Override
  protected void engineUpdate() {
    super.engineUpdate();
    useSlotItem();
    // Fuel registries may not yet be initialized when NBT is loaded.
    if (burnTime > 0 && currentFuel == null) {
      if (currentFuelId != null) {
        java.util.Optional.ofNullable(net.minecraftforge.registries.ForgeRegistries.FLUIDS.getValue(currentFuelId)).ifPresent(fluid ->
          currentFuel = BuildcraftFuelRegistry.getFuelManager().getFuel(fluid));
      }
      if (currentFuel == null) {
        // Missing or removed fuel stops safely rather than leaving a deadlocked burn.
        burnTime = 0;
        currentFuelId = null;
      }
      setChanged();
    }
  }

  @Override
  public void updateProgress() {
    if (isRedstonePowered && burnTime <= 0 && !isOverheated() && penaltyCoolingTime <= 0) {
      FluidStack fuelStack = tankManager.get(TANK_FUEL).getFluid();
      if (!fuelStack.isEmpty()) {
        IFuel fuel = BuildcraftFuelRegistry.getFuelManager().getFuel(fuelStack.getFluid());
        if (fuel != null && fuel.getBurnTimePerMilliBucket() > 0 && fuelStack.getAmount() >= 1) {
          currentFuel = fuel;
          currentFuelId = net.minecraftforge.registries.ForgeRegistries.FLUIDS.getKey(fuelStack.getFluid());
          burnTime = fuel.getBurnTimePerMilliBucket();
          totalBurnTime = burnTime;
          tankManager.get(TANK_FUEL).drain(1, FluidAction.EXECUTE);
          setActive(true);
          setChanged();
        }
      }
    }
  }

  /** Original {@code TileEngineIron.overheat()}: the remaining coolant evaporates as a penalty. */
  @Override
  public void overheat() {
    super.overheat();
    tankManager.get(TANK_COOLANT).drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
    setChanged();
  }

  /**
   * Original {@code getBiomeTempScalar()}: hot biomes heat the engine faster and cool it slower, cold ones the
   * other way round (1 at a biome temperature of 1).
   */
  private float getBiomeTempScalar() {
    float temperature = getLevel().getBiome(worldPosition).value().getBaseTemperature();
    return (temperature - 1.0F) * 0.5F + 1.0F;
  }

  @Override
  public void burning() {
    if (!isBurning()) return;
    if (burnTime > 0 && currentFuel != null) {
      if (this.energyStorage != null) {
        float mult = getOutputMultiplier();
        // The fuel API supplies FE/t; do not apply an implicit MJ conversion here.
        int gen = Math.round(currentFuel.getPowerPerCycle() * mult);
        currentOutput = gen;
        this.energyStorage.generateEnergy(gen, false);
      }
      burnTime--;
      setChanged();

      heat += currentFuel.getPowerPerCycle() * HEAT_PER_FE * getBiomeTempScalar();
      lastPowered = true;

      if (burnTime <= 0) {
        // Take the next mB at once, so the ACTIVE block state does not flip off and on for every mB burnt.
        updateProgress();
        if (burnTime <= 0) setActive(false);
      }
    }
  }

  @Override
  protected void updateHeatAndStage(boolean burning) {
    // Original TileEngineIron.updateHeat(): an overheated engine only cools slowly, without its coolant.
    if (isOverheated()) {
      if (heat > MIN_HEAT) heat = Math.max(MIN_HEAT, heat - COOLDOWN_RATE);
      return;
    }
    // Original burn(): losing the redstone signal after burning costs 10 ticks of cooling first.
    if (!isRedstonePowered && lastPowered && penaltyCoolingTime <= 0) {
      lastPowered = false;
      penaltyCoolingTime = 10;
    }
    // TileEngineIron owns a real temperature rather than deriving it from its
    // energy buffer. Match the 1.7.10 natural/coolant cooling thresholds.
    if (heat > MIN_HEAT && (penaltyCoolingTime > 0 || !isRedstonePowered)) {
      heat = Math.max(MIN_HEAT, heat - COOLDOWN_RATE);
      coolEngine(MIN_HEAT);
    } else if (heat > IDEAL_HEAT) {
      coolEngine(IDEAL_HEAT);
    }
    if (heat <= MIN_HEAT) {
      heat = MIN_HEAT;
      if (penaltyCoolingTime > 0) penaltyCoolingTime--;
    }

    applyStage();
  }

  /** Original {@code coolEngine()}: takes the heat above {@code idealHeat} out of the cooling buffer. */
  private void coolEngine(float idealHeat) {
    float extraHeat = heat - idealHeat;
    if (coolingBuffer < extraHeat) fillCoolingBuffer();
    if (coolingBuffer >= extraHeat) {
      coolingBuffer -= extraHeat;
      heat -= extraHeat;
      return;
    }
    heat -= coolingBuffer;
    coolingBuffer = 0.0f;
  }

  /** Original {@code fillCoolingBuffer()}: up to 40 mB of coolant a tick, less effective in hot biomes. */
  private void fillCoolingBuffer() {
    FluidStack coolantStack = tankManager.get(TANK_COOLANT).getFluid();
    if (coolantStack.isEmpty()) return;
    ICoolant coolant = BuildcraftFuelRegistry.getCoolantManager().getCoolant(coolantStack.getFluid());
    if (coolant == null) return;
    int amount = Math.min(MAX_COOLANT_PER_TICK, coolantStack.getAmount());
    coolingBuffer += amount * coolant.getDegreesCoolingPerMB(heat) / getBiomeTempScalar();
    tankManager.get(TANK_COOLANT).drain(amount, FluidAction.EXECUTE);
  }

  @Override
  public void load(CompoundTag data) {
    super.load(data);
    // Older worlds saved an output limit of 100 RF a tick; the original had none.
    configureEnergy(100000, Integer.MAX_VALUE);
    tankManager.readTag(data);
    burnTime = data.getInt("burnTime");
    totalBurnTime = data.getInt("totalBurnTime");
    penaltyCoolingTime = data.getInt("penaltyCoolingTime");
    coolingBuffer = data.getFloat("coolingBuffer");
    lastPowered = data.getBoolean("lastPowered");
    currentFuel = null;
    currentFuelId = data.contains("currentFuel") ? ResourceLocation.tryParse(data.getString("currentFuel")) : null;
  }

  @Override
  public void saveAdditional(CompoundTag data) {
    super.saveAdditional(data);
    tankManager.writeTag(data);
    data.putInt("burnTime", burnTime);
    data.putInt("totalBurnTime", totalBurnTime);
    data.putInt("penaltyCoolingTime", penaltyCoolingTime);
    data.putFloat("coolingBuffer", coolingBuffer);
    data.putBoolean("lastPowered", lastPowered);
    if (burnTime > 0 && currentFuelId != null) data.putString("currentFuel", currentFuelId.toString());
  }

  @Override
  public IronEngineMenu createMenu(int p_58627_, Inventory p_58628_) {
    return new IronEngineMenu(p_58627_, p_58628_, this);
  }

  public int getBurnTime() {
    return burnTime;
  }

  public int getTotalBurnTime() {
    return totalBurnTime;
  }

  /**
   * Returns the number of fluid storage units ("tanks") available
   *
   * @return The number of tanks available
   */
  @Override
  public int getTanks() {
    return tankManager.getTanks();
  }

  @Override
  public FluidStack getFluidInTank(int tank) {
    return tankManager.get(tank).getFluid();
  }

  @Override
  public int getTankCapacity(int tank) {
    return tankManager.get(tank).getCapacity();
  }

  @Override
  public boolean isFluidValid(int tank, FluidStack stack) {
    if (tank == TANK_FUEL) {
      return BuildcraftFuelRegistry.getFuelManager().getFuel(stack.getFluid()) != null;
    } else if (tank == TANK_COOLANT) {
      return BuildcraftFuelRegistry.getCoolantManager().getCoolant(stack.getFluid()) != null;
    }
    return false;
  }

  @Override
  public int fill(FluidStack resource, FluidAction action) {
    int filled = 0;
    if (isFluidValid(TANK_FUEL, resource)) {
      filled = tankManager.get(TANK_FUEL).fill(resource, action);
    } else if (isFluidValid(TANK_COOLANT, resource)) {
      filled = tankManager.get(TANK_COOLANT).fill(resource, action);
    }
    if (filled > 0 && action.execute()) setChangedWithoutSync(); // an idle engine's chunk is saved only if marked
    return filled;
  }

  @Override
  public FluidStack drain(FluidStack resource, FluidAction action) {
    FluidStack drained = tankManager.drain(resource, action);
    if (!drained.isEmpty() && action.execute()) setChangedWithoutSync();
    return drained;
  }

  @Override
  public FluidStack drain(int maxDrain, FluidAction action) {
    // Original: without a fluid named, only fuel comes out.
    FluidStack drained = tankManager.get(TANK_FUEL).drain(maxDrain, action);
    if (!drained.isEmpty() && action.execute()) setChangedWithoutSync();
    return drained;
  }

  @Override
  public <C> @NotNull LazyOptional<C> getCapability(Capability<C> cap, @Nullable Direction side) {
    // Original canFill() / canDrain(): every side except the one the engine outputs to.
    if (cap == ForgeCapabilities.FLUID_HANDLER && side == getOrientation()) return LazyOptional.empty();
    if (cap == ForgeCapabilities.FLUID_HANDLER) {
      return LazyOptional.of(() -> this).cast();
    }
    return super.getCapability(cap, side);
  }

  @Override
  public Component getDisplayName() {
    return Component.translatable("menu.bcrebornenergy.iron_engine");
  }

  /** Original {@code TileEngineIron.hasFuelBelowThreshold()}: an empty tank counts as below. */
  public boolean hasFuelBelowThreshold(float threshold) {
    return belowThreshold(TANK_FUEL, threshold);
  }

  /** Original {@code TileEngineIron.hasCoolantBelowThreshold()}. */
  public boolean hasCoolantBelowThreshold(float threshold) {
    return belowThreshold(TANK_COOLANT, threshold);
  }

  private boolean belowThreshold(int tankIndex, float threshold) {
    var tank = tankManager.get(tankIndex);
    if (tank.getFluid().isEmpty()) return true;
    return (float) tank.getFluidAmount() / (float) tank.getCapacity() < threshold;
  }
}
