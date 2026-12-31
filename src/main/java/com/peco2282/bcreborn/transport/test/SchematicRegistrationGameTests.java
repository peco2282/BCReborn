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

import com.peco2282.bcreborn.api.blueprints.MappingRegistry;
import com.peco2282.bcreborn.api.blueprints.SchematicBlock;
import com.peco2282.bcreborn.api.blueprints.SchematicBlockEntity;
import com.peco2282.bcreborn.builders.schematics.SchematicBed;
import com.peco2282.bcreborn.builders.schematics.SchematicDoor;
import com.peco2282.bcreborn.builders.schematics.SchematicSign;
import com.peco2282.bcreborn.builders.schematics.SchematicSkull;
import com.peco2282.bcreborn.common.Box;
import com.peco2282.bcreborn.common.blueprint.BptContext;
import com.peco2282.bcreborn.common.blueprint.SchematicRegistry;
import com.peco2282.bcreborn.common.builder.schematics.SchematicBlockEntityCreative;
import com.peco2282.bcreborn.common.builder.schematics.SchematicIgnore;
import com.peco2282.bcreborn.common.builder.schematics.SchematicRotateMeta;
import com.peco2282.bcreborn.factory.FactoryBlocks;
import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.schematics.SchematicPipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.LinkedList;

/**
 * The original BuildCraft schematics of the vanilla block families and the BuildCraft blocks (SchematicRegistry), and
 * the inventory contents an original {@code SchematicTile} asks for.
 */
@GameTestHolder(BCRebornTransport.MODID)
public class SchematicRegistrationGameTests {

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  private static void expect(GameTestHelper helper, Block block, Class<?> type) {
    SchematicBlock schematic = SchematicRegistry.INSTANCE.createSchematicBlock(block.defaultBlockState());
    check(helper, type.isInstance(schematic), block + " must use " + type.getSimpleName() + ", got " + schematic.getClass().getSimpleName());
  }

  /** Blocks with a block entity must not fall back to the creative-only schematic, and the families get theirs. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void buildCraftAndVanillaFamiliesHaveTheirSchematics(GameTestHelper helper) {
    TransportBlocks.pipesForEach((type, material, block) -> expect(helper, block.get(), SchematicPipe.class));
    expect(helper, FactoryBlocks.TANK.get(), SchematicBlockEntity.class);
    expect(helper, FactoryBlocks.HOPPER.get(), SchematicBlockEntity.class);
    expect(helper, TransportBlocks.FILTERED_BUFFER.get(), SchematicBlockEntity.class);
    for (Block block : new Block[]{FactoryBlocks.TANK.get(), FactoryBlocks.HOPPER.get(), FactoryBlocks.PUMP.get(),
      FactoryBlocks.REFINERY.get(), FactoryBlocks.AUTO_WORKBENCH.get(), FactoryBlocks.FLOOD_GATE.get(), TransportBlocks.FILTERED_BUFFER.get()}) {
      check(helper, !(SchematicRegistry.INSTANCE.createSchematicBlock(block) instanceof SchematicBlockEntityCreative),
        block + " must be buildable in survival");
    }
    expect(helper, Blocks.RED_BED, SchematicBed.class);
    expect(helper, Blocks.SPRUCE_SIGN, SchematicSign.class);
    expect(helper, Blocks.SPRUCE_WALL_SIGN, SchematicSign.class);
    expect(helper, Blocks.CREEPER_HEAD, SchematicSkull.class);
    expect(helper, Blocks.BIRCH_DOOR, SchematicDoor.class);
    expect(helper, Blocks.SUNFLOWER, SchematicIgnore.class);
    expect(helper, Blocks.CHEST, SchematicRotateMeta.class);
    expect(helper, Blocks.FURNACE, SchematicRotateMeta.class);
    helper.succeed();
  }

  /** Original SchematicTile: building a chest needs its contents as well as the chest. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void chestSchematicRequiresItsContents(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 1, 1);
    helper.setBlock(pos, Blocks.CHEST);
    ChestBlockEntity chest = TestBlocks.be(helper, pos, ChestBlockEntity.class);
    chest.setItem(0, new ItemStack(Items.DIAMOND, 3));
    chest.setItem(5, new ItemStack(Items.COBBLESTONE, 17));
    BlockPos abs = helper.absolutePos(pos);
    BptContext context = new BptContext(helper.getLevel(), new Box(abs, abs), new MappingRegistry());
    SchematicBlock schematic = SchematicRegistry.INSTANCE.createSchematicBlock(helper.getLevel().getBlockState(abs));
    schematic.initializeFromObjectAt(context, abs.getX(), abs.getY(), abs.getZ());
    schematic.storeRequirements(context, abs.getX(), abs.getY(), abs.getZ());
    LinkedList<ItemStack> requirements = new LinkedList<>();
    schematic.getRequirementsForPlacement(context, requirements);
    String found = Arrays.toString(requirements.toArray());
    check(helper, requirements.stream().anyMatch(s -> s.is(Items.CHEST)), "The chest itself is needed, got " + found);
    check(helper, requirements.stream().anyMatch(s -> s.is(Items.DIAMOND) && s.getCount() == 3), "The diamonds are needed, got " + found);
    check(helper, requirements.stream().anyMatch(s -> s.is(Items.COBBLESTONE) && s.getCount() == 17), "The cobblestone is needed, got " + found);
    helper.succeed();
  }

  /** Original SchematicBed: only the foot costs a bed, and building it places both halves. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void bedSchematicPlacesBothHalves(GameTestHelper helper) {
    SchematicBlock schematic = SchematicRegistry.INSTANCE.createSchematicBlock(Blocks.BLUE_BED);
    schematic.state = Blocks.BLUE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
    BlockPos abs = helper.absolutePos(new BlockPos(1, 1, 0));
    BptContext context = new BptContext(helper.getLevel(), new Box(abs, abs), new MappingRegistry());
    LinkedList<ItemStack> requirements = new LinkedList<>();
    schematic.getRequirementsForPlacement(context, requirements);
    check(helper, requirements.size() == 1 && requirements.get(0).is(Items.BLUE_BED), "The foot must cost one blue bed, got " + requirements);
    schematic.placeInWorld(context, abs.getX(), abs.getY(), abs.getZ(), new LinkedList<>());
    helper.assertBlockProperty(new BlockPos(1, 1, 0), BedBlock.PART, BedPart.FOOT);
    helper.assertBlockProperty(new BlockPos(1, 1, 1), BedBlock.PART, BedPart.HEAD);
    SchematicBlock head = SchematicRegistry.INSTANCE.createSchematicBlock(Blocks.BLUE_BED);
    head.state = schematic.state.setValue(BedBlock.PART, BedPart.HEAD);
    check(helper, head.doNotBuild(), "The head must not be built on its own");
    helper.succeed();
  }

  private static BptContext context(GameTestHelper helper, BlockPos abs) {
    return new BptContext(helper.getLevel(), new Box(abs, abs), new MappingRegistry());
  }

  private static SchematicBlock schematic(net.minecraft.world.level.block.state.BlockState state) {
    SchematicBlock schematic = SchematicRegistry.INSTANCE.createSchematicBlock(state);
    schematic.state = state;
    return schematic;
  }

  /** Original SchematicDoor: the lower half costs the door and places both halves. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void doorSchematicPlacesBothHalves(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 1, 1);
    BlockPos abs = helper.absolutePos(pos);
    schematic(Blocks.BIRCH_DOOR.defaultBlockState()).placeInWorld(context(helper, abs), abs.getX(), abs.getY(), abs.getZ(), new LinkedList<>());
    helper.assertBlockProperty(pos, net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER);
    helper.assertBlockProperty(pos.above(), net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
    helper.succeed();
  }

  /** Original: seeds are planted young, and a block that changed its state on its own is not torn down again. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void changingBlocksCountAsBuilt(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 1, 1);
    BlockPos abs = helper.absolutePos(pos);
    BptContext context = context(helper, abs);
    helper.setBlock(pos.below(), Blocks.FARMLAND);
    var grown = Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7);
    SchematicBlock wheat = schematic(grown);
    wheat.placeInWorld(context, abs.getX(), abs.getY(), abs.getZ(), new LinkedList<>());
    check(helper, helper.getLevel().getBlockState(abs).getValue(net.minecraft.world.level.block.CropBlock.AGE) == 0, "Wheat must be planted young");
    check(helper, wheat.isAlreadyBuilt(context, abs.getX(), abs.getY(), abs.getZ()), "Young wheat counts as the recorded wheat");
    helper.setBlock(pos.below(), Blocks.STONE);
    var lit = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
    helper.setBlock(pos, Blocks.FURNACE.defaultBlockState().setValue(lit, true));
    check(helper, schematic(Blocks.FURNACE.defaultBlockState()).isAlreadyBuilt(context, abs.getX(), abs.getY(), abs.getZ()), "A burning furnace is still the furnace");
    check(helper, !wheat.isAlreadyBuilt(context, abs.getX(), abs.getY(), abs.getZ()), "A furnace is no wheat");
    helper.setBlock(pos, Blocks.REDSTONE_WIRE.defaultBlockState().setValue(net.minecraft.world.level.block.RedStoneWireBlock.POWER, 9));
    check(helper, schematic(Blocks.REDSTONE_WIRE.defaultBlockState()).isAlreadyBuilt(context, abs.getX(), abs.getY(), abs.getZ()), "Powered redstone is still redstone");
    helper.succeed();
  }

  /** A jukebox is a container in 1.20: its record must be asked for once. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void jukeboxSchematicAsksForOneRecord(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 1, 1);
    BlockPos abs = helper.absolutePos(pos);
    helper.setBlock(pos, Blocks.JUKEBOX);
    TestBlocks.be(helper, pos, net.minecraft.world.level.block.entity.JukeboxBlockEntity.class).setItem(0, new ItemStack(Items.MUSIC_DISC_CAT));
    BptContext context = context(helper, abs);
    SchematicBlock jukebox = schematic(helper.getLevel().getBlockState(abs));
    jukebox.initializeFromObjectAt(context, abs.getX(), abs.getY(), abs.getZ());
    jukebox.storeRequirements(context, abs.getX(), abs.getY(), abs.getZ());
    LinkedList<ItemStack> requirements = new LinkedList<>();
    jukebox.getRequirementsForPlacement(context, requirements);
    long records = requirements.stream().filter(s -> s.is(Items.MUSIC_DISC_CAT)).count();
    check(helper, records == 1, "One record is needed, got " + requirements);
    helper.succeed();
  }

  /** An item frame: its cost survives the file, a copy is built next to the original, and it is not built twice. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void itemFrameSchematicIsBuiltOnce(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 1, 1);
    BlockPos abs = helper.absolutePos(pos);
    helper.setBlock(pos.north(), Blocks.STONE);
    var level = helper.getLevel();
    var frame = new net.minecraft.world.entity.decoration.ItemFrame(level, abs, Direction.SOUTH);
    frame.setItem(new ItemStack(Items.CLOCK));
    level.addFreshEntity(frame);
    MappingRegistry writer = new MappingRegistry();
    BptContext context = new BptContext(level, new Box(abs, abs), writer);
    var recorded = SchematicRegistry.INSTANCE.createSchematicEntity(net.minecraft.world.entity.EntityType.ITEM_FRAME);
    check(helper, recorded != null, "Item frames have a schematic");
    recorded.readFromWorld(context, frame);
    check(helper, recorded.isAlreadyBuilt(context), "The recorded frame is there");
    net.minecraft.nbt.CompoundTag data = new net.minecraft.nbt.CompoundTag();
    recorded.writeSchematicToNBT(data, writer);
    var restored = SchematicRegistry.INSTANCE.createSchematicEntity(net.minecraft.world.entity.EntityType.ITEM_FRAME);
    restored.readSchematicFromNBT(data, writer);
    LinkedList<ItemStack> requirements = new LinkedList<>();
    restored.getRequirementsForPlacement(context, requirements);
    check(helper, requirements.size() == 2 && requirements.get(0).is(Items.ITEM_FRAME) && requirements.get(1).is(Items.CLOCK),
      "The frame and its clock must be asked for after loading, got " + requirements);
    // The next place to the south, on its own stone, while the original frame still hangs.
    helper.setBlock(pos.above().north(), Blocks.STONE);
    restored.entityNBT.putInt("TileY", abs.getY() + 1);
    check(helper, !restored.isAlreadyBuilt(context), "Nothing hangs one block higher yet");
    restored.writeToWorld(context);
    helper.runAfterDelay(2, () -> {
      check(helper, restored.isAlreadyBuilt(context), "The copy must appear although the original frame exists");
      int before = restored.entityNBT.getByte("Facing");
      restored.rotateLeft(context);
      check(helper, before == Direction.SOUTH.get3DDataValue() && restored.entityNBT.getByte("Facing") == Direction.WEST.get3DDataValue(),
        "Turning the blueprint turns the frame from south to west, got " + restored.entityNBT.getByte("Facing"));
      level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class, new net.minecraft.world.phys.AABB(abs).inflate(1.5))
        .forEach(net.minecraft.world.entity.Entity::discard);
      helper.succeed();
    });
  }
}
