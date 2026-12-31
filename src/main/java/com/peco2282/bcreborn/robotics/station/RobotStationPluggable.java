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
package com.peco2282.bcreborn.robotics.station;

import com.peco2282.bcreborn.robotics.entity.RobotEntity;
import net.minecraftforge.energy.IEnergyStorage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.api.robots.DockingStation;
import com.peco2282.bcreborn.api.robots.IDockingStationProvider;
import com.peco2282.bcreborn.api.robots.RobotManager;
import com.peco2282.bcreborn.api.tiles.IDebuggable;
import com.peco2282.bcreborn.api.transport.IPipe;
import com.peco2282.bcreborn.api.transport.IPipeBlockEntity;
import com.peco2282.bcreborn.api.transport.pluggable.IPipePluggableItem;
import com.peco2282.bcreborn.api.transport.pluggable.IPipePluggableRenderer;
import com.peco2282.bcreborn.api.transport.pluggable.PipePluggable;
import com.peco2282.bcreborn.robotics.RoboticsItems;
import com.peco2282.bcreborn.transport.block.render.BoxQuads;
import com.peco2282.bcreborn.transport.pipe.pluggable.PlugPluggableRenderer;
import com.peco2282.bcreborn.transport.pipe.pluggable.PluggableBoxes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class RobotStationPluggable extends PipePluggable<RobotStationPluggable> implements IPipePluggableItem, IDebuggable,
  IDockingStationProvider, IEnergyStorage {

  private RobotStationState renderState = RobotStationState.Available;
  private DockingStationPipe station;
  private boolean isValid = false;

  public RobotStationPluggable() {
    super(BCRebornTransport.ROBOT_STATION);
  }

  @Override
  public void writeTag(CompoundTag nbt) {
    // Pipes send their pluggables as NBT; the client draws the station in the colour of its state.
    nbt.putByte("state", (byte) getRenderState().ordinal());
  }

  @Override
  public void readTag(CompoundTag nbt) {
    RobotStationState[] states = RobotStationState.values();
    int state = nbt.contains("state") ? nbt.getByte("state") : RobotStationState.Available.ordinal();
    renderState = state >= 0 && state < states.length ? states[state] : RobotStationState.Available;
  }

  @Override
  public ItemStack[] getDropItems(IPipeBlockEntity pipe) {
    return new ItemStack[]{new ItemStack(RoboticsItems.ROBOT_STATION.get())};
  }

  @Override
  @Nullable
  public DockingStation<?> getStation() {
    return station;
  }

  @Override
  public boolean isBlocking(IPipeBlockEntity pipe, Direction direction) {
    return true;
  }

  @Override
  public void invalidate() {
    if (station != null) {
      station.getPipe();
      if (!station.world.isClientSide) {
        RobotManager.serverRegistry(station.world).removeStation(station);
        isValid = false;
      }
    }
  }

  @Override
  public void validate(IPipeBlockEntity pipe, Direction direction) {
    if (!isValid && !pipe.getWorld().isClientSide) {
      station = (DockingStationPipe)
        RobotManager.serverRegistry(pipe.getWorld()).getStation(
          pipe.getPos(),
          direction);

      if (station == null) {
        station = new DockingStationPipe(pipe, direction);
        RobotManager.serverRegistry(pipe.getWorld()).registerStation(station);
      }

      isValid = true;
    }
  }

  @Override
  public AABB getBoundingBox(Direction side) {
    // Original DockingStationPluggable.getBoundingBox(): 0.25..0.75 wide, 0.125..0.251 from the face it is on.
    return com.peco2282.bcreborn.transport.pipe.pluggable.PluggableBoxes.box(side, 0.25f, 0.75f, 0.125f, 0.251f);
  }

  @Override
  public void update(IPipeBlockEntity pipe, Direction direction) {
    if (pipe.getWorld().isClientSide) return;
    // Original TileGenericPipe.validate(): a station that was loaded with its pipe is entered in the registry again.
    validate(pipe, direction);
    RobotStationState oldState = renderState;
    refreshRenderState();
    if (oldState != renderState) {
      pipe.scheduleRenderUpdate();
    }
  }

  private void refreshRenderState() {
    if (station == null) {
      renderState = RobotStationState.None;
      return;
    }
    this.renderState = station.isTaken()
      ? (station.isMainStation() ? RobotStationState.Linked : RobotStationState.Reserved)
      : RobotStationState.Available;
  }

  public RobotStationState getRenderState() {
    if (renderState == null) {
      renderState = RobotStationState.None;
    }
    return renderState;
  }

  @Override
  @OnlyIn(Dist.CLIENT)
  public IPipePluggableRenderer getRenderer() {
    return RobotStationPluggableRenderer.INSTANCE;
  }

  @Override
  public void writeData(FriendlyByteBuf stream) {
    refreshRenderState();
    stream.writeEnum(getRenderState());
  }

  @Override
  public boolean requiresRenderUpdate(PipePluggable<?> old) {
    return getRenderState() != ((RobotStationPluggable) old).getRenderState();
  }

  @Override
  public void readData(FriendlyByteBuf stream) {
    try {
      this.renderState = stream.readEnum(RobotStationState.class);
    } catch (ArrayIndexOutOfBoundsException e) {
      this.renderState = RobotStationState.None;
    }
  }

  @Override
  public RobotStationPluggable createPipePluggable(IPipe pipe, Direction side, ItemStack stack) {
    return new RobotStationPluggable();
  }

  /**
   * Original IEnergyReceiver.receiveEnergy(): a power pipe charges the robot docked on this station.
   */
  @Override
  public int receiveEnergy(int maxReceive, boolean simulate) {
    if (station != null && station.robotTaking() instanceof RobotEntity robot
      && robot.getDockingStation() == station) {
      return robot.receiveEnergy(maxReceive, simulate);
    }
    return 0;
  }

  @Override
  public int extractEnergy(int maxExtract, boolean simulate) {
    return 0;
  }

  @Override
  public int getEnergyStored() {
    return 0;
  }

  @Override
  public int getMaxEnergyStored() {
    return 0;
  }

  @Override
  public boolean canExtract() {
    return false;
  }

  @Override
  public boolean canReceive() {
    return true;
  }

  @Override
  public void getDebugInfo(List<String> info, Direction side, ItemStack debugger, Player player) {
    if (station == null) {
      info.add("RobotStationPluggable: No station found!");
    } else {
      refreshRenderState();
      info.add("Docking Station (side " + side.name() + ", " + getRenderState().name() + ")");
      if (station.robotTaking() != null && station.robotTaking() instanceof IDebuggable debuggable) {
        debuggable.getDebugInfo(info, Direction.UP, debugger, player);
      }
    }
  }

  public enum RobotStationState {
    None,
    Available,
    Reserved,
    Linked
  }

  @OnlyIn(Dist.CLIENT)
  public static class RobotStationPluggableRenderer implements IPipePluggableRenderer {
    private static final RobotStationPluggableRenderer INSTANCE = new RobotStationPluggableRenderer();
    private static final ResourceLocation TEXTURE_NONE = BCRebornTransport.location("block/pipes/pipe_robot_station");
    private static final ResourceLocation TEXTURE_RESERVED = BCRebornTransport.location("block/pipes/pipe_robot_station_reserved");
    private static final ResourceLocation TEXTURE_LINKED = BCRebornTransport.location("block/pipes/pipe_robot_station_linked");

    private static final float Z_FIGHT = 1.0f / 4096.0f;

    @Override
    public void renderPluggable(IPipe pipe, Direction side, PipePluggable<?> pipePluggable, int renderPass, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
      if (renderPass != 0) return;

      RobotStationState state = ((RobotStationPluggable) pipePluggable).getRenderState();
      ResourceLocation texture = switch (state) {
        case Reserved -> TEXTURE_RESERVED;
        case Linked -> TEXTURE_LINKED;
        default -> TEXTURE_NONE;
      };
      TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
      VertexConsumer consumer = buffer.getBuffer(RenderType.cutout());

      // The stem, then the plate the robot sits on.
      PlugPluggableRenderer.draw(poseStack.last(), consumer, sprite,
        PluggableBoxes.box(side, 0.4325f, 0.5675f, 0.0f, 0.1875f + Z_FIGHT),
        1, 1, 1, 1, packedLight, BoxQuads.ALL_FACES);
      PlugPluggableRenderer.draw(poseStack.last(), consumer, sprite,
        PluggableBoxes.box(side, 0.25f, 0.75f, 0.1875f, 0.25f + Z_FIGHT),
        1, 1, 1, 1, packedLight, BoxQuads.ALL_FACES);
    }
  }
}
