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
import com.peco2282.bcreborn.api.blueprints.MappingRegistry;
import com.peco2282.bcreborn.api.lists.ListMatchHandler;
import com.peco2282.bcreborn.common.blueprint.BptContext;
import com.peco2282.bcreborn.common.blueprint.SchematicRegistry;
import com.peco2282.bcreborn.common.builder.BuildingSlotBlock;
import com.peco2282.bcreborn.common.builder.BuildingSlotEntity;
import com.peco2282.bcreborn.core.list.ListHandlerNew;
import com.peco2282.bcreborn.core.list.ListMatchHandlerOreDictionary;
import com.peco2282.bcreborn.common.Box;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The classes ROADMAP 8-3 item 12 re-checked against the original. */
@GameTestHolder(BCRebornTransport.MODID)
public class RecheckGameTests {
  private static final BlockPos POS = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  /** Original BlockTank.getLightValue(): a tank of lava glows. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void tankGlowsWithLava(GameTestHelper helper) {
    helper.setBlock(POS, com.peco2282.bcreborn.factory.FactoryBlocks.TANK.get());
    var tank = TestBlocks.be(helper, POS, com.peco2282.bcreborn.factory.block.entity.TankBlockEntity.class);
    tank.tank.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 1000),
      net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
    helper.succeedWhen(() -> helper.assertTrue(helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(POS)) >= 14,
      "A lava tank must light its block, light " + helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(POS))));
  }

  /** Original ListMatchHandlerOreDictionary: TYPE matches the same kind of item, MATERIAL the same material. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void listMatchesTypeAndMaterial(GameTestHelper helper) {
    var handler = new ListMatchHandlerOreDictionary();
    ItemStack iron = new ItemStack(Items.IRON_INGOT);
    check(helper, handler.matches(ListMatchHandler.Type.TYPE, iron, new ItemStack(Items.GOLD_INGOT), false), "Ingots are one type");
    check(helper, !handler.matches(ListMatchHandler.Type.TYPE, iron, new ItemStack(Items.IRON_NUGGET), false), "A nugget is not an ingot");
    check(helper, handler.matches(ListMatchHandler.Type.MATERIAL, iron, new ItemStack(Items.IRON_NUGGET), false), "Iron nuggets are iron");
    check(helper, !handler.matches(ListMatchHandler.Type.MATERIAL, iron, new ItemStack(Items.GOLD_INGOT), false), "Gold is not iron");
    ItemStack log = new ItemStack(Items.OAK_LOG);
    check(helper, handler.matches(ListMatchHandler.Type.TYPE, log, new ItemStack(Items.BIRCH_LOG), false), "Logs are one type (original logWood)");
    check(helper, !handler.matches(ListMatchHandler.Type.TYPE, log, new ItemStack(Items.OAK_PLANKS), false), "Planks are not logs");
    check(helper, handler.matches(ListMatchHandler.Type.MATERIAL, log, new ItemStack(Items.BIRCH_PLANKS), false), "Planks and logs are wood");
    helper.succeed();
  }

  /** Original ListMatchHandlerTools / Armor: a list by type knows pickaxes and helmets, not all tools or all armour. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void listKnowsToolAndArmourTypes(GameTestHelper helper) {
    ListHandlerNew.Line line = new ListHandlerNew.Line();
    line.toggleOption(1);
    line.setStack(0, new ItemStack(Items.IRON_PICKAXE));
    for (boolean precise : new boolean[]{false, true}) {
      line.precise = precise;
      check(helper, line.matches(new ItemStack(Items.DIAMOND_PICKAXE)), "A diamond pickaxe is a pickaxe, precise " + precise);
      check(helper, !line.matches(new ItemStack(Items.IRON_SHOVEL)), "A shovel is no pickaxe, precise " + precise);
    }
    line.setStack(0, new ItemStack(Items.IRON_HELMET));
    check(helper, line.matches(new ItemStack(Items.LEATHER_HELMET)) && line.matches(new ItemStack(Items.CARVED_PUMPKIN)), "Everything worn on the head is one type");
    check(helper, !line.matches(new ItemStack(Items.IRON_BOOTS)), "Boots are no helmet");
    helper.succeed();
  }

  /** Original BuildingSlotBlock NBT: a flying building item keeps its schematic and consumed stacks through a save. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void buildingSlotKeepsItsSchematicThroughASave(GameTestHelper helper) {
    MappingRegistry registry = new MappingRegistry();
    BuildingSlotBlock slot = new BuildingSlotBlock();
    slot.schematic = SchematicRegistry.INSTANCE.createSchematicBlock(Blocks.STONE_BRICKS.defaultBlockState());
    ((com.peco2282.bcreborn.api.blueprints.SchematicBlock) slot.schematic).state = Blocks.STONE_BRICKS.defaultBlockState();
    slot.addStackConsumed(new ItemStack(Items.STONE_BRICKS));
    CompoundTag nbt = new CompoundTag();
    slot.writeToNBT(nbt, registry);
    BuildingSlotBlock loaded = new BuildingSlotBlock();
    try {
      loaded.readFromNBT(nbt, registry);
    } catch (Exception e) {
      helper.fail("Reading the slot failed: " + e);
    }
    check(helper, loaded.schematic instanceof com.peco2282.bcreborn.api.blueprints.SchematicBlock block
      && block.state.is(Blocks.STONE_BRICKS), "The schematic must come back, got " + loaded.schematic);
    check(helper, loaded.stackConsumed != null && loaded.stackConsumed.size() == 1 && loaded.stackConsumed.get(0).is(Items.STONE_BRICKS),
      "The consumed stacks must come back");
    helper.succeed();
  }

  /** Original BuildingSlotEntity: a blueprint entity is spawned where it was (it was a stub that built nothing). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void buildingSlotSpawnsTheEntity(GameTestHelper helper) {
    ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, POS);
    var schematic = new com.peco2282.bcreborn.api.blueprints.SchematicEntity();
    schematic.entity = EntityType.ARMOR_STAND;
    stand.saveAsPassenger(schematic.entityNBT);
    schematic.entityNBT.remove("UUID");
    stand.discard();
    BuildingSlotEntity slot = new BuildingSlotEntity();
    slot.schematic = schematic;
    BlockPos abs = helper.absolutePos(POS);
    check(helper, slot.getDestination().x == stand.getX(), "The destination is the entity's position");
    slot.writeToWorld(new BptContext(helper.getLevel(), new Box(abs, abs), new MappingRegistry()));
    check(helper, !helper.getLevel().getEntitiesOfClass(ArmorStand.class, new net.minecraft.world.phys.AABB(abs).inflate(1), e -> e.isAlive()).isEmpty(),
      "The armor stand must be spawned");
    helper.getLevel().getEntitiesOfClass(ArmorStand.class, new net.minecraft.world.phys.AABB(abs).inflate(1)).forEach(ArmorStand::discard);
    helper.succeed();
  }
}
