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
}
