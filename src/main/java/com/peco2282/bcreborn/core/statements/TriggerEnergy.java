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
package com.peco2282.bcreborn.core.statements;

import com.peco2282.bcreborn.BCRebornCore;
import com.peco2282.bcreborn.api.statements.IStatementContainer;
import com.peco2282.bcreborn.api.statements.IStatementParameter;
import com.peco2282.bcreborn.api.statements.ITriggerInternal;
import com.peco2282.bcreborn.common.utils.StringUtils;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.transport.EnergyTransportModule;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

import java.util.function.Function;
import org.jetbrains.annotations.Nullable;

public class TriggerEnergy extends BCStatement implements ITriggerInternal {

  private final boolean high;

  public TriggerEnergy(boolean high) {
    super(BCRebornCore.location("energy_stored" + (high ? "high" : "low")));

    this.high = high;
  }

  @Override
  public String getDescription() {
    return StringUtils.localize("gate.trigger.machine.energyStored." + (high ? "high" : "low"));
  }

  /** Original {@code isActive()}: above 95% (high) or below 5% (low) of the storage seen from {@code side}. */
  protected boolean isActive(@Nullable BlockEntity tile, @Nullable Direction side) {
    if (tile == null) return false;
    return tile.getCapability(ForgeCapabilities.ENERGY, side).map(storage -> {
      if (storage.getMaxEnergyStored() > 0) {
        float level = (float) storage.getEnergyStored() / (float) storage.getMaxEnergyStored();
        return high ? level > 0.95F : level < 0.05F;
      }
      return false;
    }).orElse(false);
  }

  /**
   * Original {@code isTriggeringPipe()}: the gate sits on a power pipe that stores energy. Other pipes (a wooden
   * pipe's extraction battery) and machines only count as neighbours.
   */
  public static boolean isTriggeringPipe(@Nullable BlockEntity tile) {
    return sourcePipe(tile) != null;
  }

  /** The energy of a Wood or Emerald kinesis pipe. It has no capability without a side: power needs one to come in. */
  @Nullable
  private static EnergyTransportModule sourcePipe(@Nullable BlockEntity tile) {
    EnergyTransportModule module = tile instanceof PipeBlockEntity pipe ? pipe.getEnergyTransportModule() : null;
    return module != null && module.isSource() ? module : null;
  }

  /** Original {@code getTriggeringNeighbor()}: the first neighbour that has an energy storage towards the gate. */
  @Nullable
  public static Direction getTriggeringNeighbor(@Nullable BlockEntity parent) {
    if (parent == null || parent.getLevel() == null) return null;
    for (Direction side : Direction.values()) {
      BlockEntity tile = parent.getLevel().getBlockEntity(parent.getBlockPos().relative(side));
      if (tile != null && tile.getCapability(ForgeCapabilities.ENERGY, side.getOpposite()).isPresent()) {
        return side;
      }
    }
    return null;
  }

  @Override
  @OnlyIn(Dist.CLIENT)
  public void registerIcons(Function<ResourceLocation, TextureAtlasSprite> textureGetter) {
    icon = textureGetter.apply(BCRebornCore.location("triggers/trigger_energy_storage_" + (high ? "high" : "low")));
  }

  @Override
  public boolean isTriggerActive(@Nullable IStatementContainer source, IStatementParameter[] parameters) {
    if (source == null) return false;
    BlockEntity tile = source.getTile();
    if (tile == null) return false;
    EnergyTransportModule sourcePipe = sourcePipe(tile);
    if (sourcePipe != null) return sourcePipe.isSourceLevel(high);
    Direction side = getTriggeringNeighbor(tile);
    net.minecraft.world.level.Level level = tile.getLevel();
    return side != null && level != null && isActive(level.getBlockEntity(tile.getBlockPos().relative(side)), side.getOpposite());
  }
}
