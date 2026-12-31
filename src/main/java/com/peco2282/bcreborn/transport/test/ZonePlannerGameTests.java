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
package com.peco2282.bcreborn.transport.test;

import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.common.ChunkIndex;
import com.peco2282.bcreborn.common.packet.c2s.RequestZonePlanComputeMapPacket;
import com.peco2282.bcreborn.common.packet.c2s.RequestZonePlanPaintAreaPacket;
import com.peco2282.bcreborn.core.CoreItems;
import com.peco2282.bcreborn.core.item.MapLocationItem;
import com.peco2282.bcreborn.robotics.RoboticsBlocks;
import com.peco2282.bcreborn.robotics.block.entity.ZonePlanBlockEntity;
import com.peco2282.bcreborn.robotics.zone.ZoneChunk;
import com.peco2282.bcreborn.robotics.zone.ZoneMapView;
import com.peco2282.bcreborn.robotics.zone.ZonePlan;
import com.peco2282.bcreborn.robotics.zone.ZoneStorage;
import com.peco2282.bcreborn.api.serialization.NbtWriter;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The Zone Planner's zones (painting, saving, sending) and the arithmetic of its windowed and fullscreen map
 * ({@link ZoneMapView}); the screen itself only runs on a client.
 */
@GameTestHolder(BCRebornTransport.MODID)
public class ZonePlannerGameTests {
  private static final String SMALL = "empty_3x3";
  private static final BlockPos POS = new BlockPos(1, 2, 1);

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new GameTestAssertException(message);
  }

  private static ZonePlanBlockEntity planner(GameTestHelper helper) {
    helper.setBlock(POS, RoboticsBlocks.ZONE_PLAN.get().defaultBlockState());
    return TestBlocks.be(helper, POS, ZonePlanBlockEntity.class);
  }

  /** Painting and erasing whole rectangles gives the same zone as doing it block by block. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = SMALL, templateNamespace = BCRebornTransport.MODID)
  public void zoneRectanglesMatchSingleBlocks(GameTestHelper helper) {
    RandomSource random = RandomSource.create(42);
    ZonePlan zone = new ZonePlan();
    boolean[][] expected = new boolean[120][120];
    for (int step = 0; step < 60; step++) {
      int x1 = random.nextInt(120), x2 = x1 + random.nextInt(120 - x1);
      int z1 = random.nextInt(120), z2 = z1 + random.nextInt(120 - z1);
      boolean add = random.nextInt(5) < 2;
      // Around 0, so that negative chunks are covered too.
      zone.fill(x1 - 60, z1 - 60, x2 - 60, z2 - 60, add);
      for (int x = x1; x <= x2; x++) Arrays.fill(expected[x], z1, z2 + 1, add);
      for (int x = 0; x < 120; x++) {
        for (int z = 0; z < 120; z++) {
          check(helper, zone.get(x - 60, z - 60) == expected[x][z], "Wrong at " + (x - 60) + ", " + (z - 60) + " after step " + step);
        }
      }
    }
    zone.fill(-1000000000, -1000000000, 1000000000, 1000000000, false);
    check(helper, zone.distanceToSquared(BlockPos.ZERO) == Double.MAX_VALUE, "An erased zone must keep no empty chunks");
    helper.succeed();
  }

  /** The largest zone a planner can paint still fits into an item in a packet, and zones of older worlds load. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = SMALL, templateNamespace = BCRebornTransport.MODID)
  public void largeZoneFitsOnAMapItem(GameTestHelper helper) {
    ZonePlanBlockEntity planner = planner(helper);
    BlockPos pos = planner.getBlockPos();
    planner.paintArea(2, pos.getX() - 5000, pos.getZ() - 5000, pos.getX() + 5000, pos.getZ() + 5000, true);
    ZonePlan zone = TestBlocks.req(planner.getArea(2));
    // The chunk of the planner is in the middle of the area.
    int half = ZonePlanBlockEntity.RESOLUTION / 2;
    int minX = (pos.getX() & ~15) - half, minZ = (pos.getZ() & ~15) - half;
    int maxX = minX + ZonePlanBlockEntity.RESOLUTION - 1, maxZ = minZ + ZonePlanBlockEntity.RESOLUTION - 1;
    check(helper, zone.get(minX, minZ) && zone.get(maxX, maxZ) && !zone.get(minX - 1, minZ) && !zone.get(maxX, maxZ + 1),
      "Exactly the area the planner maps must be painted");
    // A gap in every chunk: none can be saved as a full one.
    for (int x = minX + 5; x <= maxX; x += 16) planner.paintArea(2, x, minZ, x, maxZ, false);

    ItemStack map = new ItemStack(CoreItems.MAP_LOCATION.get());
    MapLocationItem.setZone(map, zone);
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    buffer.writeItem(map);
    check(helper, buffer.readableBytes() < 1048576, "The map item is too large for a packet: " + buffer.readableBytes());
    ItemStack received = buffer.readItem();
    ZonePlan read = (ZonePlan) ((MapLocationItem) received.getItem()).getZone(received);
    check(helper, read.get(minX, minZ) && read.get(maxX, maxZ) && !read.get(minX + 5, minZ) && !read.get(maxX + 1, maxZ),
      "The zone must be the same after it was sent");

    CompoundTag saved = planner.saveWithFullMetadata();
    check(helper, saved.contains("selectedArea[2]") && !planner.getUpdateTag().contains("selectedArea[2]"),
      "Zones are saved, but not sent with the block");

    ZoneChunk chunk = new ZoneChunk();
    chunk.set(3, 4, true);
    CompoundTag old = new CompoundTag();
    NbtWriter.of(old).putMap("chunkMapping", Map.of(new ChunkIndex(-2, 7), chunk),
      (w, k) -> k.writeTag(w.getTag()), (w, v) -> v.writeTag(w.getTag())).done();
    ZonePlan loaded = new ZonePlan();
    loaded.readTag(old);
    check(helper, loaded.get(-32 + 3, 112 + 4) && !loaded.get(-32 + 4, 112 + 4), "A zone saved in the old format must load");

    CompoundTag damaged = new CompoundTag();
    damaged.putByteArray("chunks", new byte[]{0, 0, 1, 0, 9});
    loaded.readTag(damaged);
    check(helper, !loaded.get(-32 + 3, 112 + 4), "Damaged data must give an empty zone");
    helper.succeed();
  }

  /** A map only carries the id of its zone: it can be shown in chat, copied and written again without side effects. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = SMALL, templateNamespace = BCRebornTransport.MODID)
  public void zoneOfAMapIsStoredWithTheWorld(GameTestHelper helper) {
    MapLocationItem item = CoreItems.MAP_LOCATION.get();
    ZonePlan zone = new ZonePlan();
    for (int x = 0; x < 2048; x += 16) {
      for (int z = 0; z < 2048; z += 16) zone.fill(x, z, x + 14, z + 15, true);
    }
    ItemStack map = new ItemStack(item);
    MapLocationItem.setZone(map, zone);
    String shown = net.minecraft.network.chat.Component.Serializer.toJson(map.getDisplayName());
    check(helper, shown.length() < 262144, "The name of a map in chat must fit in a packet, got " + shown.length());

    // Changing the painted zone, or the zone read from one map, must not change what the map holds.
    ItemStack copy = map.copy();
    zone.fill(0, 0, 100, 100, false);
    ((ZonePlan) item.getZone(copy)).fill(0, 0, 100, 100, false);
    check(helper, item.getZone(map).contains(0, 64, 0) && item.getZone(copy).contains(0, 64, 0), "A stored zone must not change");
    MapLocationItem.setZone(copy, zone);
    check(helper, item.getZone(map).contains(0, 64, 0) && !item.getZone(copy).contains(0, 64, 0), "A copy must be independent");

    // The same zone, painted in another order, is stored once.
    ZonePlan a = new ZonePlan();
    a.fill(0, 0, 40, 3, true);
    ZonePlan b = new ZonePlan();
    b.fill(20, 0, 40, 3, true);
    b.fill(0, 0, 20, 3, true);
    ZoneStorage storage = new ZoneStorage();
    String id = storage.put(a);
    check(helper, id.equals(storage.put(b)), "Equal zones must share an id");
    ZoneStorage loaded = ZoneStorage.load(storage.save(new CompoundTag()));
    check(helper, loaded.read(id).get(40, 3) && !loaded.read(id).get(41, 3), "The zones must be saved");

    // A map of another world: an empty zone, not "no zone", which would send a robot anywhere around it.
    ItemStack foreign = map.copy();
    foreign.getOrCreateTag().getCompound("zone").putString("id", "unknown");
    check(helper, item.getZone(foreign) instanceof ZonePlan none && !none.contains(0, 64, 0), "An unknown zone must be empty");

    // Maps written before the zones moved to the world.
    ItemStack old = map.copy();
    CompoundTag inline = new CompoundTag();
    a.writeTag(inline);
    old.getOrCreateTag().put("zone", inline);
    check(helper, item.getZone(old).contains(40, 64, 3) && !item.getZone(old).contains(41, 64, 3), "An old map must keep its zone");
    helper.succeed();
  }

  /** A stroke is sent as a rectangle; an unknown colour is ignored. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = SMALL, templateNamespace = BCRebornTransport.MODID)
  public void zoneStrokeIsSentAsRectangle(GameTestHelper helper) {
    ZonePlanBlockEntity planner = planner(helper);
    BlockPos pos = planner.getBlockPos();
    var sent = new RequestZonePlanPaintAreaPacket(pos, 15, pos.getX() - 900, -7, pos.getX() + 900, 12, true);
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    sent.encode(buffer);
    check(helper, RequestZonePlanPaintAreaPacket.decode(buffer).equals(sent) && buffer.readableBytes() == 0, "The packet must arrive as it was sent");
    planner.paintArea(16, pos.getX(), pos.getZ(), pos.getX(), pos.getZ(), true);
    planner.paintArea(4, pos.getX(), pos.getZ(), pos.getX() + 2, pos.getZ(), true);
    planner.paintArea(4, pos.getX() + 1, pos.getZ(), pos.getX() + 1, pos.getZ(), false);
    ZonePlan zone = TestBlocks.req(planner.getArea(4));
    check(helper, zone.get(pos.getX(), pos.getZ()) && !zone.get(pos.getX() + 1, pos.getZ()) && zone.get(pos.getX() + 2, pos.getZ()),
      "The strokes must be applied in order");
    helper.succeed();
  }

  /** Zoom steps, fullscreen size, dragging, centring and the blocks under a rectangle. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = SMALL, templateNamespace = BCRebornTransport.MODID)
  public void zoneMapViewFollowsTheMouse(GameTestHelper helper) {
    ZoneMapView view = ZoneMapView.windowed(100, 50, 213, 100, 1000, -2000, 1.0F);
    check(helper, view.contains(100, 50) && view.contains(312.9, 149.9) && !view.contains(313, 60) && !view.contains(99.9, 60), "Wrong map bounds");
    check(helper, Math.abs(view.blockX(206.5) - 1000) <= 1 && Math.abs(view.blockZ(100) + 2000) <= 1, "The centre must be in the middle");

    int[] one = view.blocksBetween(150.7, 80.2, 150.1, 80.9);
    check(helper, one[0] == one[2] && one[1] == one[3] && one[0] == view.blockX(150) && one[1] == view.blockZ(80), "A click is one block");
    int under = view.blockX(150);
    view.drag(-30, 20);
    check(helper, view.blockX(120) == under && view.getCenterZ() == -2020, "The dragged block must stay under the mouse");
    int target = view.blockX(250), targetZ = view.blockZ(60);
    view.centerOn(250, 60);
    check(helper, view.getCenterX() == target && view.getCenterZ() == targetZ, "A right click must centre the clicked block");

    for (float step : new float[]{2, 3, 4, 5, 6, 7, 8}) {
      check(helper, view.zoom(false) && view.getBlocksPerPixel() == step, "Zooming out must reach " + step + ", got " + view.getBlocksPerPixel());
    }
    check(helper, !view.zoom(false) && view.getBlocksPerPixel() == 8, "8 blocks per pixel is the end");
    int[] wide = view.blocksBetween(150, 80, 151, 80);
    check(helper, wide[2] - wide[0] == 15 && wide[3] - wide[1] == 7, "Two pixels must cover 16 x 8 blocks, got " + Arrays.toString(wide));

    ZoneMapView full = ZoneMapView.fullscreen(480, 270, view.getCenterX(), view.getCenterZ(), view.getBlocksPerPixel());
    check(helper, full.getBlocksPerPixel() == 4 && full.width == 480 && full.height == 270 && full.pixelSize == 1 && !full.zoom(false),
      "The fullscreen map must show at most 4 blocks per pixel");
    for (float step : new float[]{3, 2, 1, 0.5F, 0.25F, 0.125F}) {
      check(helper, full.zoom(true) && full.getBlocksPerPixel() == step, "Zooming in must reach " + step + ", got " + full.getBlocksPerPixel());
    }
    check(helper, !full.zoom(true), "0.125 blocks per pixel is the end");

    // A 4K window at GUI scale 1: the server draws at most MAX_SIZE pixels, each of them is shown larger.
    ZoneMapView large = ZoneMapView.fullscreen(3840, 2160, 0, 0, 1.0F);
    check(helper, large.pixelSize == 4 && large.width <= RequestZonePlanComputeMapPacket.MAX_SIZE && large.width * 4 >= 3840 && large.height * 4 >= 2160,
      "The map must fill the window and stay within the server's limit");
    check(helper, large.blockX(7) == large.blockX(4) && large.blockX(8) == large.blockX(4) + 1, "Every map pixel is 4 screen pixels wide");
    helper.succeed();
  }
}
