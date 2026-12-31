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
package com.peco2282.bcreborn.robotics.zone;

import com.peco2282.bcreborn.BCRebornRobotics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;

/**
 * The zones written on map items, kept with the overworld. An item only carries the id of its zone: a zone of a whole
 * planner is hundreds of kilobytes, too much for an item that is sent and shown in chat.
 * <p>
 * The id is the hash of the zone, and a stored zone never changes. Copies of a map, and maps of the same zone, share
 * one entry; painting a new zone on one of them makes a new entry. Entries are never removed, as no one can tell
 * whether a map in an unloaded chest still needs them.
 */
public class ZoneStorage extends SavedData {
  private static final String FILE_ID = "bcreborn_zones";

  private final Map<String, byte[]> zones = new HashMap<>();
  /** Missing zones that were already reported: robots ask for their zone all the time. */
  private final Set<String> reported = new HashSet<>();

  /** The storage of the running server, or {@code null} on a client that is connected to another one. */
  @Nullable
  public static ZoneStorage get() {
    MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
    return server == null || !server.isSameThread() ? null
      : server.overworld().getDataStorage().computeIfAbsent(ZoneStorage::load, ZoneStorage::new, FILE_ID);
  }

  public static ZoneStorage load(CompoundTag nbt) {
    ZoneStorage storage = new ZoneStorage();
    CompoundTag saved = nbt.getCompound("zones");
    for (String id : saved.getAllKeys()) {
      storage.zones.put(id, saved.getByteArray(id));
    }
    return storage;
  }

  @Override
  public CompoundTag save(CompoundTag nbt) {
    CompoundTag saved = new CompoundTag();
    zones.forEach(saved::putByteArray);
    nbt.put("zones", saved);
    return nbt;
  }

  /** Stores a copy of the zone and returns its id. */
  public String put(ZonePlan zone) {
    byte[] data = zone.toBytes();
    String id = hash(data);
    if (zones.putIfAbsent(id, data) == null) {
      setDirty();
    }
    return id;
  }

  /** A copy of the stored zone, or an empty one if there is none with this id (e.g. a map of another world). */
  public ZonePlan read(String id) {
    ZonePlan zone = new ZonePlan();
    byte[] data = zones.get(id);
    if (data != null) {
      zone.fromBytes(data);
    } else if (reported.add(id)) {
      BCRebornRobotics.LOGGER.warn("The zone {} of a map is not stored in this world, it is treated as empty", id);
    }
    return zone;
  }

  private static String hash(byte[] data) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
