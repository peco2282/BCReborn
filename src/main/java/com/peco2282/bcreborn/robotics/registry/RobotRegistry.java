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
package com.peco2282.bcreborn.robotics.registry;

import com.peco2282.bcreborn.api.core.BCLog;
import com.peco2282.bcreborn.api.robots.*;
import com.peco2282.bcreborn.robotics.entity.RobotEntity;
import com.peco2282.bcreborn.robotics.station.StationIndex;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.security.InvalidParameterException;
import java.util.*;

public class RobotRegistry extends SavedData implements IRobotRegistry {

  protected final HashMap<StationIndex, DockingStation<?>> stations = new HashMap<>();
  private final Long2ObjectOpenHashMap<RobotEntity> robotsLoaded = new Long2ObjectOpenHashMap<>();
  private final HashMap<ResourceId<?>, Long> resourcesTaken = new HashMap<>();
  private final Long2ObjectOpenHashMap<HashSet<ResourceId<?>>> resourcesTakenByRobot = new Long2ObjectOpenHashMap<>();
  private final Long2ObjectOpenHashMap<HashSet<StationIndex>> stationsTakenByRobot = new Long2ObjectOpenHashMap<>();
  protected Level level;
  private long nextRobotID = Long.MIN_VALUE;
  /** How long robots leave a block alone that one of them could not break: five minutes. */
  private static final int UNBREAKABLE_TICKS = 5 * 60 * 20;
  /** Not saved: after a restart a robot may try once more. */
  private final HashMap<BlockPos, UnbreakableBlock> unbreakable = new HashMap<>();

  private record UnbreakableBlock(BlockState state, long until) {
  }

  public RobotRegistry() {
  }

  public static RobotRegistry load(CompoundTag nbt) {
    RobotRegistry registry = new RobotRegistry();
    registry.readFromNBT(nbt);
    return registry;
  }

  @Override
  public synchronized void markUnbreakable(BlockPos pos) {
    if (level == null) return;
    unbreakable.values().removeIf(block -> block.until() < level.getGameTime());
    unbreakable.put(pos.immutable(), new UnbreakableBlock(level.getBlockState(pos), level.getGameTime() + UNBREAKABLE_TICKS));
  }

  @Override
  public synchronized boolean isUnbreakable(BlockPos pos) {
    UnbreakableBlock block = unbreakable.get(pos);
    if (block == null || level == null) return false;
    if (level.getGameTime() <= block.until() && level.getBlockState(pos) == block.state()) return true;
    unbreakable.remove(pos);
    return false;
  }

  @Override
  public long getNextRobotId() {
    long result = nextRobotID;
    nextRobotID = nextRobotID + 1;
    setDirty();
    return result;
  }

  @Override
  public void registerRobot(RobotEntityBase robotObj) {
    if (!(robotObj instanceof RobotEntity robot)) return;
    setDirty();

    if (robot.getRobotId() == RobotEntityBase.NULL_ROBOT_ID) {
      robot.setUniqueRobotId(getNextRobotId());
    }
    addRobotLoaded(robot);
  }

  @org.jetbrains.annotations.Nullable 
  private HashSet<ResourceId<?>> getResourcesTakenByRobot(long robotId) {
    return resourcesTakenByRobot.get(robotId);
  }

  @org.jetbrains.annotations.Nullable
  private HashSet<StationIndex> getStationsTakenByRobot(long robotId) {
    return stationsTakenByRobot.get(robotId);
  }

  private void addRobotLoaded(RobotEntity robot) {
    robotsLoaded.put(robot.getRobotId(), robot);
  }

  private void removeRobotLoaded(RobotEntity robot) {
    // Only this instance: the same robot may already be back as another entity.
    robotsLoaded.remove(robot.getRobotId(), robot);
  }

  @Override
  public void killRobot(RobotEntityBase robot) {
    setDirty();
    // Original: a dead robot gives up everything, its main station included.
    releaseResources(robot, true, false);
    if (robot instanceof RobotEntity entityRobot) {
      removeRobotLoaded(entityRobot);
    }
  }

  @Override
  public void unloadRobot(RobotEntityBase robot) {
    setDirty();
    // Original: an unloaded robot keeps its main station; the station only forgets the entity instance.
    releaseResources(robot, false, true);
    if (robot instanceof RobotEntity entityRobot) {
      removeRobotLoaded(entityRobot);
    }
  }

  @Override
  public RobotEntityBase getLoadedRobot(long id) {
    return robotsLoaded.get(id);
  }

  @Override
  public synchronized boolean isTaken(@org.jetbrains.annotations.Nullable ResourceId<?> resourceId) {
    return robotIdTaking(resourceId) != RobotEntityBase.NULL_ROBOT_ID;
  }

  @Override
  public synchronized long robotIdTaking(@org.jetbrains.annotations.Nullable ResourceId<?> resourceId) {
    if (!resourcesTaken.containsKey(resourceId)) {
      return RobotEntityBase.NULL_ROBOT_ID;
    }

    long robotId = resourcesTaken.get(resourceId);
    RobotEntity robot = robotsLoaded.get(robotId);

    if (robot != null && !robot.isRemoved()) {
      return robotId;
    } else {
      release(resourceId);
      return RobotEntityBase.NULL_ROBOT_ID;
    }
  }

  @org.jetbrains.annotations.Nullable
  @Override
  public synchronized RobotEntityBase robotTaking(ResourceId<?> resourceId) {
    long robotId = robotIdTaking(resourceId);
    if (robotId == RobotEntityBase.NULL_ROBOT_ID) {
      return null;
    }
    return robotsLoaded.get(robotId);
  }

  @Override
  public synchronized boolean take(@org.jetbrains.annotations.Nullable ResourceId<?> resourceId, Object robot) {
    if (robot instanceof RobotEntityBase robotBase) {
      return take(resourceId, robotBase.getRobotId());
    }
    return false;
  }

  @Override
  public synchronized boolean take(@org.jetbrains.annotations.Nullable ResourceId<?> resourceId, long robotId) {
    if (resourceId == null) {
      return false;
    }
    setDirty();
    if (!resourcesTaken.containsKey(resourceId)) {
      resourcesTaken.put(resourceId, robotId);
      resourcesTakenByRobot.computeIfAbsent(robotId, k -> new HashSet<>()).add(resourceId);
      return true;
    }
    return false;
  }

  @Override
  public synchronized void release(@org.jetbrains.annotations.Nullable ResourceId<?> resourceId) {
    if (resourceId == null) return;
    setDirty();
    Long robotId = resourcesTaken.remove(resourceId);
    if (robotId != null) {
      HashSet<ResourceId<?>> taken = getResourcesTakenByRobot(robotId);
      if (taken != null) {
        taken.remove(resourceId);
      }
    }
  }

  @Override
  public synchronized void releaseResources(Object robotObj) {
    if (robotObj instanceof RobotEntityBase robot) {
      releaseResources(robot, false, false);
    }
  }

  /**
   * Original releaseResources(robot, forceAll, resetEntities): stations that cannot be released (the main station,
   * or the one the robot is docked on) are kept unless {@code forceAll} is set.
   */
  private synchronized void releaseResources(RobotEntityBase robot, boolean forceAll, boolean resetEntities) {
    setDirty();

    long robotId = robot.getRobotId();
    HashSet<ResourceId<?>> resourceSet = resourcesTakenByRobot.remove(robotId);
    if (resourceSet != null) {
      for (ResourceId<?> id : new HashSet<>(resourceSet)) {
        release(id);
      }
    }

    HashSet<StationIndex> stationSet = stationsTakenByRobot.get(robotId);
    if (stationSet != null) {
      for (StationIndex s : new HashSet<>(stationSet)) {
        DockingStation<?> d = stations.get(s);
        if (d != null) {
          if (!d.canRelease()) {
            if (forceAll) {
              d.unsafeRelease(robot);
            } else if (resetEntities && d.robotIdTaking() == robotId) {
              d.invalidateRobotTakingEntity();
            }
          } else {
            d.unsafeRelease(robot);
          }
        }
      }

      if (forceAll) {
        stationsTakenByRobot.remove(robotId);
      }
    }
  }

  @Override
  public synchronized DockingStation<?> getStation(BlockPos pos, Direction side) {
    return stations.get(new StationIndex(side, pos.getX(), pos.getY(), pos.getZ()));
  }

  @Override
  public synchronized Collection<DockingStation<?>> getStations() {
    return new ArrayList<>(stations.values());
  }

  @Override
  public synchronized void registerStation(DockingStation<?> station) {
    setDirty();
    StationIndex index = new StationIndex(station);
    if (stations.containsKey(index)) {
      throw new InvalidParameterException("Station " + index + " already registered");
    }
    stations.put(index, station);
  }

  @Override
  public synchronized void removeStation(DockingStation<?> station) {
    setDirty();
    StationIndex index = new StationIndex(station);
    if (stations.containsKey(index)) {
      // Original: tell the robot using the station that it is gone.
      RobotEntityBase robot = station.robotTaking();
      if (robot != null) {
        if (!station.isMainStation()) {
          robot.undock();
        } else {
          robot.setMainStation(null);
        }
      } else if (station.robotIdTaking() != RobotEntityBase.NULL_ROBOT_ID) {
        HashSet<StationIndex> taken = stationsTakenByRobot.get(station.robotIdTaking());
        if (taken != null) {
          taken.remove(index);
        }
      }
      stations.remove(index);
    }
  }

  @Override
  public synchronized void take(DockingStation<?> station, long robotId) {
    setDirty();
    stationsTakenByRobot.computeIfAbsent(robotId, k -> new HashSet<>()).add(new StationIndex(station));
  }

  @Override
  public synchronized void release(DockingStation<?> station, long robotId) {
    setDirty();
    HashSet<StationIndex> taken = stationsTakenByRobot.get(robotId);
    if (taken != null) {
      taken.remove(new StationIndex(station));
    }
  }

  @Override
  public CompoundTag save(CompoundTag nbt) {
    nbt.putLong("nextRobotID", nextRobotID);
    ListTag resourceList = new ListTag();
    for (Map.Entry<ResourceId<?>, Long> e : resourcesTaken.entrySet()) {
      CompoundTag cpt = new CompoundTag();
      CompoundTag resourceId = new CompoundTag();
      e.getKey().writeToNBT(resourceId);
      cpt.put("resourceId", resourceId);
      cpt.putLong("robotId", e.getValue());
      resourceList.add(cpt);
    }
    nbt.put("resourceList", resourceList);

    ListTag stationList = new ListTag();
    for (DockingStation<?> station : stations.values()) {
      CompoundTag cpt = new CompoundTag();
      station.writeTag(cpt);
      String name = station.getType().id().toString();
      cpt.putString("stationType", name);
      stationList.add(cpt);
    }
    nbt.put("stationList", stationList);
    return nbt;
  }

  @Override
  public void writeToNBT(CompoundTag nbt) {
    save(nbt);
  }

  @Override
  public void readFromNBT(CompoundTag nbt) {
    nextRobotID = nbt.getLong("nextRobotID");
    ListTag resourceList = nbt.getList("resourceList", 10);
    for (int i = 0; i < resourceList.size(); ++i) {
      CompoundTag cpt = resourceList.getCompound(i);
      // One reservation or station that cannot be read must not take the others with it.
      try {
        ResourceId<?> resourceId = ResourceId.load(cpt.getCompound("resourceId"));
        take(resourceId, cpt.getLong("robotId"));
      } catch (Exception e) {
        BCLog.logger.error("Could not load robot resource {}", cpt, e);
      }
    }

    ListTag stationList = nbt.getList("stationList", 10);
    for (int i = 0; i < stationList.size(); ++i) {
      CompoundTag cpt = stationList.getCompound(i);
      String type = cpt.getString("stationType");
      try {
        DockingStation<?> station = RobotManager.createDockingStation(type, cpt);
        registerStation(station);
        // Original: restore the robot -> station index so that the robot can release it later.
        if (station.linkedId() != RobotEntityBase.NULL_ROBOT_ID) {
          take(station, station.linkedId());
        }
      } catch (Exception e) {
        BCLog.logger.error("Could not load docking station", e);
      }
    }
  }

  @Override
  public void registryMarkDirty() {
    setDirty();
  }

  /** The provider makes a new registry for the next world: the event bus must not keep this one and its world. */
  @SubscribeEvent
  public void onLevelUnload(net.minecraftforge.event.level.LevelEvent.Unload e) {
    if (e.getLevel() == this.level) {
      net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(this);
    }
  }

  @SubscribeEvent
  public void onChunkUnload(ChunkEvent.Unload e) {
    if (e.getLevel() == this.level) {
      for (DockingStation<?> station : new ArrayList<>(stations.values())) {
        if (!level.isLoaded(station.pos())) {
          station.onChunkUnload();
        }
      }
    }
  }
}
