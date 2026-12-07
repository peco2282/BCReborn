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

import com.peco2282.bcreborn.common.ResourceBuilder;
import com.peco2282.bcreborn.common.block.entity.EngineBlockEntity;
import com.peco2282.bcreborn.energy.EnergyBlockEntityTypes;
import com.peco2282.bcreborn.api.transport.PowerMode;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Original {@code TileEngineCreative}: while it has a redstone signal it makes the RF of its power mode every tick
 * (M2 to M128, 20 to 1280 RF/t), and holds one tick's worth. A wrench switches the mode.
 */
public class CreativeEngineBlockEntity extends EngineBlockEntity<CreativeEngineBlockEntity> {
  private PowerMode powerMode = PowerMode.M2;

  public CreativeEngineBlockEntity(BlockPos p_155229_, BlockState p_155230_) {
    super(EnergyBlockEntityTypes.CREATIVE_ENGINE.get(), p_155229_, p_155230_);
    applyPowerMode();
  }

  public PowerMode getPowerMode() {
    return powerMode;
  }

  public void setPowerMode(PowerMode mode) {
    powerMode = mode;
    applyPowerMode();
    setChanged();
  }

  /**
   * Original {@code onBlockActivated()} with a wrench: the next mode, an empty buffer, and a chat message for a
   * real player.
   */
  @Override
  public boolean onWrenched(Player player) {
    cyclePowerMode(player);
    return true;
  }

  public void cyclePowerMode(Player player) {
    powerMode = powerMode.getNext();
    applyPowerMode();
    energyStorage.clearEnergy();
    if (!(player instanceof net.minecraftforge.common.util.FakePlayer)) {
      player.displayClientMessage(Component.translatable("chat.bcreborn.engine.creative.mode", powerMode.maxPower), false);
    }
    setChanged();
  }

  /** Original {@code getMaxEnergy()} / {@code getIdealOutput()}: one tick of the mode. */
  private void applyPowerMode() {
    configureEnergy(powerMode.maxPower, powerMode.maxPower);
  }

  @Override
  protected ResourceBuilder getEngineResource() {
    return ResourceBuilder.energy("creative_engine");
  }

  @Override
  public boolean isFuelable(ItemStack stack) {
    return false;
  }

  /** Original {@code isBurning()}: only with a redstone signal. */
  @Override
  public boolean isBurning() {
    return isRedstonePowered;
  }

  @Override
  public void updateProgress() {

  }

  @Override
  public void overheat() {

  }

  @Override
  public void explode() {

  }

  /** Original {@code engineUpdate()}: the mode's RF every powered tick. */
  @Override
  public void burning() {
    energyStorage.generateEnergy(powerMode.maxPower, false);
  }

  /** Original {@code getPistonSpeed()}: faster for the higher modes. */
  @Override
  protected float getPistonSpeed() {
    return 0.02F * (powerMode.ordinal() + 1);
  }

  @Override
  public void load(CompoundTag data) {
    super.load(data);
    powerMode = data.contains("mode") ? PowerMode.VALUES[Math.floorMod(data.getByte("mode"), PowerMode.VALUES.length)] : PowerMode.M2;
    applyPowerMode();
  }

  @Override
  public void saveAdditional(CompoundTag data) {
    super.saveAdditional(data);
    data.putByte("mode", (byte) powerMode.ordinal());
  }

  @Override
  public void writeData(FriendlyByteBuf stream) {
    super.writeData(stream);
    stream.writeByte(powerMode.ordinal());
  }

  @Override
  public void readData(FriendlyByteBuf stream) {
    super.readData(stream);
    powerMode = PowerMode.VALUES[Math.floorMod(stream.readUnsignedByte(), PowerMode.VALUES.length)];
    applyPowerMode();
  }

  /** Original {@code TileEngineCreative.updateHeat()}: the creative engine has no temperature. */
  @Override
  protected void updateHeatAndStage(boolean burning) {
  }

  /** Original {@code TileEngineCreative.computeEnergyStage()}: always blue, so it never overheats. */
  @Override
  protected EnergyStage computeStageFromHeat(float h) {
    return EnergyStage.BLUE;
  }

}
