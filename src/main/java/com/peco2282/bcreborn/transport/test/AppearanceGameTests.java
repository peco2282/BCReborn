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
import com.peco2282.bcreborn.builders.BuildersBlock;
import com.peco2282.bcreborn.builders.block.entity.ConstructionMarkerBlockEntity;
import com.peco2282.bcreborn.common.Box;
import com.peco2282.bcreborn.common.LaserKind;
import com.peco2282.bcreborn.common.block.MarkerBlock;
import com.peco2282.bcreborn.factory.FactoryBlocks;
import com.peco2282.bcreborn.factory.block.TankBlock;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The state behind what the client draws: stacked tanks, box colours, the Construction Marker. */
@GameTestHolder(BCRebornTransport.MODID)
public class AppearanceGameTests {
  private static final String TEMPLATE = "empty_3x3";
  private static final BlockPos CENTER = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("false, _ -> fail")
  private static void check(boolean condition, String message) {
    if (!condition) throw new GameTestAssertException(message);
  }

  /** Original {@code BlockTank.getIconAbsolute()}: a tank on another tank has its own side texture. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 60)
  public void tankShowsWhetherItStandsOnATank(GameTestHelper helper) {
    BlockState tank = FactoryBlocks.TANK.get().defaultBlockState();
    BlockPos above = CENTER.above();
    helper.setBlock(CENTER, tank);
    helper.setBlock(above, tank);
    // A world saved before the state followed the tank below: the upper tank is found out on its first tick.
    helper.succeedWhen(() -> {
      check(!helper.getBlockState(CENTER).getValue(TankBlock.IS_STACKED), "The bottom tank stands on no tank");
      check(helper.getBlockState(above).getValue(TankBlock.IS_STACKED), "The upper tank stands on a tank");
      check(tank.skipRendering(tank, Direction.UP) && !tank.skipRendering(tank, Direction.NORTH),
        "Only the faces between two tanks of a column are hidden");
      helper.setBlock(CENTER, Blocks.STONE);
      check(!helper.getBlockState(above).getValue(TankBlock.IS_STACKED), "A tank whose lower tank is gone is no longer stacked");
    });
  }

  /** Original {@code RenderBoxProvider.getTexture()}: the kind of a box chooses its laser. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void boxLasersFollowTheKindOfTheBox(GameTestHelper helper) {
    Box box = new Box(0, 0, 0, 3, 3, 3);
    for (var pair : java.util.Map.of(Box.Kind.STRIPES, LaserKind.Stripes, Box.Kind.BLUE_STRIPES, LaserKind.BlueStripes,
      Box.Kind.LASER_RED, LaserKind.Red).entrySet()) {
      box.kind = pair.getKey();
      box.createLaserData();
      for (var laser : box.lasersData) {
        check(laser.kind == pair.getValue(), pair.getKey() + " must be drawn with " + pair.getValue() + ", got " + laser.kind);
      }
    }
    helper.succeed();
  }

  /**
   * Original {@code BlockConstructionMarker.onBlockPlacedBy()}: the marker builds the way the player looks. That is
   * apart from the face it is mounted on, or the next block update breaks a marker on the ground.
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 40)
  public void constructionMarkerKeepsItsMountAndItsDirection(GameTestHelper helper) {
    helper.setBlock(CENTER.below(), Blocks.STONE);
    BlockState state = BuildersBlock.CONSTRUCTION_MARKER.get().defaultBlockState().setValue(MarkerBlock.FACING, Direction.UP);
    helper.setBlock(CENTER, state);
    Player player = helper.makeMockPlayer();
    player.setYRot(Direction.SOUTH.toYRot());
    player.setXRot(80);
    BlockPos pos = helper.absolutePos(CENTER);
    state.getBlock().setPlacedBy(helper.getLevel(), pos, state, player, ItemStack.EMPTY);

    // A block update next to it.
    helper.setBlock(CENTER.east(), Blocks.STONE);
    check(helper.getBlockState(CENTER).is(state.getBlock()), "The marker must stay on the ground");
    check(helper.getBlockState(CENTER).getValue(MarkerBlock.FACING) == Direction.UP, "The marker stays mounted on the ground");
    ConstructionMarkerBlockEntity marker = TestBlocks.be(helper, CENTER, ConstructionMarkerBlockEntity.class);
    check(marker.getDirection() == Direction.SOUTH, "The marker builds the way the player looks, got " + marker.getDirection());

    ConstructionMarkerBlockEntity loaded = new ConstructionMarkerBlockEntity(pos, state);
    CompoundTag saved = marker.saveWithoutMetadata();
    loaded.load(saved);
    check(loaded.getDirection() == Direction.SOUTH, "The direction is saved, got " + loaded.getDirection());

    // Placed before the direction was stored: it was the facing.
    saved.remove("direction");
    ConstructionMarkerBlockEntity old = new ConstructionMarkerBlockEntity(pos, state.setValue(MarkerBlock.FACING, Direction.WEST));
    old.load(saved);
    check(old.getDirection() == Direction.WEST, "An old marker keeps its direction, got " + old.getDirection());

    helper.succeedWhen(() -> {
      check(marker.laser != null, "The marker shows its direction with a laser");
      FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
      marker.writeData(buffer);
      ConstructionMarkerBlockEntity client = new ConstructionMarkerBlockEntity(pos, state);
      client.setLevel(helper.getLevel());
      client.readData(buffer);
      check(client.laser != null && client.laser.kind == LaserKind.Stripes && client.laser.tail.z > client.laser.head.z,
        "The client gets the laser towards the south");
    });
  }

  /** Original {@code TilePump.updateEntity()}: the LEDs follow the energy without anything being pumped. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void pumpLedFollowsItsEnergy(GameTestHelper helper) {
    helper.setBlock(CENTER.above(), FactoryBlocks.PUMP.get());
    var pump = TestBlocks.be(helper, CENTER.above(), com.peco2282.bcreborn.factory.block.entity.PumpBlockEntity.class);
    helper.runAfterDelay(5, () -> pump.getBattery().setEnergy(pump.getBattery().getMaxEnergyStored()));
    helper.runAfterDelay(6, () -> helper.succeedWhen(() -> check(pump.getLEDLevel(0) == 15, "A full pump shows its red LED fully lit")));
  }

  /** Original {@code TileFiller.getLEDLevel()}: green while building items are in flight, whatever the battery holds. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void fillerLedFollowsItsBuildingItems(GameTestHelper helper) {
    helper.setBlock(CENTER, com.peco2282.bcreborn.builders.BuildersBlock.FILLER.get());
    var filler = TestBlocks.be(helper, CENTER, com.peco2282.bcreborn.builders.block.entity.FillerBlockEntity.class);
    check(filler.getLEDLevel(1) == 0, "An idle filler shows no green LED");
    filler.getBuilders().add(new com.peco2282.bcreborn.common.builder.BuildingItem());
    check(filler.getLEDLevel(1) == 15, "A building item in flight lights the green LED");
    filler.getBuilders().clear();
    helper.succeed();
  }

  /** Original {@code BlockPump} has no front (LEDs on all four sides), the Mining Well and the Quarry have one. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = TEMPLATE, templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void pumpHasNoFront(GameTestHelper helper) {
    check(FactoryBlocks.PUMP.get().getDirectionProperty() == null, "A wrench must not turn the pump");
    for (var block : java.util.List.of(FactoryBlocks.MINING_WELL.get(), com.peco2282.bcreborn.builders.BuildersBlock.QUARRY.get())) {
      check(block.getDirectionProperty() == com.peco2282.bcreborn.common.block.BuildCraftBlock.HORIZONTAL_FACING, block + " has a front");
    }
    helper.succeed();
  }
}
