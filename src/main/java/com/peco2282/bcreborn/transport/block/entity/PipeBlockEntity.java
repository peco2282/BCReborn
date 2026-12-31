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
package com.peco2282.bcreborn.transport.block.entity;

import com.peco2282.bcreborn.transport.stripes.StripesPipe;
import com.peco2282.bcreborn.transport.pipe.pluggable.PowerAdapterPluggable;
import com.peco2282.bcreborn.api.gates.IGate;
import com.peco2282.bcreborn.api.tiles.IDebuggable;
import com.peco2282.bcreborn.api.transport.IPipe;
import com.peco2282.bcreborn.api.transport.IPipeBlockEntity;
import com.peco2282.bcreborn.api.transport.PipeManager;
import com.peco2282.bcreborn.api.transport.PipeWire;
import com.peco2282.bcreborn.api.transport.pluggable.PipePluggable;
import com.peco2282.bcreborn.common.SimpleInventory;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.api.transport.PowerMode;
import com.peco2282.bcreborn.common.item.EnergyStorage;
import com.peco2282.bcreborn.common.packet.BCNetworkManager;
import com.peco2282.bcreborn.transport.pipe.extraction.FluidExtractionBattery;
import com.peco2282.bcreborn.transport.TransportBlockEntityTypes;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import com.peco2282.bcreborn.transport.pipe.TravelingItem;
import com.peco2282.bcreborn.transport.pipe.behaviour.PipeBehaviour;
import com.peco2282.bcreborn.transport.pipe.runtime.EmzuliState;
import com.peco2282.bcreborn.transport.pipe.runtime.PipeRuntime;
import com.peco2282.bcreborn.transport.pipe.transport.EnergyTransportModule;
import com.peco2282.bcreborn.transport.pipe.transport.FluidTransportModule;
import com.peco2282.bcreborn.transport.pipe.transport.PipeEnergyStorage;
import com.peco2282.bcreborn.transport.gates.GatePluggable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import com.peco2282.bcreborn.transport.pipe.behaviour.impl.PipeColorLogic;
import java.util.Collection;
import com.peco2282.bcreborn.transport.gates.Gate;
import com.peco2282.bcreborn.api.statements.StatementSlot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Forge BlockEntity lifecycle holder.
 * <p>
 * Responsibilities:
 * - Minecraft/Forge lifecycle and network serialization entry points
 * - Capability exposure
 * - tick delegation
 * - pluggable hosting
 * </p>
 * Pipe state and transport selection are owned by {@link PipeRuntime}.
 */
public class PipeBlockEntity extends BuildCraftBlockEntity implements IPipeBlockEntity, IDebuggable {
  public final SideProperties sideProperties = new SideProperties();
  private final PipeRuntime runtime;
  // Capability lazy optionals
  private final LazyOptional<IItemHandler> itemHandlerCap = LazyOptional.of(() -> new PipeItemHandler(this, null));
  /**
   * One item handler per side so inserted items enter from the side they came from (they used to always enter
   * from UP) and closed valve inputs can refuse them.
   */
  private final Map<Direction, LazyOptional<IItemHandler>> itemSideCaps = new EnumMap<>(Direction.class);
  {
    for (Direction dir : Direction.values()) {
      itemSideCaps.put(dir, LazyOptional.of(() -> new PipeItemHandler(this, dir)));
    }
  }
  private final Map<Direction, LazyOptional<IEnergyStorage>> energySideCapsMap = new EnumMap<>(Direction.class);
  private final IPipe pipeApi = new IPipe() {
    @Override
    public IPipeBlockEntity getBlockEntity() {
      return PipeBlockEntity.this;
    }

    @Override
    @Nullable
    public IGate getGate(Direction side) {
      if (getPipePluggable(side) instanceof GatePluggable gate) {
        gate.onAttachedPipe(PipeBlockEntity.this, side);
        return gate.realGate;
      }
      return null;
    }

    @Override
    public boolean hasGate(Direction side) {
      return getGate(side) != null;
    }

    @Override
    public boolean isWired(PipeWire wire) {
      return runtime.isWired(wire);
    }

    @Override
    public boolean isWireActive(PipeWire wire) {
      return runtime.isWireActive(wire);
    }
  };
  private LazyOptional<IFluidHandler> fluidHandlerCap = LazyOptional.empty();
  private final Map<Direction, LazyOptional<IFluidHandler>> fluidSideCaps = new EnumMap<>(Direction.class);
  private LazyOptional<IEnergyStorage> energyCap = LazyOptional.empty();

  /**
   * The factory of every pipe block entity type, used when a pipe is loaded from a save. The kind of pipe comes from
   * the block: with a wrong type the client drops the synced data and the server gives the pipe no ticker.
   */
  public PipeBlockEntity(BlockPos pos, BlockState state) {
    this(pos, state,
      state.getBlock() instanceof PipeBlock pipe ? pipe.getTransportType() : PipeType.ITEM,
      state.getBlock() instanceof PipeBlock pipe ? pipe.getPipeMaterial() : PipeMaterial.IRON);
  }

  public PipeBlockEntity(BlockPos pos, BlockState state, PipeType type, PipeMaterial material) {
    super(getBlockEntityType(type), pos, state);
    runtime = new PipeRuntime(this, type, material);
    rebuildCapabilities();
    configureExtractionBattery();
  }

  public static BlockEntityType<PipeBlockEntity> getBlockEntityType(PipeType type) {
    return switch (type) {
      case ITEM -> TransportBlockEntityTypes.ITEM_PIPE.get();
      case FLUID -> TransportBlockEntityTypes.FLUID_PIPE.get();
      case ENERGY -> TransportBlockEntityTypes.ENERGY_PIPE.get();
      case STRUCTURE -> TransportBlockEntityTypes.STRUCTURE_PIPE.get();
    };
  }

  private void rebuildCapabilities() {
    fluidHandlerCap.invalidate();
    fluidSideCaps.values().forEach(LazyOptional::invalidate);
    fluidSideCaps.clear();
    energyCap.invalidate();
    energySideCapsMap.values().forEach(LazyOptional::invalidate);
    energySideCapsMap.clear();
    FluidTank fluidTank = runtime.fluidTank();
    EnergyStorage energyStorage = runtime.energyStorage();
    EnergyTransportModule energyTransportModule = runtime.energyTransport();
    if (fluidTank != null) {
      var handler = new PipeFluidHandler(this, fluidTank);
      this.fluidHandlerCap = LazyOptional.of(() -> handler);
      for (Direction dir : Direction.values()) {
        PipeFluidHandler sidedHandler = new PipeFluidHandler(this, fluidTank, dir);
        fluidSideCaps.put(dir, LazyOptional.of(() -> sidedHandler));
      }
    } else {
      this.fluidHandlerCap = LazyOptional.empty();
    }
    this.energyCap = (energyStorage != null) ? LazyOptional.of(() -> energyStorage) : LazyOptional.empty();
    if (energyTransportModule != null) {
      for (Direction dir : Direction.values()) {
        energySideCapsMap.put(dir, LazyOptional.of(() -> new PipeEnergyStorage(energyTransportModule, dir)));
      }
    } else {
      for (Direction dir : Direction.values()) {
        energySideCapsMap.put(dir, LazyOptional.empty());
      }
    }
  }

  /**
   * Wood-family extraction pipes (original {@code PipeItemsWood} and its subclasses Emerald / Emzuli, plus the
   * Wood and Emerald fluid pipes) store engine power in a battery and spend it to extract.
   */
  private boolean usesExtractionBattery() {
    PipeMaterial material = runtime.material();
    if ((material == PipeMaterial.STRIPES || material == PipeMaterial.OBSIDIAN) && runtime.type() == PipeType.ITEM) return true;
    return (material == PipeMaterial.WOOD || material == PipeMaterial.EMERALD || material == PipeMaterial.EMZULI)
        && (runtime.type() == PipeType.ITEM || runtime.type() == PipeType.FLUID);
  }

  private void configureExtractionBattery() {
    boolean needsBattery = usesExtractionBattery();
    if (needsBattery && getBattery() == null) {
      // Original PipeItemsWood: RFBattery(2560, 80, 0), filled by engines and emptied by every pull.
      setBattery(newExtractionBattery(0));
    } else if (!needsBattery) {
      setBattery(null);
    }
  }

  public PipeRuntime getRuntime() {
    return runtime;
  }

  public int getTicksSincePull() {
    return runtime.ticksSincePull();
  }

  public void resetTicksSincePull() {
    runtime.resetTicksSincePull();
  }

  public PipeBehaviour getBehaviour() {
    return runtime.behaviour();
  }

  public void setBehaviour(PipeBehaviour behaviour) {
    runtime.setBehaviour(behaviour);
  }

  // ---- アイテム輸送 ----

  @Override
  public void tick(Level level, BlockPos pos, BlockState state) {
    for (Direction side : Direction.values()) {
      var pluggable = getPipePluggable(side);
      if (pluggable != null) pluggable.update(this, side);
    }
    runtime.tick(level, pos, state);
  }

  public int getExtractionEnergy() {
    if (getBattery() != null) {
      return getBattery().getEnergyStored();
    }
    return 0;
  }

  /**
   * Original batteries: PipeItemsWood {@code RFBattery(2560, 80, 0)}, PipeItemsStripes {@code RFBattery(16000, 640, 0)};
   * the wooden and emerald fluid pipes keep the fluid they may pull, PipeFluidsWood {@code liquidToExtract}
   * ({@link FluidExtractionBattery}).
   */
  private EnergyStorage newExtractionBattery(int stored) {
    if (runtime.type() == PipeType.FLUID) {
      return new FluidExtractionBattery(stored, () -> level == null || com.peco2282.bcreborn.transport.pipe.behaviour.impl.WoodPipeLogic.hasSource(this));
    }
    if (runtime.material() == PipeMaterial.STRIPES) {
      return new EnergyStorage(StripesPipe.BATTERY, StripesPipe.MAX_RECEIVE, 0, Math.min(stored, StripesPipe.BATTERY));
    }
    if (runtime.material() == PipeMaterial.OBSIDIAN) {
      // Original PipeItemsObsidian: RFBattery(2560, 640, 0).
      return new EnergyStorage(2560, 640, 0, Math.min(stored, 2560));
    }
    return new EnergyStorage(2560, 80, 0, Math.min(stored, 2560));
  }

  /** The side a gate's "pipe direction" action sets for a stripes pipe (original {@code actionDir}); not saved. */
  @Nullable
  private Direction stripesActionDirection;
  /** Set while {@code PipeExtensionListener} moves this pipe, so removing it drops nothing. */
  private boolean moving;
  /** Set right before a player in creative mode removes this pipe, so that nothing drops. */
  private boolean brokenInCreative;

  public boolean isBrokenInCreative() {
    return brokenInCreative;
  }

  public void setBrokenInCreative() {
    brokenInCreative = true;
  }

  /** The caller has taken everything out of this pipe before removing it, so nothing drops either. */
  public void setDropsTaken() {
    brokenInCreative = true;
  }

  @Nullable
  public Direction getStripesActionDirection() {
    return stripesActionDirection;
  }

  public void setStripesActionDirection(@Nullable Direction direction) {
    stripesActionDirection = direction;
  }

  public boolean isMoving() {
    return moving;
  }

  public void setMoving(boolean moving) {
    this.moving = moving;
  }

  /** Original {@code battery.setEnergy(0)} after a pull. */
  public void setExtractionEnergy(int amount) {
    if (getBattery() != null) {
      getBattery().setEnergy(amount);
    }
  }

  public void consumeExtractionEnergy(int amount) {
    if (getBattery() != null) {
      getBattery().useEnergy(0, amount, false);
    }
  }

  public void injectItem(ItemStack stack, Direction from) {
    injectItemWithSpeed(stack, from, runtime.material().getItemSpeed());
  }

  public void injectItemWithSpeed(ItemStack stack, Direction from, float speed) {
    runtime.injectItem(stack, from, speed);
  }

  /** Injects an item that keeps its paint (original {@code TravelingItem.color}) from the previous pipe. */
  public void injectItemWithSpeed(ItemStack stack, Direction from, float speed, @Nullable DyeColor color) {
    runtime.injectItem(stack, from, speed, color);
  }

  public void dropItems() {
    runtime.dropItems();
  }

  // ---- Fluid ----

  public List<TravelingItem> getTravelingItems() {
    return runtime.travelingItems();
  }

  @Nullable
  public FluidTank getFluidTank() {
    return runtime.fluidTank();
  }

  @Nullable
  public FluidTransportModule getFluidTransportModule() {
    return runtime.fluidTransport();
  }

  public int getFluidRoundRobinIndex() {
    return runtime.fluidRoundRobinIndex();
  }

  // ---- Energy ----

  public void advanceFluidRoundRobin(int size) {
    runtime.advanceFluidRoundRobin(size);
  }

  @Nullable
  public EnergyTransportModule getEnergyTransportModule() {
    return runtime.energyTransport();
  }

  @Nullable
  public EnergyStorage getPipeEnergyStorage() {
    return runtime.energyStorage();
  }

  // ---- Wire signals ----

  public int getPipeEnergyStored() {
    EnergyStorage storage = runtime.energyStorage();
    return storage != null ? storage.getEnergyStored() : 0;
  }

  /**
   * Original {@code BlockGenericPipe.addWire()}; server side.
   *
   * @return false if the wire was already installed
   */
  public boolean addWire(PipeWire wire) {
    return runtime.addWire(wire);
  }

  /**
   * Original {@code BlockGenericPipe.stripWire()}; server side. Does not drop the item.
   *
   * @return false if the wire was not installed
   */
  public boolean removeWire(PipeWire wire) {
    return runtime.removeWire(wire);
  }

  public boolean isWired(PipeWire wire) {
    return runtime.isWired(wire);
  }

  public boolean isWireActive(PipeWire wire) {
    return runtime.isWireActive(wire);
  }

  public int getWireSignalStrength(PipeWire wire) {
    return runtime.wireSignalStrength(wire);
  }

  /**
   * Original {@code PipeRenderState.wireMatrix.isWireConnected()}: whether {@code wire} continues into the
   * neighbouring pipe on {@code side}. Works on both sides (the client uses it for rendering).
   */
  public boolean isWireConnected(PipeWire wire, Direction side) {
    return runtime.isWireConnected(wire, side);
  }

  /** Recompute this pipe's wire networks on the next tick (placement, shape change, gate broadcast change). */
  public void scheduleWireUpdate() {
    runtime.markWiresDirty();
  }

  // ---- Getters / Setters ----

  public PipeType getTransportType() {
    return runtime.type();
  }

  public PipeMaterial getPipeMaterial() {
    return runtime.material();
  }

  public int getIronPipeEnergyLimit() {
    return runtime.ironPipeEnergyLimit();
  }

  public void setIronPipeEnergyLimit(int ironPipeEnergyLimit) {
    runtime.setIronPipeEnergyLimit(ironPipeEnergyLimit);
    setChanged();
    if (level != null && !level.isClientSide) {
      level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
  }

  public Direction getIronPipeOutput() {
    return runtime.ironPipeOutput();
  }

  public void setIronPipeOutput(Direction ironPipeOutput) {
    runtime.setIronPipeOutput(ironPipeOutput);
    setChanged();
    if (level != null && !level.isClientSide) {
      level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
  }

  /**
   * Original {@code Pipe.actionsActivated()}: hands the gates' active actions to the material behaviour.
   */
  public void actionsActivated(Collection<StatementSlot> actions) {
    PipeBehaviour behaviour = getBehaviour();
    behaviour.onActionsActivated(this, actions);
  }

  /**
   * Original {@code Pipe.isPoweringTo()} / {@code getMaxRedstoneOutput()}: the strongest gate redstone output
   * towards {@code towards}; a gate's sided output only counts on its own side. Connected pipes get no signal.
   */
  public int getGateRedstoneOutput(Direction towards) {
    if (level != null && PipeBlock.isConnected(getBlockState(), towards)
      && level.getBlockEntity(worldPosition.relative(towards)) instanceof PipeBlockEntity) {
      return 0;
    }
    int output = 0;
    IPipe pipe = getPipe();
    for (Direction side : Direction.values()) {
      if (pipe.getGate(side) instanceof Gate gate) {
        output = Math.max(output, gate.getRedstoneOutput());
        if (side == towards) {
          output = Math.max(output, gate.getSidedRedstoneOutput());
        }
      }
    }
    return output;
  }

  /** Original {@code PipeTransport.inputOpen()}: whether contents may enter from {@code side} (valve). */
  public boolean isInputOpen(Direction side) {
    return runtime.inputOpen(side);
  }

  /** Original {@code PipeTransport.outputOpen()}: whether contents may leave towards {@code side} (valve). */
  public boolean isOutputOpen(Direction side) {
    return runtime.outputOpen(side);
  }

  /** Original {@code ActionValve.actionActivate()} -> {@code allowInput / allowOutput}. */
  public void setValve(Direction side, boolean inputOpen, boolean outputOpen) {
    if (runtime.inputOpen(side) == inputOpen && runtime.outputOpen(side) == outputOpen) return;
    runtime.allowInput(side, inputOpen);
    runtime.allowOutput(side, outputOpen);
    setChanged();
  }

  @Nullable
  public Boolean getIronLastRedstonePower() {
    return runtime.ironLastRedstonePower();
  }

  public void setIronLastRedstonePower(@Nullable Boolean power) {
    runtime.setIronLastRedstonePower(power);
  }

  public Direction getExtractionSide() {
    return runtime.extractionSide();
  }

  public void setExtractionSide(Direction extractionSide) {
    runtime.setExtractionSide(extractionSide);
    setChanged();
    if (level != null && !level.isClientSide) {
      level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
  }

  public int getFilterSlotIndex() {
    return runtime.filterSlotIndex();
  }

  public void setFilterSlotIndex(int filterSlotIndex) {
    runtime.setFilterSlotIndex(filterSlotIndex);
  }

  public Map<Direction, SimpleInventory> getFilters() {
    return runtime.filters();
  }

  /**
   * The Emerald pipes' filters (original {@code PipeItemsEmerald.filters} / {@code PipeFluidsEmerald.filters}): one
   * set for the pipe, not one per side, so turning the extraction side keeps them.
   */
  public SimpleInventory getEmeraldFilters() {
    return getFilter(Direction.UP);
  }

  public SimpleInventory getFilter(Direction direction) {
    return runtime.filter(direction);
  }

  public long getUsedFilters() {
    return runtime.usedFilters();
  }

  public void setUsedFilters(long usedFilters) {
    runtime.setUsedFilters(usedFilters);
    setChanged();
  }

  /** The Emzuli pipe state, or null for every other material. */
  public @Nullable EmzuliState getEmzuliState() {
    return runtime.emzuli();
  }

  public @Nullable DyeColor getPipeColor() {
    return runtime.pipeColor();
  }

  /** The colour a Lapis / Daizuli pipe is drawn in; read by the client's pipe model. */
  public static final ModelProperty<DyeColor> PIPE_COLOR = new ModelProperty<>();

  /** The limit an Iron kinesis pipe is drawn with; read by the client's pipe model. */
  public static final ModelProperty<PowerMode> POWER_MODE = new ModelProperty<>();

  /** The sides with a power source, one bit each, of a Wood or Emerald kinesis pipe; read by the client's pipe model. */
  public static final ModelProperty<Integer> POWER_SOURCES = new ModelProperty<>();
  private int shownPowerSources;

  /** Client (original {@code PipePowerWood.updateEntity()}): redraws the arms when a power source comes or goes. */
  public void updateShownPowerSources() {
    EnergyTransportModule module = runtime.energyTransport();
    if (level == null || module == null) return;
    int sources = module.powerSourceMask(level);
    if (sources == shownPowerSources) return;
    shownPowerSources = sources;
    requestModelDataUpdate();
    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
  }

  private boolean hasPowerModeTexture() {
    return runtime.type() == PipeType.ENERGY && runtime.material() == PipeMaterial.IRON;
  }

  private boolean hasColorTexture() {
    return runtime.type() == PipeType.ITEM && (runtime.material() == PipeMaterial.LAPIS || runtime.material() == PipeMaterial.DAIZULI);
  }

  /** The stained glass colour of the pipe, drawn as an overlay by the client's pipe model; null if unstained. */
  public static final ModelProperty<DyeColor> GLASS_COLOR = new ModelProperty<>();

  @Override
  public ModelData getModelData() {
    DyeColor glass = runtime.glassColor();
    if (!hasColorTexture() && !hasPowerModeTexture() && glass == null && shownPowerSources == 0) return ModelData.EMPTY;
    ModelData.Builder builder = ModelData.builder();
    if (hasColorTexture()) builder.with(PIPE_COLOR, PipeColorLogic.colorOf(this));
    if (hasPowerModeTexture()) builder.with(POWER_MODE, PowerMode.fromMaxPower(getIronPipeEnergyLimit()));
    if (glass != null) builder.with(GLASS_COLOR, glass);
    if (shownPowerSources != 0) builder.with(POWER_SOURCES, shownPowerSources);
    return builder.build();
  }

  /** Original {@code TileGenericPipe.glassColor}: the stained glass colour, or null. */
  public @Nullable DyeColor getGlassColor() {
    return runtime.glassColor();
  }

  /**
   * Original {@code TileGenericPipe.setPipeColor}: stains the pipe (null washes it). Pipes of different colours do
   * not connect, so this pipe and its neighbours recompute their connections.
   *
   * @return true if the colour changed
   */
  public boolean setGlassColor(@Nullable DyeColor color) {
    if (runtime.glassColor() == color) return false;
    runtime.setGlassColor(color);
    setChanged();
    if (level != null && !level.isClientSide) {
      refreshAllConnections();
      level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
    return true;
  }

  /**
   * Recomputes this pipe's connections and its neighbours' joints to it; for a placed pipe whose glass colour came
   * from the item after the block state was set.
   */
  public void refreshAllConnections() {
    refreshConnections();
    for (Direction side : Direction.values()) refreshNeighbourConnection(side);
  }

  public void setPipeColor(@Nullable DyeColor color) {
    runtime.setPipeColor(color);
    setChanged();
    Level level = getLevel();
    BlockPos pos = getBlockPos();
    if (!level.isClientSide) {
      level.sendBlockUpdated(pos, getBlockState(), getBlockState(), 3);
    }
  }

  public ExtractFilterMode getExtractFilterMode() {
    return runtime.extractFilterMode();
  }

  // ---- NBT ----

  public void setExtractFilterMode(ExtractFilterMode extractFilterMode) {
    runtime.setExtractFilterMode(extractFilterMode);
    setChanged();
    if (level != null && !level.isClientSide) {
      level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
  }

  @Override
  public void load(CompoundTag tag) {
    super.load(tag);
    PipeType oldType = runtime.type();
    PipeMaterial oldMaterial = runtime.material();
    DyeColor colorBefore = runtime.pipeColor();
    DyeColor glassBefore = runtime.glassColor();
    int limitBefore = runtime.ironPipeEnergyLimit();
    runtime.load(tag);
    // Client: the colours and the power limit are part of the block's model, so a synced change redraws the block.
    if (level != null && level.isClientSide
      && ((colorBefore != runtime.pipeColor() && hasColorTexture()) || glassBefore != runtime.glassColor()
      || (limitBefore != runtime.ironPipeEnergyLimit() && hasPowerModeTexture()))) {
      requestModelDataUpdate();
      level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
    }
    if (runtime.type() != oldType || runtime.material() != oldMaterial) {
      rebuildCapabilities();
      configureExtractionBattery();
      if (getBattery() != null && tag.contains("battery")) {
        getBattery().read(tag.getCompound("battery"));
      }
    }
    // Pipes saved with the older 1024 RF battery keep their energy but take the original limits.
    if (runtime.type() == PipeType.ITEM && getBattery() != null
      && getBattery().getMaxEnergyStored() != newExtractionBattery(0).getMaxEnergyStored()) {
      setBattery(newExtractionBattery(getBattery().getEnergyStored()));
    }
    if (tag.contains("SideProperties")) {
      sideProperties.readFromNBT(tag.getCompound("SideProperties"));
    }
  }

  // ---- Capabilities ----

  @Override
  protected void saveAdditional(CompoundTag tag) {
    super.saveAdditional(tag);
    runtime.save(tag);
    CompoundTag sideTag = new CompoundTag();
    sideProperties.writeToNBT(sideTag);
    tag.put("SideProperties", sideTag);
  }

  @Override
  public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
    if (cap == ForgeCapabilities.ITEM_HANDLER && runtime.type() == PipeType.ITEM) {
      return (side == null ? itemHandlerCap : itemSideCaps.get(side)).cast();
    }
    // The slots of other pipes are not for machines.
    if (cap == ForgeCapabilities.ITEM_HANDLER) return LazyOptional.empty();
    if (cap == ForgeCapabilities.FLUID_HANDLER && runtime.type() == PipeType.FLUID) {
      return (side == null ? fluidHandlerCap : fluidSideCaps.get(side)).cast();
    }
    if (cap == ForgeCapabilities.ENERGY && side != null && getPipePluggable(side) instanceof PowerAdapterPluggable) {
      return LazyOptional.of(() -> PowerAdapterPluggable.storage(this)).cast();
    }
    if (cap == ForgeCapabilities.ENERGY && side != null) {
      // Original internalGetEnergyHandler(): a pluggable that takes power (robot station), else a blocked side takes none.
      if (getPipePluggable(side) instanceof net.minecraftforge.energy.IEnergyStorage station) return LazyOptional.of(() -> station).cast();
      if (hasBlockingPluggable(side)) return LazyOptional.empty();
    }
    if (cap == ForgeCapabilities.ENERGY && runtime.type() == PipeType.ENERGY) {
      if (side != null) {
        if (!canTransferEnergy(side)) return LazyOptional.empty();
        // Original: only PipePowerWood / PipePowerEmerald are energy receivers; other power pipes are fed by pipes.
        EnergyTransportModule module = runtime.energyTransport();
        if (module == null || !module.isSource()) return LazyOptional.empty();
        return energySideCapsMap.get(side).cast();
      }
      // Transport needs an incoming face, so unsided input is not routed.
      return LazyOptional.empty();
    }
    // Powered pipe (for extract)
    if (cap == ForgeCapabilities.ENERGY && usesExtractionBattery()) {
      var battery = getBattery();
      if (battery != null) {
        return LazyOptional.of(() -> battery).cast();
      }
    }
    return super.getCapability(cap, side);
  }

  // ---- Network ----

  /**
   * Sends only what moves through the pipe (original {@code PacketPipeTransportTraveler}, {@code PacketFluidUpdate}
   * and {@code PacketPowerUpdate}); everything else is synced with the whole tag by {@link #setChanged()}.
   */
  public void syncTransport() {
    if (level == null || level.isClientSide) return;
    BCNetworkManager.sendBlockEntityUpdate(this, worldPosition, runtime::writeTransport);
  }

  @Override
  public void readData(FriendlyByteBuf data) {
    runtime.readTransport(data);
  }

  @Override
  public void invalidateCaps() {
    super.invalidateCaps();
    itemHandlerCap.invalidate();
    itemSideCaps.values().forEach(LazyOptional::invalidate);
    fluidHandlerCap.invalidate();
    fluidSideCaps.values().forEach(LazyOptional::invalidate);
    energyCap.invalidate();
    for (var cap : energySideCapsMap.values()) {
      if (cap != null) cap.invalidate();
    }
  }

  public Item getPipeItem() {
    RegistryObject<PipeBlock> block = TransportBlocks.PIPES.get(runtime.type(), runtime.material());
    if (block != null) {
      return block.get().asItem();
    }
    return Items.AIR;
  }

  @Nullable
  public PipePluggable<?> getPipePluggable(Direction direction) {
    return sideProperties.pluggables[direction.ordinal()];
  }

  public void setPipePluggable(Direction direction, @org.jetbrains.annotations.Nullable PipePluggable<?> pluggable) {
    PipePluggable<?> old = sideProperties.pluggables[direction.ordinal()];
    if (old == pluggable) return;

    if (old != null) {
      old.onDetachedPipe(this, direction);
    }

    sideProperties.pluggables[direction.ordinal()] = pluggable;

    if (pluggable != null) pluggable.onAttachedPipe(this, direction);

    setChanged();
    if (level != null) {
      refreshConnections();
      refreshNeighbourConnection(direction);
      // A gate that broadcast a signal may be gone (original GatePluggable.onDetachedPipe -> resetGate()).
      scheduleWireUpdate();
      // Original resetGate() -> pipe.updateNeighbors(true): the blocks the gate powered (directly or through the
      // block beside the pipe) are told.
      if (old instanceof com.peco2282.bcreborn.transport.gates.GatePluggable && !level.isClientSide) {
        updateNeighborsAround();
      }
      level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
  }

  /**
   * Original {@code Pipe.updateNeighbors(true)}: a gate powers the blocks beside the pipe strongly, so the blocks
   * around those have to be told as well.
   */
  public void updateNeighborsAround() {
    if (level == null || level.isClientSide) return;
    level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
    for (Direction side : Direction.values()) {
      level.updateNeighborsAt(worldPosition.relative(side), getBlockState().getBlock());
    }
  }

  /** For a pluggable whose own state changed (a phased facade switching state): syncs it and the connections. */
  public void onPluggableChanged() {
    setChanged();
    if (level != null) {
      refreshConnections();
      level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
  }

  /**
   * The pipe on {@code side} may connect differently now even if this side's own state did not change (a power
   * pipe joins a power adapter on a side that is closed for this pipe), so let it recompute that arm.
   */
  private void refreshNeighbourConnection(Direction side) {
    if (level == null || level.isClientSide) return;
    BlockPos neighbourPos = worldPosition.relative(side);
    BlockState neighbour = level.getBlockState(neighbourPos);
    if (!(neighbour.getBlock() instanceof PipeBlock block)) return;
    BlockState updated = neighbour.setValue(PipeBlock.PROPERTY_MAP.get(side.getOpposite()),
      block.canConnectTo(level, neighbourPos, side.getOpposite()));
    if (updated != neighbour) level.setBlock(neighbourPos, updated, 3);
  }

  private void refreshConnections() {
    if (level == null || level.isClientSide) return;
    BlockState state = getBlockState();
    if (!(state.getBlock() instanceof PipeBlock block)) return;
    BlockState updated = state;
    for (Direction dir : Direction.values()) {
      updated = updated.setValue(PipeBlock.PROPERTY_MAP.get(dir), block.canConnectTo(level, worldPosition, dir));
    }
    if (updated != state) {
      level.setBlock(worldPosition, updated, 3);
      scheduleWireUpdate();
    }
  }

  public boolean hasPipePluggable(Direction direction) {
    return sideProperties.pluggables[direction.ordinal()] != null;
  }

  @Override
  public boolean hasBlockingPluggable(Direction direction) {
    PipePluggable<?> p = getPipePluggable(direction);
    return p != null && p.isBlocking(this, direction);
  }

  @Override
  public void scheduleNeighborChange() {
  }

  @Override
  public void scheduleRenderUpdate() {
    setChanged();
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public int injectItem(ItemStack stack, boolean doAdd, @Nullable Direction from) {
    return injectItem(stack, doAdd, from, null);
  }

  @Override
  public PipeType getPipeType() {
    return runtime.type();
  }

  @Override
  public Level getWorld() {
    return getLevel();
  }

  @Override
  public BlockPos getPos() {
    return worldPosition;
  }

  @Override
  public boolean isPipeConnected(Direction with) {
    BlockState state = getBlockState();
    if (state.getBlock() instanceof PipeBlock) {
      return state.getValue(PipeBlock.PROPERTY_MAP.get(with));
    }
    return false;
  }

  /** Shared by energy capabilities, demand propagation and actual transfers. */
  public boolean canTransferEnergy(@org.jetbrains.annotations.Nullable Direction side) {
    if (side == null || runtime.type() != PipeType.ENERGY || isRemoved() || hasBlockingPluggable(side)) return false;
    if (level == null) return true;
    BlockPos neighborPos = worldPosition.relative(side);
    if (!level.isLoaded(neighborPos)) return false;
    BlockState neighborState = level.getBlockState(neighborPos);
    PipeBehaviour behaviour = runtime.behaviour();
    if (!behaviour.canConnectTo(this, side, neighborState)) return false;
    if (neighborState.getBlock() instanceof PipeBlock otherBlock && otherBlock.getTransportType() != PipeType.ENERGY) {
      // Original PowerAdapterPluggable: a power adapter on the other pipe takes power like a machine.
      return level.getBlockEntity(neighborPos) instanceof PipeBlockEntity other
        && other.getPipePluggable(side.getOpposite()) instanceof PowerAdapterPluggable;
    }
    if (level.getBlockEntity(neighborPos) instanceof PipeBlockEntity other) {
      PipeBehaviour otherBehaviour = other.runtime.behaviour();
      // Original PipeConnectionBans (Wood / Emerald power pipes) apply to the transfer too, not only to the arms.
      if (other.runtime.type() == PipeType.ENERGY && !com.peco2282.bcreborn.transport.pipe.PipeConnectionBans.canConnect(PipeType.ENERGY, getPipeMaterial(), other.getPipeMaterial())) return false;
      return other.runtime.type() == PipeType.ENERGY && !other.isRemoved()
        && !other.hasBlockingPluggable(side.getOpposite())
        && otherBehaviour.canConnectTo(other, side.getOpposite(), getBlockState());
    }
    return true;
  }

  @Override
  public Block getNeighborBlock(Direction dir) {
    return getLevel().getBlockState(worldPosition.relative(dir)).getBlock();
  }

  @Override
  @Nullable
  public BlockEntity getNeighborBlockEntity(Direction dir) {
    return getLevel().getBlockEntity(worldPosition.relative(dir));
  }

  @Override
  @Nullable
  public IPipe getNeighborPipe(Direction dir) {
    BlockEntity be = getNeighborBlockEntity(dir);
    if (be instanceof PipeBlockEntity other) {
      return other.getPipe();
    }
    return null;
  }

  public IPipe getPipe() {
    return pipeApi;
  }

  public ArrayList<ItemStack> computeItemDrop() {
    ArrayList<ItemStack> list = new ArrayList<>();
    // Pluggables
    for (PipePluggable<?> pluggable : sideProperties.pluggables) {
      if (pluggable != null) {
        Collections.addAll(list, pluggable.getDropItems(this));
      }
    }
    return list;
  }

  @Override
  public boolean canInjectItems(@Nullable Direction from) {
    return runtime.type() == PipeType.ITEM && (from == null || PipeBlock.isConnected(getBlockState(), from));
  }

  /** Original: only through a connected side (no plug, facade or gate on it) whose valve is open. */
  @Override
  public int injectItem(ItemStack stack, boolean doAdd, @Nullable Direction from, @Nullable Integer color) {
    if (!canInjectItems(from) || from != null && !isInputOpen(from)) return 0;
    return injectItemUnchecked(stack, doAdd, from, color);
  }

  /** Like {@link #injectItem}, but from any side: a robot station sits on a side that is closed for blocks. */
  public int injectItemUnchecked(ItemStack stack, boolean doAdd, @Nullable Direction from, @Nullable Integer color) {
    if (runtime.type() != PipeType.ITEM) {
      return 0;
    }
    if (doAdd) {
      // The colour is a DyeColor id (original IPipeTile.injectItem(..., EnumColor color)).
      // Like the item handler, an item from no particular side enters from above.
      // A copy: the callers take what was accepted off their own stack.
      injectItemWithSpeed(stack.copy(), from != null ? from : Direction.UP, runtime.material().getItemSpeed(),
        color != null ? DyeColor.byId(color) : null);
    }
    return stack.getCount();
  }

  @Override
  public void getDebugInfo(List<String> info, Direction side, ItemStack debugger, Player player) {
    info.add("Type      : " + getPipeType().getSerializedName());
    info.add("Material  : " + runtime.material().getSerializedName());
    if (runtime.pipeColor() != null) {
      info.add("Color     : " + runtime.pipeColor());
    }
    if (getPipeType() == PipeType.ITEM) {
      info.add("Traveling Items");
      runtime.travelingItems().forEach(it -> {
        info.add("  Item: " + it.getStack());
        Direction next = it.getNextDirection();
        info.add("  Direction: " + (next == null ? "NONE" : next.getSerializedName().toUpperCase()));
      });
    } else if (getPipeType() == PipeType.FLUID) {
      info.add("Traveling Fluids");
    } else {
      EnergyStorage energyStorage = runtime.energyStorage();
      EnergyTransportModule energyTransportModule = runtime.energyTransport();
      if (energyStorage == null || energyTransportModule == null) return;
      info.add("Energy:");
      info.add(String.format("  Storage : %d / %d RF", energyStorage.getEnergyStored(), energyStorage.getMaxEnergyStored()));
      info.add(String.format("  Max Rate: %d RF/tick", energyTransportModule.getMaxPower()));
      info.add(String.format("  Received: %.2f RF/tick (%.2f RF/s)", energyTransportModule.getLastTickReceived(), energyTransportModule.getLastTickReceived() * 20));
      info.add(String.format("  Sent    : %.2f RF/tick (%.2f RF/s)", energyTransportModule.getLastTickSent(), energyTransportModule.getLastTickSent() * 20));
      info.add(String.format("  Loss    : %.1f%%", energyTransportModule.getPowerResistance() * 100));
    }
  }

  public enum ExtractFilterMode {
    WHITE_LIST,
    BLACK_LIST,
    ROUND_ROBIN;

    public ExtractFilterMode next() {
      return values()[(this.ordinal() + 1) % values().length];
    }
  }

  public static class SideProperties {
    public PipePluggable<?>[] pluggables = new PipePluggable[Direction.values().length];

    public void writeToNBT(CompoundTag nbt) {
      for (int i = 0; i < Direction.values().length; i++) {
        PipePluggable<?> pluggable = pluggables[i];
        final String key = "pluggable[" + i + "]";
        if (pluggable == null) {
          nbt.remove(key);
        } else {
          CompoundTag pluggableData = new CompoundTag();
          String name = pluggable.getType().id().toString();
          pluggableData.putString("pluggableName", name);

          pluggable.writeTag(pluggableData);
          nbt.put(key, pluggableData);
        }
      }
    }

    public void readFromNBT(CompoundTag nbt) {
      for (int i = 0; i < Direction.values().length; i++) {
        final String key = "pluggable[" + i + "]";
        if (!nbt.contains(key)) {
          pluggables[i] = null;
          continue;
        }
        CompoundTag pluggableData = nbt.getCompound(key);
        pluggables[i] = PipeManager.createPipePluggable(pluggableData.getString("pluggableName"), pluggableData);
      }
    }

    public void rotateLeft() {
      PipePluggable<?>[] newPluggables = new PipePluggable[Direction.values().length];
      for (Direction dir : Direction.values()) {
        Direction newDir = dir;
        if (dir.getAxis() != Direction.Axis.Y) {
          newDir = dir.getClockWise();
        }
        newPluggables[newDir.ordinal()] = pluggables[dir.ordinal()];
      }
      pluggables = newPluggables;
    }
  }


}
