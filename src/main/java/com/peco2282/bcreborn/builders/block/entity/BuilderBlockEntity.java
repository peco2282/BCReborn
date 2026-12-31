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
package com.peco2282.bcreborn.builders.block.entity;

import com.peco2282.bcreborn.api.core.IPathProvider;
import java.util.Iterator;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.AABB;
import com.peco2282.bcreborn.api.tiles.IControllable;
import net.minecraft.world.level.GameType;
import com.peco2282.bcreborn.common.inventory.InvUtils;
import com.peco2282.bcreborn.api.tiles.IHasWork;
import com.peco2282.bcreborn.common.internal.IBoxProvider;
import com.peco2282.bcreborn.common.blueprint.BptBuilderBlueprint;
import com.peco2282.bcreborn.common.blueprint.BptBuilderBase;
import com.peco2282.bcreborn.common.Box;
import com.peco2282.bcreborn.builders.item.BlueprintItem;
import com.peco2282.bcreborn.builders.blueprints.RecursiveBlueprintBuilder;
import com.peco2282.bcreborn.builders.BuildersBlockEntityTypes;
import com.peco2282.bcreborn.builders.block.BuilderBlock;
import com.peco2282.bcreborn.builders.menu.BuilderMenu;
import com.peco2282.bcreborn.common.SimpleInventory;
import com.peco2282.bcreborn.common.block.BlockEntityBuffer;
import com.peco2282.bcreborn.common.blueprint.BlueprintBase;
import com.peco2282.bcreborn.common.blueprint.Blueprint;
import com.peco2282.bcreborn.common.blueprint.Template;
import com.peco2282.bcreborn.common.blueprint.BptBuilderTemplate;
import com.peco2282.bcreborn.common.blueprint.RequirementItemStack;
import com.peco2282.bcreborn.common.builder.AbstractBuilderBlockEntity;
import com.peco2282.bcreborn.common.internal.ILEDProvider;
import com.peco2282.bcreborn.common.item.EnergyStorage;
import com.peco2282.bcreborn.common.packet.BCNetworkManager;
import com.peco2282.bcreborn.energy.fluids.Tank;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.FluidStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Port of the original {@code TileBuilder}: builds the blueprint or template in slot 0 with the building materials
 * in slots 1..27.
 * <p>
 * The blueprint is split into the main structure and its sub-blueprints ({@link RecursiveBlueprintBuilder}); each
 * part gets its own {@link BptBuilderBase} and box. When everything is built the blueprint moves into the first free
 * material slot (or drops). Off / On come from gates ({@link IControllable}).
 * <p>
 * With path markers next to the builder ({@link IPathProvider}), the markers are taken up and the blueprint is
 * built again and again along their path, each copy right behind the previous one (original {@code PathIterator}).
 */
public class BuilderBlockEntity extends AbstractBuilderBlockEntity implements MenuProvider, ILEDProvider, IBoxProvider,
  IControllable, IHasWork, com.peco2282.bcreborn.api.robots.IRequestProvider {
  /** Original {@code POWER_ACTIVATION}: the builder only works with more energy than this (or in creative). */
  private static final int POWER_ACTIVATION = 500;

  private final SimpleInventory inv = new SimpleInventory(28, "Builder", 64);
  private final Box box = new Box();
  private List<RequirementItemStack> requiredToBuild = new ArrayList<>();
  /** Original {@code initNBT}: the saved build state, applied on {@link #initialize()}. */
  @Nullable
  private CompoundTag initNBT = null;
  private boolean done = true;
  private boolean isBuilding = false;
  private boolean shouldUpdateRequirements;
  @Nullable
  private BptBuilderBase currentBuilder;
  @Nullable
  private RecursiveBlueprintBuilder recursiveBuilder;
  /** Original {@code pathLasers}: a stripes laser from each path marker to the next, sent to the clients. */
  private final List<com.peco2282.bcreborn.common.LaserData> pathLasers = new ArrayList<>();
  /** Original {@code path}: the positions of the path markers that stood next to the builder. */
  @Nullable
  private List<BlockPos> path;
  @Nullable
  private PathIterator currentPathIterator;

  public BuilderBlockEntity(BlockPos p_155229_, BlockState p_155230_) {
    super(BuildersBlockEntityTypes.BUILDER.get(), p_155229_, p_155230_);
    box.kind = Box.Kind.STRIPES;
    // Original TileAbstractBuilder: RFBattery(2 * 64 * BUILD_ENERGY, 1000, 0), nothing can be pulled out.
    setBattery(new EnergyStorage(2 * 64 * com.peco2282.bcreborn.api.blueprints.BuilderAPI.BUILD_ENERGY, 1000, 0));
  }

  /** The battery is set in the constructor and never removed, so it is never null here. */
  @Override
  public com.peco2282.bcreborn.common.item.EnergyStorage getBattery() {
    return java.util.Objects.requireNonNull(super.getBattery());
  }

  /**
   * Original {@code initialize()}: restores the saved build state, then starts the blueprint.
   */
  @Override
  public void initialize() {
    super.initialize();
    cache = BlockEntityBuffer.makeBuffer(getLevel(), worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), false);
    if (getLevel().isClientSide) {
      return;
    }
    if (initNBT != null) {
      iterateBpt(true);
      if (initNBT.contains("iterator")) {
        // Original: walk the path again up to the copy that was being built when the world was saved.
        BlockPos expected = NbtUtils.readBlockPos(initNBT.getCompound("iterator"));
        while (!done && currentBuilder != null && currentPathIterator != null) {
          if (currentPathIterator.position().equals(expected)) break;
          iterateBpt(true);
        }
      }
      if (currentBuilder != null && initNBT.contains("builderState")) {
        currentBuilder.loadBuildStateToNBT(initNBT.getCompound("builderState"), this);
      }
      initNBT = null;
    }
    box.kind = Box.Kind.STRIPES;
    // Original: a path provider next to the builder hands over its path and is removed.
    takePathFromMarkers();
    iterateBpt(false);
  }

  /** Original {@code createLasersForPath()}: the lasers along the path, between the centres of its markers. */
  private void createLasersForPath() {
    pathLasers.clear();
    List<BlockPos> current = path;
    if (current == null) return;
    BlockPos previous = null;
    for (BlockPos pos : current) {
      if (previous != null) {
        pathLasers.add(new com.peco2282.bcreborn.common.LaserData(
          new com.peco2282.bcreborn.api.core.Position(previous.getX() + 0.5, previous.getY() + 0.5, previous.getZ() + 0.5),
          new com.peco2282.bcreborn.api.core.Position(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5),
          com.peco2282.bcreborn.common.LaserKind.Stripes));
      }
      previous = pos;
    }
  }

  /** The path lasers (original {@code getPathLaser()}), drawn by the builder's renderer. */
  public List<com.peco2282.bcreborn.common.LaserData> getPathLasers() {
    return java.util.Collections.unmodifiableList(pathLasers);
  }

  /** Original {@code getRenderBoundingBox()}: the builder, its frame and its path. */
  @Override
  public AABB getRenderBoundingBox() {
    Box renderBox = new Box(this).extendToEncompass(box);
    for (var laser : pathLasers) {
      renderBox = renderBox.extendToEncompass(laser.head).extendToEncompass(laser.tail);
    }
    return renderBox.getBoundingBox().inflate(1);
  }

  private void takePathFromMarkers() {
    for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1))) {
      if (getLevel().getBlockEntity(pos) instanceof IPathProvider provider) {
        path = new ArrayList<>(provider.getPath());
        provider.removeFromWorld();
        currentPathIterator = null;
        createLasersForPath();
        setChanged();
        return;
      }
    }
  }

  /** Original {@code instanciateBluePrintBuilder()}: a builder for the blueprint in slot 0 at the given place. */
  @Nullable
  private BptBuilderBase instantiateBlueprintBuilder(int x, int y, int z, Direction direction) {
    BlueprintBase bpt = BlueprintItem.loadBlueprint(inv.getItem(0));
    if (bpt == null) return null;
    bpt = bpt.adjustToWorld(getLevel(), x, y, z, direction);
    if (bpt instanceof Blueprint blueprint) return new BptBuilderBlueprint(blueprint, getLevel(), x, y, z);
    if (bpt instanceof Template) return new BptBuilderTemplate(bpt, getLevel(), x, y, z);
    return null;
  }

  /** The direction the builder builds towards (original: the block metadata's opposite). */
  private Direction buildDirection() {
    return getBlockState().getValue(BuilderBlock.HORIZONTAL_FACING).getOpposite();
  }

  public boolean isBuildingBlueprint() {
    return inv.getItem(0).getItem() instanceof BlueprintItem;
  }

  /**
   * Original {@code iterateBpt()}: starts the blueprint in slot 0, moves on to the next part when one is built, and
   * hands the blueprint back when everything is done.
   */
  public void iterateBpt(boolean forceIterate) {
    if (!isBuildingBlueprint()) {
      if (box.isInitialized() || currentBuilder != null) {
        currentBuilder = null;
        recursiveBuilder = null;
        currentPathIterator = null;
        box.reset();
        scheduleRequirementUpdate();
        // Original: with nothing left to build the builder is done on the next tick (the "has work" gate trigger).
        done = true;
        setChanged();
        return;
      }
      if (!done) {
        done = true;
        setChanged();
      }
      // Original: an item that is no blueprint moves on to the building materials.
      handBackBlueprint();
      return;
    }

    List<BlockPos> path = this.path;
    if ((currentBuilder == null || currentBuilder.isDone(this) || forceIterate) && path != null && path.size() > 1) {
      iteratePath(path);
    } else if (currentBuilder == null || currentBuilder.isDone(this) || forceIterate) {
      if (currentBuilder != null && currentBuilder.isDone(this) && recursiveBuilder != null) {
        currentBuilder.postProcessing(getLevel());
        currentBuilder = recursiveBuilder.nextBuilder();
        scheduleRequirementUpdate();
      } else {
        BlueprintBase bpt = BlueprintItem.loadBlueprint(inv.getItem(0));
        if (bpt != null) {
          BlockPos pos = getBlockPos();
          recursiveBuilder = new RecursiveBlueprintBuilder(bpt, getLevel(), pos.getX(), pos.getY(), pos.getZ(), buildDirection());
          currentBuilder = recursiveBuilder.nextBuilder();
          scheduleRequirementUpdate();
        } else {
          currentBuilder = null;
        }
      }

      if (currentBuilder == null) {
        done = true;
      } else {
        box.initialize(currentBuilder);
        done = false;
      }
      setChanged();
    }

    handBackBlueprint();
  }

  /** Original {@code iterateBpt()}, last part: when done, the item in slot 0 moves to a free slot or drops. */
  private void handBackBlueprint() {
    if (done && !inv.getItem(0).isEmpty()) {
      ItemStack blueprint = inv.getItem(0);
      boolean dropBlueprint = true;
      for (int i = 1; i < inv.getContainerSize(); ++i) {
        if (inv.getItem(i).isEmpty()) {
          inv.setItem(i, blueprint);
          dropBlueprint = false;
          break;
        }
      }
      if (dropBlueprint) {
        InvUtils.dropItems(getLevel(), blueprint, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
      }
      inv.setItem(0, ItemStack.EMPTY);
      recursiveBuilder = null;
      currentPathIterator = null;
      box.reset();
      setChanged();
    }
  }

  /** Original {@code iterateBpt()}, path branch: the next copy on this stretch of the path, or the next stretch. */
  private void iteratePath(List<BlockPos> path) {
    if (currentPathIterator == null) {
      Iterator<BlockPos> it = path.iterator();
      BlockPos start = it.next();
      currentPathIterator = new PathIterator(start, it, buildDirection());
    }
    if (currentBuilder != null && currentBuilder.isDone(this)) {
      currentBuilder.postProcessing(getLevel());
    }
    currentBuilder = currentPathIterator.next();
    if (currentBuilder != null) {
      box.reset();
      box.initialize(currentBuilder);
    } else {
      currentPathIterator = currentPathIterator.iterate();
    }
    done = currentPathIterator == null;
    scheduleRequirementUpdate();
    setChanged();
  }

  /**
   * Original {@code TileBuilder.PathIterator}: walks from one path marker to the next in steps of a tenth of a
   * block and offers a builder wherever the blueprint no longer overlaps the previous copy.
   */
  private class PathIterator {
    private final Iterator<BlockPos> remaining;
    private final BlockPos to;
    private final double cx;
    private final double cy;
    private final double cz;
    private final Direction direction;
    private float ix;
    private float iy;
    private float iz;
    private double lastDistance;
    @Nullable
    private AABB oldBoundingBox;

    PathIterator(BlockPos from, Iterator<BlockPos> it, Direction initialDirection) {
      to = it.next();
      remaining = it;
      double dx = to.getX() - from.getX();
      double dy = to.getY() - from.getY();
      double dz = to.getZ() - from.getZ();
      double size = Math.sqrt(dx * dx + dy * dy + dz * dz);
      cx = dx / size / 10;
      cy = dy / size / 10;
      cz = dz / size / 10;
      ix = from.getX();
      iy = from.getY();
      iz = from.getZ();
      lastDistance = distanceToEnd();
      if (dx == 0 && dz == 0) {
        direction = initialDirection;
      } else if (Math.abs(dx) > Math.abs(dz)) {
        direction = dx > 0 ? Direction.EAST : Direction.WEST;
      } else {
        direction = dz > 0 ? Direction.SOUTH : Direction.NORTH;
      }
    }

    private double distanceToEnd() {
      return (ix - to.getX()) * (ix - to.getX()) + (iy - to.getY()) * (iy - to.getY()) + (iz - to.getZ()) * (iz - to.getZ());
    }

    /** Where the walk stands; saved so a reloaded builder can find its copy again. */
    BlockPos position() {
      return new BlockPos((int) ix, (int) iy, (int) iz);
    }

    /** @return the builder for the next copy on this stretch, or null when the stretch is used up */
    @Nullable
    BptBuilderBase next() {
      while (true) {
        BptBuilderBase bpt = instantiateBlueprintBuilder(Math.round(ix), Math.round(iy), Math.round(iz), direction);
        if (bpt == null) return null;
        AABB boundingBox = bpt.getBoundingBox();
        if (oldBoundingBox == null || !collision(oldBoundingBox, boundingBox)) {
          oldBoundingBox = boundingBox;
          return bpt;
        }
        ix += (float) cx;
        iy += (float) cy;
        iz += (float) cz;
        double distance = distanceToEnd();
        if (distance > lastDistance) return null;
        lastDistance = distance;
      }
    }

    /** @return the iterator for the next stretch, or null at the end of the path */
    @Nullable
    PathIterator iterate() {
      if (!remaining.hasNext()) return null;
      PathIterator next = new PathIterator(to, remaining, direction);
      next.oldBoundingBox = oldBoundingBox;
      return next;
    }

    private boolean collision(AABB left, AABB right) {
      if (left.maxX < right.minX || left.minX > right.maxX) return false;
      if (left.maxY < right.minY || left.minY > right.maxY) return false;
      return !(left.maxZ < right.minZ) && !(left.minZ > right.maxZ);
    }
  }

  /**
   * Original {@code updateEntity()}.
   */
  @Override
  protected void tick(Level level, BlockPos pos, BlockState state) {
    if (level.isClientSide) {
      tickClientBuildingItems();
      return;
    }
    // Original: super.updateEntity() (TileAbstractBuilder) moves the building items and places their blocks.
    updateBuildingItems();

    if (shouldUpdateRequirements && level.getGameTime() % 10 == 0) {
      updateRequirements();
      shouldUpdateRequirements = false;
    }

    if ((currentBuilder == null || currentBuilder.isDone(this)) && box.isInitialized()) {
      box.reset();
      setChanged();
      return;
    }

    iterateBpt(false);

    if (getControlMode() != IControllable.Mode.Off
      && (isCreative() || getBattery().getEnergyStored() > POWER_ACTIVATION)) {
      build();
    }

    if (!isBuilding && isBuildingBlueprint()) {
      scheduleRequirementUpdate();
    }
    isBuilding = isBuildingBlueprint();
  }

  private boolean isCreative() {
    return getLevel().getServer() != null && getLevel().getServer().getWorldData().getGameType() == GameType.CREATIVE;
  }

  /** Original {@code build()}: places (or launches) the next block of the current part. */
  public void build() {
    if (currentBuilder != null && currentBuilder.buildNextSlot(getLevel(), this, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ())) {
      scheduleRequirementUpdate();
    }
  }

  /** Original {@code getRequestsCount()}: a delivery robot can bring what the blueprint still needs. */
  @Override
  public int getRequestsCount() {
    return currentBuilder instanceof BptBuilderBlueprint blueprint ? blueprint.getNeededItems().size() : 0;
  }

  /** Original {@code getRequest()}: the part of a needed item that is not in the inventory yet. */
  @Override
  public ItemStack getRequest(int slot) {
    RequirementItemStack requirement = requirement(slot);
    if (requirement == null) return ItemStack.EMPTY;
    int missing = quantityMissing(requirement);
    return missing <= 0 ? ItemStack.EMPTY : requirement.stack.copyWithCount(missing);
  }

  /** Original {@code offerItem()}: takes no more than is missing and returns the rest. */
  @Override
  public ItemStack offerItem(int slot, ItemStack stack) {
    RequirementItemStack requirement = requirement(slot);
    int missing = requirement == null ? 0 : quantityMissing(requirement);
    if (missing <= 0) return stack;
    ItemStack toAdd = stack.copyWithCount(Math.min(missing, stack.getCount()));
    ItemStack added = com.peco2282.bcreborn.common.inventory.Transactor.getTransactorFor((Container) this).add(toAdd, Direction.UP, true);
    setChanged();
    stack.shrink(added.getCount());
    return stack.isEmpty() ? ItemStack.EMPTY : stack;
  }

  @Nullable
  private RequirementItemStack requirement(int slot) {
    if (!(currentBuilder instanceof BptBuilderBlueprint blueprint)) return null;
    List<RequirementItemStack> needed = blueprint.getNeededItems();
    return slot < 0 || slot >= needed.size() ? null : needed.get(slot);
  }

  private int quantityMissing(RequirementItemStack requirement) {
    int left = requirement.size <= 0 ? requirement.stack.getCount() : requirement.size;
    for (int i = 0; i < inv.getContainerSize(); i++) {
      ItemStack stack = inv.getItem(i);
      if (!stack.isEmpty() && com.peco2282.bcreborn.api.StackHelper.isEqualItem(requirement.stack, stack)) {
        left -= stack.getCount();
      }
    }
    return Math.max(0, left);
  }

  public void scheduleRequirementUpdate() {
    shouldUpdateRequirements = true;
  }

  @Nullable
  private List<RequirementItemStack> computeRequirements() {
    if (currentBuilder instanceof BptBuilderBlueprint blueprint) {
      blueprint.initialize();
      return blueprint.getNeededItems();
    }
    return null;
  }

  /** Original {@code updateRequirements()}: sends the missing items to every player with the GUI open. */
  private void updateRequirements() {
    List<RequirementItemStack> requirements = computeRequirements();
    List<RequirementItemStack> list = requirements == null ? List.of() : requirements;
    for (Player p : guiWatchers) {
      if (p instanceof ServerPlayer serverPlayer) {
        BCNetworkManager.sendSyncBuilderRequirements(serverPlayer, getBlockPos(), list);
      }
    }
  }

  @Nullable
  public BptBuilderBase getBlueprint() {
    return currentBuilder;
  }

  public boolean isDone() {
    return done;
  }

  @Override
  public boolean hasWork() {
    return !done;
  }

  @Override
  public Box getBox() {
    return box;
  }

  /** Original {@code isBuildingMaterialSlot()}: slot 0 holds the blueprint. */
  @Override
  public boolean isBuildingMaterial(int i) {
    return i != 0;
  }

  @Override
  public Mode getControlMode() {
    return mode == null ? Mode.On : mode;
  }

  @Override
  public void setControlMode(Mode mode) {
    this.mode = mode;
    setChanged();
  }

  /** Original {@code acceptsControlMode()}: Off and On only. */
  @Override
  public boolean acceptsControlMode(Mode mode) {
    return mode == Mode.Off || mode == Mode.On;
  }

  public Container getInventory() {
    return inv;
  }

  @Override
  public List<ItemStack> getInventoryList() {
    List<ItemStack> list = new LinkedList<>();
    for (int i = 1; i < inv.getContainerSize(); i++) {
      list.add(inv.getItem(i));
    }
    return list;
  }

  public SimpleInventory getBuilderInventory() {
    return inv;
  }

  @Override
  public void load(CompoundTag nbt) {
    super.load(nbt);
    inv.readTag(nbt);
    if (nbt.contains("box")) {
      box.initialize(nbt.getCompound("box"));
    }
    done = nbt.getBoolean("done");
    for (Tank tank : fluidTanks) {
      tank.setFluid(FluidStack.EMPTY);
      tank.readTag(nbt);
    }
    if (nbt.contains("path", Tag.TAG_LIST)) {
      path = new ArrayList<>();
      ListTag list = nbt.getList("path", Tag.TAG_COMPOUND);
      for (int i = 0; i < list.size(); i++) path.add(NbtUtils.readBlockPos(list.getCompound(i)));
      createLasersForPath();
    }
    // Original: the rest of the load happens in initialize().
    initNBT = nbt.getCompound("bptBuilder").copy();
  }

  @Override
  protected void saveAdditional(CompoundTag nbt) {
    super.saveAdditional(nbt);
    inv.writeTag(nbt);
    if (box.isInitialized()) {
      CompoundTag boxTag = new CompoundTag();
      box.writeTag(boxTag);
      nbt.put("box", boxTag);
    }
    nbt.putBoolean("done", done);
    for (Tank tank : fluidTanks) tank.writeTag(nbt);
    if (path != null) {
      ListTag list = new ListTag();
      for (BlockPos pos : path) list.add(NbtUtils.writeBlockPos(pos));
      nbt.put("path", list);
    }
    CompoundTag bptNBT = new CompoundTag();
    if (currentPathIterator != null) {
      bptNBT.put("iterator", NbtUtils.writeBlockPos(currentPathIterator.position()));
    } else if (initNBT != null && initNBT.contains("iterator")) {
      bptNBT.put("iterator", initNBT.getCompound("iterator"));
    }
    if (currentBuilder != null) {
      CompoundTag builderState = new CompoundTag();
      currentBuilder.saveBuildStateToNBT(builderState, this);
      bptNBT.put("builderState", builderState);
    } else if (initNBT != null && initNBT.contains("builderState")) {
      bptNBT.put("builderState", initNBT.getCompound("builderState"));
    }
    nbt.put("bptBuilder", bptNBT);
  }

  @Override
  public void writeData(FriendlyByteBuf data) {
    super.writeData(data);
    data.writeBoolean(done);
    data.writeBoolean(isBuilding);
    box.writeData(data);
    for (Tank tank : fluidTanks) data.writeFluidStack(tank.getFluid());
    data.writeVarInt(pathLasers.size());
    for (var laser : pathLasers) laser.writeData(data);
  }

  @Override
  public void readData(FriendlyByteBuf data) {
    super.readData(data);
    done = data.readBoolean();
    isBuilding = data.readBoolean();
    box.readData(data);
    for (Tank tank : fluidTanks) tank.setFluid(data.readFluidStack());
    pathLasers.clear();
    int lasers = data.readVarInt();
    for (int i = 0; i < lasers; i++) {
      var laser = new com.peco2282.bcreborn.common.LaserData();
      laser.readData(data);
      pathLasers.add(laser);
    }
    if (box.isInitialized()) {
      box.createLaserData();
    }
  }

  /** Original {@code updateRequirementsOnGuiOpen()}. */
  public void updateRequirementsOnGuiOpen(Player player) {
    if (player instanceof ServerPlayer serverPlayer) {
      List<RequirementItemStack> requirements = computeRequirements();
      BCNetworkManager.sendSyncBuilderRequirements(serverPlayer, getBlockPos(), requirements == null ? List.of() : requirements);
    }
  }

  public void addGuiWatcher(Player player) {
    guiWatchers.add(player);
  }

  public void removeGuiWatcher(Player player) {
    guiWatchers.remove(player);
  }

  public List<RequirementItemStack> getRequiredItems() {
    return requiredToBuild;
  }

  public void setItemRequirements(List<RequirementItemStack> requirements) {
    this.requiredToBuild = new ArrayList<>(requirements);
  }

  @Override
  public int getLEDLevel(int led) {
    return isBuilding ? 15 : 0;
  }

  @Override
  public Component getDisplayName() {
    return Component.translatable("menu.bcrebornbuilders.builder");
  }

  @Override
  public @Nullable AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
    return new BuilderMenu(windowId, inventory, this);
  }

  @Override
  public AbstractContainerMenu createMenu(int p_58627_, Inventory p_58628_) {
    return new BuilderMenu(p_58627_, p_58628_, this);
  }

  @Override
  public int getContainerSize() {
    return inv.getContainerSize();
  }

  /** Original {@code TileBuilder.isItemValidForSlot}: slot 0 only takes a blueprint or template. */
  @Override
  public boolean canPlaceItem(int slot, ItemStack stack) {
    return slot != 0 || stack.getItem() instanceof com.peco2282.bcreborn.builders.item.BlueprintItem;
  }

  @Override
  public boolean isEmpty() {
    return inv.isEmpty();
  }

  @Override
  public ItemStack getItem(int p_18942_) {
    return inv.getItem(p_18942_);
  }

  @Override
  public ItemStack removeItem(int p_18942_, int p_18943_) {
    ItemStack removed = inv.removeItem(p_18942_, p_18943_);
    // Original SimpleInventory.markDirty(): used materials must not come back with the next load.
    if (!removed.isEmpty()) setChangedWithoutSync();
    return removed;
  }

  @Override
  public ItemStack removeItemNoUpdate(int p_18951_) {
    return inv.removeItemNoUpdate(p_18951_);
  }

  @Override
  public void setItem(int p_18944_, ItemStack p_18945_) {
    inv.setItem(p_18944_, p_18945_);
    setChangedWithoutSync();
  }

  @Override
  public void clearContent() {
    inv.clearContent();
  }

  @Override
  public Component getName() {
    return getDisplayName();
  }

  /** Original {@code fluidTanks}: four tanks of 8 buckets for the fluids a blueprint places. */
  private final List<Tank> fluidTanks = List.of(new Tank("fluid1", 8 * FluidType.BUCKET_VOLUME), new Tank("fluid2", 8 * FluidType.BUCKET_VOLUME),
    new Tank("fluid3", 8 * FluidType.BUCKET_VOLUME), new Tank("fluid4", 8 * FluidType.BUCKET_VOLUME));

  /** Original {@code fill()}: into the tank of that fluid, else the first empty one; the builder is never drained. */
  private final IFluidHandler fluidHandler = new IFluidHandler() {
    @Override
    public int getTanks() {
      return fluidTanks.size();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
      return fluidTanks.get(tank).getFluid();
    }

    @Override
    public int getTankCapacity(int tank) {
      return fluidTanks.get(tank).getCapacity();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
      return true;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
      if (resource.isEmpty()) return 0;
      Tank empty = null;
      for (Tank tank : fluidTanks) {
        if (!tank.isEmpty() && tank.getFluid().isFluidEqual(resource)) {
          return fillTank(tank, resource, action);
        } else if (empty == null && tank.isEmpty()) {
          empty = tank;
        }
      }
      return empty == null ? 0 : fillTank(empty, resource, action);
    }

    private int fillTank(Tank tank, FluidStack resource, FluidAction action) {
      int used = tank.fill(resource, action);
      if (used > 0 && action.execute()) setChanged();
      return used;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
      return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
      return FluidStack.EMPTY;
    }
  };
  private LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> fluidHandler);

  @Override
  public List<Tank> getFluidTanks() {
    return fluidTanks;
  }

  /** Original {@code drainBuild()}: the whole amount from the tank of that fluid, or nothing. */
  @Override
  public boolean drainBuild(FluidStack stack, boolean doDrain) {
    for (Tank tank : fluidTanks) {
      if (!tank.isEmpty() && tank.getFluid().isFluidEqual(stack)) {
        if (tank.getFluidAmount() < stack.getAmount()) return false;
        if (doDrain) {
          tank.drain(stack.getAmount(), IFluidHandler.FluidAction.EXECUTE);
          setChanged();
        }
        return true;
      }
    }
    return false;
  }

  @Override
  public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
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
    fluidCapability = LazyOptional.of(() -> fluidHandler);
  }

  public void eraseTank(int tankId) {
    List<Tank> tanks = getFluidTanks();
    if (tankId >= 0 && tankId < tanks.size()) {
      tanks.get(tankId).setFluid(net.minecraftforge.fluids.FluidStack.EMPTY);
      setChanged();
    }
  }

  /** Original {@code getNeededItems()}: the client shows the synced list, the server asks the current builder. */
  public List<RequirementItemStack> getNeededItems() {
    if (level != null && !level.isClientSide) {
      List<RequirementItemStack> requirements = computeRequirements();
      return requirements == null ? List.of() : requirements;
    }
    return List.copyOf(requiredToBuild);
  }
}
