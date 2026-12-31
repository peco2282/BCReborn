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
import com.peco2282.bcreborn.api.tiles.IHasWork;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.common.fluids.SingleUseTank;
import com.peco2282.bcreborn.common.item.EnergyStorage;
import com.peco2282.bcreborn.factory.FactoryBlockEntityTypes;
import com.peco2282.bcreborn.factory.menu.RefineryMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;
import com.peco2282.bcreborn.api.recipes.BuildcraftRecipeRegistry;
import com.peco2282.bcreborn.api.recipes.RefineryRecipe;
import java.util.Comparator;
import net.minecraft.core.Direction;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

public class RefineryBlockEntity extends BuildCraftBlockEntity implements IFluidHandler, IHasWork, IEnergyStorage, MenuProvider {
  private int progress;
  private String recipeId = "";
  private LazyOptional<IFluidHandler> fluidCapability =
    LazyOptional.of(() -> this);

  public static int LIQUID_PER_SLOT = 4000;
  private final SafeTimeTracker updateNetworkTime = new SafeTimeTracker(com.peco2282.bcreborn.core.CoreConfig.getUpdateFactor());
  public SingleUseTank[] tanks = {new SingleUseTank(LIQUID_PER_SLOT), new SingleUseTank(LIQUID_PER_SLOT)};
  public FluidTank result = new FluidTank(LIQUID_PER_SLOT);
  /** What the current recipe makes, for the screen (original {@code craftingResult}). */
  private FluidStack craftingResult = FluidStack.EMPTY;
  public float animationSpeed = 1;
  public short animationStage = 0;
  public boolean isActive;

  public RefineryBlockEntity(BlockPos pos, BlockState state) {
    super(FactoryBlockEntityTypes.REFINERY.get(), pos, state);
    this.setBattery(new EnergyStorage(10000, 1500, 0));
  }

  /** The battery is set in the constructor and never removed, so it is never null here. */
  @Override
  public com.peco2282.bcreborn.common.item.EnergyStorage getBattery() {
    return java.util.Objects.requireNonNull(super.getBattery());
  }

  @Override
  public void tick(Level level, BlockPos pos, BlockState state) {
    if (level.isClientSide) {
      simpleAnimationIterate();
      return;
    }

    if (updateNetworkTime.markTimeIfDelay(level)) {
      level.sendBlockUpdated(pos, getBlockState(), getBlockState(), 3);
    }

    int previousProgress = progress;
    String previousRecipe = recipeId;
    var manager = BuildcraftRecipeRegistry.refinery();
    var recipe = manager.getRecipes().stream()
      .filter(r -> inputOrder(r) >= 0 && r.energy() >= 0 && !r.result().isEmpty())
      .min(Comparator.comparing(r -> r.id().toString())).orElse(null);
    FluidStack crafting = recipe == null ? FluidStack.EMPTY : recipe.result();
    boolean resultChanged = !crafting.isFluidStackIdentical(craftingResult);
    craftingResult = crafting.copy();
    boolean wasActive = isActive;
    isActive = false;
    if (recipe == null) {
      progress = 0;
      recipeId = "";
      decreaseAnimation();
    } else {
      if (!recipe.id().toString().equals(recipeId)) {
        progress = 0;
        recipeId = recipe.id().toString();
      }
      // Original: at work as soon as there is a recipe and room for its result; without energy the magnets slow down.
      isActive = result.fill(recipe.result(), FluidAction.SIMULATE) == recipe.result().getAmount();
      boolean running = isActive && getBattery().getEnergyStored() >= recipe.energy();
      if (running) increaseAnimation();
      else decreaseAnimation();
      if (running) {
        if (++progress >= Math.max(1, recipe.delay())) {
          int first = inputOrder(recipe);
          getBattery().useEnergy(recipe.energy(), recipe.energy(), false);
          tanks[first].drain(recipe.primaryAmount(), FluidAction.EXECUTE);
          if (recipe.secondary().isPresent()) tanks[1 - first].drain(recipe.secondaryAmount(), FluidAction.EXECUTE);
          result.fill(recipe.result().copy(), FluidAction.EXECUTE);
          progress = 0;
        }
      }
    }
    if (resultChanged || wasActive != isActive || isActive || previousProgress != progress || !previousRecipe.equals(recipeId)) setChanged();
  }

  // ---- Filters (original setFilter / getFilter / resetFilters) ----

  /** Original: moves the magnets on the client, with the speed the server sent. */
  private void simpleAnimationIterate() {
    if (animationSpeed > 1) moveMagnets();
    else if (animationStage > 0) animationStage--;
  }

  private void increaseAnimation() {
    if (animationSpeed < 2) animationSpeed = 2;
    else if (animationSpeed <= 5) animationSpeed += 0.1F;
    moveMagnets();
  }

  private void decreaseAnimation() {
    if (animationSpeed >= 1) {
      animationSpeed -= 0.1F;
      moveMagnets();
    } else if (animationStage > 0) {
      animationStage--;
    }
  }

  private void moveMagnets() {
    animationStage += (short) animationSpeed;
    if (animationStage > 300) animationStage = 100;
  }

  public Fluid getFilter(int tank) {
    return tanks[tank].getAcceptedFluid();
  }

  /** @param fluid the only fluid the tank takes from now on, {@code Fluids.EMPTY} for the next one that comes */
  public void setFilter(int tank, Fluid fluid) {
    tanks[tank].setAcceptedFluid(fluid);
    setChanged();
  }

  public void resetFilters() {
    for (SingleUseTank tank : tanks) tank.setAcceptedFluid(Fluids.EMPTY);
    setChanged();
  }

  public FluidStack getCraftingResult() {
    return craftingResult;
  }

  private int inputOrder(RefineryRecipe recipe) {
    for (int first = 0; first < 2; first++) {
      if (matches(tanks[first], recipe.primary(), recipe.primaryAmount())
        && (recipe.secondary().isEmpty() || matches(tanks[1 - first], recipe.secondary().get(), recipe.secondaryAmount()))) return first;
    }
    return -1;
  }

  private boolean matches(FluidTank tank, Ingredient ingredient, int amount) {
    // 既存の Ingredient API は液体のバケツを識別子として使い、消費量はmBで指定する。
    return amount > 0 && tank.getFluidAmount() >= amount
      && ingredient.test(new ItemStack(tank.getFluid().getFluid().getBucket()));
  }

  @Override
  public <T> LazyOptional<T> getCapability(
    Capability<T> cap, @Nullable Direction side) {
    if (cap == ForgeCapabilities.FLUID_HANDLER) return fluidCapability.cast();
    return super.getCapability(cap, side);
  }

  @Override
  public void invalidateCaps() {
    super.invalidateCaps();
    fluidCapability.invalidate();
  }

  @Override
  public void reviveCaps() {
    super.reviveCaps();
    fluidCapability = LazyOptional.of(() -> this);
  }

  @Override
  public void load(CompoundTag data) {
    super.load(data);
    tanks[0].readFromNBT(data.getCompound("tank1"));
    tanks[1].readFromNBT(data.getCompound("tank2"));
    result.readFromNBT(data.getCompound("result"));
    animationStage = data.getShort("animationStage");
    animationSpeed = data.getFloat("animationSpeed");
    isActive = data.getBoolean("isActive");
    progress = data.getInt("progress");
    recipeId = data.getString("recipeId");
    craftingResult = FluidStack.loadFluidStackFromNBT(data.getCompound("craftingResult"));
  }

  @Override
  public void saveAdditional(CompoundTag data) {
    super.saveAdditional(data);
    CompoundTag t1 = new CompoundTag();
    tanks[0].writeToNBT(t1);
    data.put("tank1", t1);
    CompoundTag t2 = new CompoundTag();
    tanks[1].writeToNBT(t2);
    data.put("tank2", t2);
    CompoundTag tr = new CompoundTag();
    result.writeToNBT(tr);
    data.put("result", tr);
    data.putShort("animationStage", animationStage);
    data.putFloat("animationSpeed", animationSpeed);
    data.putBoolean("isActive", isActive);
    data.putInt("progress", progress);
    data.putString("recipeId", recipeId);
    data.put("craftingResult", craftingResult.writeToNBT(new CompoundTag()));
  }

  @Override
  public boolean hasWork() {
    return isActive;
  }

  @Override
  public Component getDisplayName() {
    return Component.translatable("menu.bcrebornfactory.refinery");
  }

  @Nullable
  @Override
  public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
    return new RefineryMenu(id, playerInv, this);
  }

  @Override
  public int getTanks() {
    return 3;
  }

  @Override
  public FluidStack getFluidInTank(int tank) {
    if (tank < 2) return tanks[tank].getFluid();
    return result.getFluid();
  }

  @Override
  public int getTankCapacity(int tank) {
    return LIQUID_PER_SLOT;
  }

  @Override
  public boolean isFluidValid(int tank, FluidStack stack) {
    return tank < 2 && isIngredient(stack, tank == 0);
  }

  @Override
  public int fill(FluidStack resource, FluidAction action) {
    // Original TileRefinery.fill(): the first tank takes a fluid that is a first ingredient of some recipe, the
    // second tank one that is a second ingredient; anything else is refused.
    if (resource.isEmpty()) return 0;
    FluidStack remaining = resource.copy();
    int filled = 0;
    if (isIngredient(resource, true)) {
      filled += tanks[0].fill(remaining, action);
      remaining.shrink(filled);
    }
    if (!remaining.isEmpty() && isIngredient(resource, false)) {
      filled += tanks[1].fill(remaining, action);
    }
    if (filled > 0 && action.execute()) setChanged();
    return filled;
  }

  /** Whether the fluid is the first (or second) ingredient of a refinery recipe. */
  private static boolean isIngredient(FluidStack fluid, boolean first) {
    var manager = BuildcraftRecipeRegistry.refinery();
    ItemStack bucket = new ItemStack(fluid.getFluid().getBucket());
    for (RefineryRecipe recipe : manager.getRecipes()) {
      if (first ? recipe.primary().test(bucket) : recipe.secondary().map(ingredient -> ingredient.test(bucket)).orElse(false)) {
        return true;
      }
    }
    return false;
  }

  @Override
  public FluidStack drain(FluidStack resource, FluidAction action) {
    FluidStack drained = result.drain(resource, action);
    if (!drained.isEmpty() && action.execute()) setChanged();
    return drained;
  }

  @Override
  public FluidStack drain(int maxDrain, FluidAction action) {
    FluidStack drained = result.drain(maxDrain, action);
    if (!drained.isEmpty() && action.execute()) setChanged();
    return drained;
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
}
