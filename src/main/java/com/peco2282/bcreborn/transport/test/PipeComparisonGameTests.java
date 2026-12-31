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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import com.peco2282.bcreborn.api.transport.PipeWire;
import com.peco2282.bcreborn.common.utils.Utils;
import com.peco2282.bcreborn.transport.pipe.PipeGlassColor;
import com.peco2282.bcreborn.transport.pipe.behaviour.impl.WoodPipeLogic;
import com.peco2282.bcreborn.transport.pipe.pluggable.PlugPluggable;
import net.minecraft.world.Container;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;

/** Differences to the original pipes found by the second comparison (2026-12-31). */
@GameTestHolder(BCRebornTransport.MODID)
public class PipeComparisonGameTests {
  private static final BlockPos CENTER = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("false, _ -> fail")
  private static void check(boolean condition, String message) {
    if (!condition) throw new GameTestAssertException(message);
  }

  private static PipeBlockEntity pipe(GameTestHelper helper, BlockPos pos, PipeType type, PipeMaterial material) {
    BlockState state = TransportBlocks.get(type, material).get().defaultBlockState();
    helper.setBlock(pos, Block.updateFromNeighbourShapes(state, helper.getLevel(), helper.absolutePos(pos)));
    return TestBlocks.be(helper, pos, PipeBlockEntity.class);
  }

  /** A pipe is no inventory: a machine puts its output into the pipe, not into the pipe's filter. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void machinesPutTheirOutputIntoThePipe(GameTestHelper helper) {
    helper.setBlock(CENTER, Blocks.CHEST);
    PipeBlockEntity pipe = pipe(helper, CENTER.east(), PipeType.ITEM, PipeMaterial.COBBLESTONE);
    BlockPos machine = helper.absolutePos(CENTER);
    check(!(pipe instanceof Container), "A pipe must not be a Container");
    check(Utils.addToRandomInventoryAround(helper.getLevel(), machine, new ItemStack(Items.COBBLESTONE, 64)) == 0,
      "A pipe takes nothing as an inventory");
    ItemStack output = new ItemStack(Items.COBBLESTONE, 64);
    output.shrink(Utils.addToRandomInjectableAround(helper.getLevel(), machine, null, output));
    check(output.isEmpty(), "The pipe takes the whole stack");
    check(pipe.getTravelingItems().size() == 1 && pipe.getTravelingItems().get(0).getStack().getCount() == 64,
      "The 64 cobblestone must travel in the pipe");
    check(pipe.getFilter(Direction.UP).isEmpty(), "The filter stays empty");
    helper.succeed();
  }

  /** Original injectItem(): only through a connected side. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void plugsKeepMachinesOut(GameTestHelper helper) {
    helper.setBlock(CENTER, Blocks.CHEST);
    PipeBlockEntity pipe = pipe(helper, CENTER.east(), PipeType.ITEM, PipeMaterial.COBBLESTONE);
    var open = pipe.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST).orElseThrow(IllegalStateException::new);
    check(open.insertItem(0, new ItemStack(Items.DIRT), true).isEmpty(), "The connected side takes items");
    pipe.setPipePluggable(Direction.WEST, new PlugPluggable());
    ItemStack output = new ItemStack(Items.COBBLESTONE, 64);
    check(Utils.addToRandomInjectableAround(helper.getLevel(), helper.absolutePos(CENTER), null, output) == 0, "A plug keeps machines out");
    var closed = pipe.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST).resolve();
    check(closed.isEmpty() || closed.get().insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "A plug keeps hoppers out");
    check(pipe.getTravelingItems().isEmpty(), "Nothing may be inside");
    helper.succeed();
  }

  /** Original EntityArrow is the plain arrow: a trident must not become one. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void obsidianPipeLeavesTridentsAlone(GameTestHelper helper) {
    helper.setBlock(new BlockPos(1, 1, 0), Blocks.CHEST);
    PipeBlockEntity pipe = pipe(helper, CENTER, PipeType.ITEM, PipeMaterial.OBSIDIAN);
    TestBlocks.req(pipe.getBattery()).setEnergy(2560);
    ThrownTrident trident = TestBlocks.req(EntityType.TRIDENT.create(helper.getLevel()));
    BlockPos abs = helper.absolutePos(new BlockPos(1, 1, 2));
    trident.setPos(abs.getX() + 0.5, abs.getY() + 0.3, abs.getZ() + 0.5);
    trident.setNoGravity(true);
    trident.pickup = AbstractArrow.Pickup.ALLOWED;
    helper.getLevel().addFreshEntity(trident);
    AbstractArrow arrow = TestBlocks.req(EntityType.ARROW.create(helper.getLevel()));
    arrow.setPos(abs.getX() + 0.5, abs.getY() + 0.6, abs.getZ() + 0.5);
    arrow.setNoGravity(true);
    arrow.pickup = AbstractArrow.Pickup.ALLOWED;
    helper.getLevel().addFreshEntity(arrow);
    helper.runAfterDelay(40, () -> {
      check(arrow.isRemoved(), "The arrow is sucked in");
      check(!trident.isRemoved(), "The trident stays");
      trident.discard();
      helper.succeed();
    });
  }

  /** Original PipeLogicWood.blockActivated(): the wrench picks the arm it hits. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void wrenchPicksTheArmOfAWoodPipe(GameTestHelper helper) {
    for (Direction side : new Direction[]{Direction.NORTH, Direction.EAST, Direction.WEST}) {
      helper.setBlock(CENTER.relative(side), Blocks.CHEST);
    }
    PipeBlockEntity pipe = pipe(helper, CENTER, PipeType.ITEM, PipeMaterial.WOOD);
    BlockPos abs = helper.absolutePos(CENTER);
    for (Direction side : new Direction[]{Direction.WEST, Direction.NORTH, Direction.EAST, Direction.NORTH}) {
      WoodPipeLogic.onWrench(pipe, null, new BlockHitResult(Vec3.atCenterOf(abs).relative(side, 0.4), Direction.UP, abs, false));
      check(pipe.getExtractionSide() == side, "The " + side + " arm was hit, but the pipe extracts from " + pipe.getExtractionSide());
    }
    WoodPipeLogic.onWrench(pipe, null, new BlockHitResult(Vec3.atCenterOf(abs).relative(Direction.SOUTH, 0.4), Direction.UP, abs, false));
    check(pipe.getExtractionSide() == Direction.NORTH, "A side without an inventory cannot be picked");
    WoodPipeLogic.onWrench(pipe, null, new BlockHitResult(Vec3.atCenterOf(abs).relative(Direction.UP, 0.25), Direction.UP, abs, false));
    check(pipe.getExtractionSide() == Direction.WEST, "The centre goes on to the next side, got " + pipe.getExtractionSide());
    helper.succeed();
  }

  /** Original Pipe.isWireConnectedTo(): a plug cuts the wires of a structure pipe too. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void plugsCutTheWiresOfStructurePipes(GameTestHelper helper) {
    PipeBlockEntity a = pipe(helper, CENTER, PipeType.STRUCTURE, PipeMaterial.COBBLESTONE);
    PipeBlockEntity b = pipe(helper, CENTER.east(), PipeType.ITEM, PipeMaterial.COBBLESTONE);
    a.addWire(PipeWire.RED);
    b.addWire(PipeWire.RED);
    check(a.getRuntime().isWireConnected(PipeWire.RED, Direction.EAST), "A structure pipe carries wires to the pipe next to it");
    b.setPipePluggable(Direction.WEST, new PlugPluggable());
    check(!a.getRuntime().isWireConnected(PipeWire.RED, Direction.EAST), "A plug cuts the wire");
    helper.succeed();
  }

  /** Original SchematicPipe.rotateLeft(): the statements of a gate turn with the blueprint. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void gateStatementsTurnWithTheBlueprint(GameTestHelper helper) {
    var schematic = new com.peco2282.bcreborn.transport.schematics.SchematicPipe();
    schematic.state = TransportBlocks.get(PipeType.ITEM, PipeMaterial.IRON).get().defaultBlockState();
    CompoundTag gate = new CompoundTag();
    gate.putString("action[0]", BCRebornTransport.location("pipe.dir.east").toString());
    CompoundTag pluggable = new CompoundTag();
    pluggable.put("gate", gate);
    CompoundTag sides = new CompoundTag();
    sides.put("pluggable[" + Direction.NORTH.ordinal() + "]", pluggable);
    schematic.tileNBT = new CompoundTag();
    schematic.tileNBT.put("SideProperties", sides);
    BlockPos abs = helper.absolutePos(CENTER);
    schematic.rotateLeft(new com.peco2282.bcreborn.common.blueprint.BptContext(helper.getLevel(),
      new com.peco2282.bcreborn.common.Box(abs, abs), new com.peco2282.bcreborn.api.blueprints.MappingRegistry()));
    String turned = schematic.tileNBT.getCompound("SideProperties").getCompound("pluggable[" + Direction.EAST.ordinal() + "]")
      .getCompound("gate").getString("action[0]");
    check(turned.endsWith("pipe.dir.south"), "East becomes south, got " + turned);
    helper.succeed();
  }

  /** Original PipeExtensionListener: the placed pipe keeps the glass colour of its item. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void stripesPlacesStainedPipes(GameTestHelper helper) {
    BlockPos middle = CENTER;
    pipe(helper, new BlockPos(0, 1, 1), PipeType.ITEM, PipeMaterial.COBBLESTONE);
    PipeBlockEntity stripes = pipe(helper, middle, PipeType.ITEM, PipeMaterial.STRIPES);
    ItemStack stone = new ItemStack(TransportBlocks.get(PipeType.ITEM, PipeMaterial.STONE).get());
    stripes.injectItem(PipeGlassColor.with(stone, DyeColor.RED), Direction.WEST);
    helper.succeedWhen(() -> {
      PipeBlockEntity placed = TestBlocks.be(helper, middle, PipeBlockEntity.class);
      helper.assertTrue(placed.getPipeMaterial() == PipeMaterial.STONE, "The stone pipe must be placed");
      helper.assertTrue(placed.getGlassColor() == DyeColor.RED, "It must stay red, got " + placed.getGlassColor());
    });
  }

  /** Original getDrops(): wires come back through the pipe when a Stripes pipe retracts. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void stripesTakesTheWiresOfARemovedPipe(GameTestHelper helper) {
    pipe(helper, new BlockPos(0, 1, 1), PipeType.ITEM, PipeMaterial.COBBLESTONE);
    PipeBlockEntity removed = pipe(helper, CENTER, PipeType.ITEM, PipeMaterial.STONE);
    removed.addWire(PipeWire.RED);
    PipeBlockEntity stripes = pipe(helper, CENTER.east(), PipeType.ITEM, PipeMaterial.STRIPES);
    var area = new AABB(helper.absolutePos(CENTER)).inflate(4);
    helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area).forEach(net.minecraft.world.entity.Entity::discard);
    stripes.injectItem(new ItemStack(TransportBlocks.get(PipeType.ITEM, PipeMaterial.VOID).get()), Direction.WEST);
    helper.succeedWhen(() -> {
      PipeBlockEntity moved = TestBlocks.be(helper, CENTER, PipeBlockEntity.class);
      helper.assertTrue(moved.getPipeMaterial() == PipeMaterial.STRIPES, "The stripes pipe must move back");
      helper.assertTrue(moved.getTravelingItems().stream().anyMatch(i -> i.getStack().is(PipeWire.RED.getStack().getItem())),
        "The wire must travel back in the pipe");
    });
  }

  /** A filter set in a screen marks the chunk for saving. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void filtersMarkTheChunkForSaving(GameTestHelper helper) {
    PipeBlockEntity pipe = pipe(helper, CENTER, PipeType.ITEM, PipeMaterial.EMERALD);
    var chunk = helper.getLevel().getChunkAt(helper.absolutePos(CENTER));
    chunk.setUnsaved(false);
    pipe.getFilter(Direction.UP).setItem(0, new ItemStack(Items.DIRT));
    pipe.getFilter(Direction.UP).setChanged();
    check(chunk.isUnsaved(), "The chunk must be saved");
    helper.succeed();
  }
}
