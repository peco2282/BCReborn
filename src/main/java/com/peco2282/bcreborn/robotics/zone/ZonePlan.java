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

import com.peco2282.bcreborn.api.core.IBufferSerializable;
import com.peco2282.bcreborn.api.core.INBTSerializable;
import com.peco2282.bcreborn.api.core.IZone;
import com.peco2282.bcreborn.common.ChunkIndex;
import com.peco2282.bcreborn.api.serialization.NbtReader;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.RandomSource;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;


public class ZonePlan implements IZone, IBufferSerializable, INBTSerializable {
  private final HashMap<ChunkIndex, ZoneChunk> chunkMapping = new HashMap<>();

  public boolean get(int x, int z) {
    int xChunk = x >> 4;
    int zChunk = z >> 4;
    ChunkIndex chunkId = new ChunkIndex(xChunk, zChunk);
    ZoneChunk property;

    if (!chunkMapping.containsKey(chunkId)) {
      return false;
    } else {
      property = chunkMapping.get(chunkId);
      return property.get(x & 0xF, z & 0xF);
    }
  }

  public void set(int x, int z, boolean val) {
    int xChunk = x >> 4;
    int zChunk = z >> 4;
    ChunkIndex chunkId = new ChunkIndex(xChunk, zChunk);
    ZoneChunk property;

    if (!chunkMapping.containsKey(chunkId)) {
      if (val) {
        property = new ZoneChunk();
        chunkMapping.put(chunkId, property);
      } else {
        return;
      }
    } else {
      property = chunkMapping.get(chunkId);
    }

    property.set(x & 0xF, z & 0xF, val);

    if (property.isEmpty()) {
      chunkMapping.remove(chunkId);
    }
  }

  /** Adds the block columns of a rectangle (both corners included) to the zone, or removes them. */
  public void fill(int x1, int z1, int x2, int z2, boolean val) {
    if (!val) {
      // Only chunks that hold something can lose something, however large the rectangle is.
      chunkMapping.entrySet().removeIf(e -> {
        int left = e.getKey().x << 4;
        int top = e.getKey().z << 4;
        if (left > x2 || left + 15 < x1 || top > z2 || top + 15 < z1) return false;
        if (left >= x1 && left + 15 <= x2 && top >= z1 && top + 15 <= z2) return true;
        fillChunk(e.getValue(), left, top, x1, z1, x2, z2, false);
        return e.getValue().isEmpty();
      });
      return;
    }
    for (int cx = x1 >> 4; cx <= x2 >> 4; cx++) {
      for (int cz = z1 >> 4; cz <= z2 >> 4; cz++) {
        int left = cx << 4;
        int top = cz << 4;
        ChunkIndex id = new ChunkIndex(cx, cz);
        if (left >= x1 && left + 15 <= x2 && top >= z1 && top + 15 <= z2) {
          chunkMapping.put(id, ZoneChunk.full());
        } else {
          fillChunk(chunkMapping.computeIfAbsent(id, k -> new ZoneChunk()), left, top, x1, z1, x2, z2, true);
        }
      }
    }
  }

  private static void fillChunk(ZoneChunk chunk, int left, int top, int x1, int z1, int x2, int z2, boolean val) {
    for (int x = Math.max(left, x1); x <= Math.min(left + 15, x2); x++) {
      for (int z = Math.max(top, z1); z <= Math.min(top + 15, z2); z++) {
        chunk.set(x & 0xF, z & 0xF, val);
      }
    }
  }

  /**
   * One byte array in the packet format. A compound for every chunk, as in the original, makes a map item of a large
   * zone exceed the 2 MB the game accepts for NBT in a packet.
   */
  @Override
  public void writeTag(CompoundTag nbt) {
    nbt.putByteArray("chunks", toBytes());
  }

  /** The zone in the packet format. */
  byte[] toBytes() {
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    writeData(buffer);
    byte[] data = new byte[buffer.readableBytes()];
    buffer.readBytes(data);
    return data;
  }

  /** Damaged data, e.g. of an item made with a command, gives an empty zone. */
  void fromBytes(byte[] data) {
    try {
      readData(new FriendlyByteBuf(Unpooled.wrappedBuffer(data)));
    } catch (IndexOutOfBoundsException | DecoderException e) {
      chunkMapping.clear();
    }
  }

  @Override
  public void readTag(CompoundTag nbt) {
    if (nbt.contains("chunks", Tag.TAG_BYTE_ARRAY)) {
      fromBytes(nbt.getByteArray("chunks"));
      return;
    }
    // Zones saved before 2026-12-30.
    NbtReader.of(nbt)
      .readMap("chunkMapping", chunkMapping, r -> {
        ChunkIndex id = new ChunkIndex();
        id.readTag(r.getTag());
        return id;
      }, r -> {
        ZoneChunk chunk = new ZoneChunk();
        chunk.readTag(r.getTag());
        return chunk;
      })
      .done();
  }

  @Override
  public double distanceTo(BlockPos index) {
    return Math.sqrt(distanceToSquared(index));
  }

  @Override
  public double distanceToSquared(BlockPos index) {
    double maxSqrDistance = Double.MAX_VALUE;

    for (Map.Entry<ChunkIndex, ZoneChunk> e : chunkMapping.entrySet()) {
      double dx = ((e.getKey().x << 4) + 8) - index.getX();
      double dz = ((e.getKey().z << 4) + 8) - index.getZ();

      double sqrDistance = dx * dx + dz * dz;

      if (sqrDistance < maxSqrDistance) {
        maxSqrDistance = sqrDistance;
      }
    }

    return maxSqrDistance;
  }

  @Override
  public boolean contains(double x, double y, double z) {
    int xBlock = (int) Math.floor(x);
    int zBlock = (int) Math.floor(z);

    return get(xBlock, zBlock);
  }

  @Override
  public BlockPos getRandomBlockIndex(RandomSource rand) {
    if (chunkMapping.isEmpty()) {
      return BlockPos.ZERO;
    }

    int chunkId = rand.nextInt(chunkMapping.size());

    for (Map.Entry<ChunkIndex, ZoneChunk> e : chunkMapping.entrySet()) {
      if (chunkId == 0) {
        BlockPos i = e.getValue().getRandomBlockIndex(rand);
        i = i.offset(e.getKey().x << 4, 0, e.getKey().z << 4);

        return i;
      }

      chunkId--;
    }

    return BlockPos.ZERO;
  }

  @Override
  public void readData(FriendlyByteBuf stream) {
    chunkMapping.clear();
    int size = stream.readInt();
    for (int i = 0; i < size; i++) {
      ChunkIndex key = new ChunkIndex();
      ZoneChunk value = new ZoneChunk();
      key.readData(stream);
      value.readData(stream);
      chunkMapping.put(key, value);
    }
  }

  @Override
  public void writeData(FriendlyByteBuf stream) {
    stream.writeInt(chunkMapping.size());
    // In a fixed order: equal zones must give equal data (see ZoneStorage).
    chunkMapping.entrySet().stream()
      .sorted(Comparator.comparingInt((Map.Entry<ChunkIndex, ZoneChunk> e) -> e.getKey().x).thenComparingInt(e -> e.getKey().z))
      .forEach(e -> {
        e.getKey().writeData(stream);
        e.getValue().writeData(stream);
      });
  }
}
