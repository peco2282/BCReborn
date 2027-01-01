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

/** Classes that were much shorter than the original ones and were re-checked against them. */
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

  /** Blocks sound like the material they are made of (the original uses stone for nearly all). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void blocksSoundLikeTheirMaterial(GameTestHelper helper) {
    var sounds = new java.util.LinkedHashMap<String, net.minecraft.world.level.block.SoundType>();
    sounds.put("bcreborntransport:pipe_wood_item", net.minecraft.world.level.block.SoundType.WOOD);
    sounds.put("bcreborntransport:pipe_clay_fluid", net.minecraft.world.level.block.SoundType.GRAVEL);
    sounds.put("bcreborntransport:pipe_stone_energy", net.minecraft.world.level.block.SoundType.STONE);
    sounds.put("bcreborntransport:pipe_gold_item", net.minecraft.world.level.block.SoundType.METAL);
    sounds.put("bcrebornbuilders:builder", net.minecraft.world.level.block.SoundType.METAL);
    sounds.put("bcrebornbuilders:quarry", net.minecraft.world.level.block.SoundType.ANVIL);
    sounds.put("bcrebornfactory:tank", net.minecraft.world.level.block.SoundType.GLASS);
    sounds.put("bcreborncore:wood_engine", net.minecraft.world.level.block.SoundType.WOOD);
    sounds.put("bcrebornenergy:stone_engine", net.minecraft.world.level.block.SoundType.STONE);
    sounds.put("bcrebornenergy:iron_engine", net.minecraft.world.level.block.SoundType.METAL);
    sounds.forEach((id, sound) -> {
      var block = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(id));
      check(helper, block != null && block != net.minecraft.world.level.block.Blocks.AIR, "No block " + id);
      check(helper, block.defaultBlockState().getSoundType() == sound, "Wrong sound of " + id);
    });
    helper.succeed();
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

  /**
   * Original PipeTransportItems.canPipeConnect(): an item pipe joins every IInventory. These machines had no item
   * capability, so no pipe or wooden pipe reached them.
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void itemPipesJoinEveryMachineWithSlots(GameTestHelper helper) {
    var machines = java.util.List.of(com.peco2282.bcreborn.factory.FactoryBlocks.AUTO_WORKBENCH.get(),
      com.peco2282.bcreborn.robotics.RoboticsBlocks.REQUESTER.get(), com.peco2282.bcreborn.robotics.RoboticsBlocks.ZONE_PLAN.get(),
      com.peco2282.bcreborn.builders.BuildersBlock.ARCHITECT.get(), com.peco2282.bcreborn.builders.BuildersBlock.BLUEPRINT_LIBRARY.get(),
      com.peco2282.bcreborn.builders.BuildersBlock.BUILDER.get(), com.peco2282.bcreborn.builders.BuildersBlock.FILLER.get());
    var pipe = com.peco2282.bcreborn.transport.TransportBlocks.get(com.peco2282.bcreborn.transport.pipe.PipeType.ITEM,
      com.peco2282.bcreborn.transport.pipe.PipeMaterial.STONE).get();
    for (var machine : machines) {
      helper.setBlock(POS, machine);
      var state = net.minecraft.world.level.block.Block.updateFromNeighbourShapes(pipe.defaultBlockState(), helper.getLevel(),
        helper.absolutePos(POS.above()));
      helper.setBlock(POS.above(), state);
      check(helper, com.peco2282.bcreborn.transport.block.PipeBlock.isConnected(helper.getBlockState(POS.above()),
        net.minecraft.core.Direction.DOWN), "An item pipe must join " + machine);
      helper.setBlock(POS.above(), Blocks.AIR);
      helper.setBlock(POS, Blocks.AIR);
    }
    helper.succeed();
  }

  /** Original TileRequester / TileAutoWorkbench: what a pipe may put in and take out follows the slots' own rules. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void pipesFillTheRequester(GameTestHelper helper) {
    helper.setBlock(POS, com.peco2282.bcreborn.robotics.RoboticsBlocks.REQUESTER.get());
    var requester = TestBlocks.be(helper, POS, com.peco2282.bcreborn.robotics.block.entity.RequesterBlockEntity.class);
    requester.setRequest(3, new ItemStack(Items.COBBLESTONE, 16));
    var pipe = com.peco2282.bcreborn.transport.TransportBlocks.get(com.peco2282.bcreborn.transport.pipe.PipeType.ITEM,
      com.peco2282.bcreborn.transport.pipe.PipeMaterial.STONE).get();
    helper.setBlock(POS.above(), net.minecraft.world.level.block.Block.updateFromNeighbourShapes(pipe.defaultBlockState(),
      helper.getLevel(), helper.absolutePos(POS.above())));
    TestBlocks.be(helper, POS.above(), com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity.class)
      .injectItemWithSpeed(new ItemStack(Items.COBBLESTONE, 5), net.minecraft.core.Direction.UP, 0.05F, null);
    helper.succeedWhen(() -> helper.assertTrue(requester.getItem(3).is(Items.COBBLESTONE) && requester.getItem(3).getCount() == 5,
      "The pipe must fill the requested slot, got " + requester.getItem(3)));
  }

  /** Original TileAutoWorkbench.canExtractItem(): only the result can be taken out, from every side. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void pipesTakeOnlyTheResultOfTheWorkbench(GameTestHelper helper) {
    helper.setBlock(POS, com.peco2282.bcreborn.factory.FactoryBlocks.AUTO_WORKBENCH.get());
    var bench = TestBlocks.be(helper, POS, com.peco2282.bcreborn.factory.block.entity.AutoWorkbenchBlockEntity.class);
    int result = com.peco2282.bcreborn.factory.block.entity.AutoWorkbenchBlockEntity.SLOT_RESULT;
    bench.setItem(0, new ItemStack(Items.OAK_LOG, 2));
    bench.setItem(result, new ItemStack(Items.OAK_PLANKS, 4));
    for (var side : net.minecraft.core.Direction.values()) {
      var items = bench.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, side).resolve().orElse(null);
      check(helper, items != null, "The workbench offers its slots at " + side);
      int planks = 0;
      for (int slot = 0; slot < items.getSlots(); slot++) {
        ItemStack taken = items.extractItem(slot, 64, true);
        check(helper, taken.isEmpty() || taken.is(Items.OAK_PLANKS), "Materials stay in, got " + taken);
        planks += taken.getCount();
      }
      check(helper, planks == 4, "The result can be taken at " + side + ", got " + planks);
    }
    helper.succeed();
  }

  /** Original BlockGenericPipe.getPickBlock(): aiming at a pluggable picks it, aiming at the pipe picks the pipe. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void pickBlockTakesThePluggable(GameTestHelper helper) {
    var pipe = itemPipe(helper);
    pipe.setPipePluggable(net.minecraft.core.Direction.NORTH,
      new com.peco2282.bcreborn.transport.pipe.pluggable.FacadePluggable(Blocks.STONE_BRICKS.defaultBlockState()));
    BlockPos abs = helper.absolutePos(POS);
    var player = helper.makeMockPlayer();
    // The outer edge of the facade is nearer to the west side of the block than to its north side.
    var edge = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atLowerCornerOf(abs).add(0, 0.1, 0.1),
      net.minecraft.core.Direction.WEST, abs, false);
    var state = helper.getBlockState(POS);
    ItemStack picked = state.getCloneItemStack(edge, helper.getLevel(), abs, player);
    check(helper, picked.is(com.peco2282.bcreborn.transport.TransportItems.FACADE.get()), "The facade must be picked, got " + picked);
    var core = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atLowerCornerOf(abs).add(0.5, 0.75, 0.5),
      net.minecraft.core.Direction.UP, abs, false);
    picked = state.getCloneItemStack(core, helper.getLevel(), abs, player);
    check(helper, picked.is(state.getBlock().asItem()), "The pipe must be picked, got " + picked);
    helper.succeed();
  }

  /** Original addCollisionBoxesToList(): facades block the way, gates and plugs do not; only facades are solid sides. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void onlyVisibleFacadesBlockTheWay(GameTestHelper helper) {
    var pipe = itemPipe(helper);
    BlockPos abs = helper.absolutePos(POS);
    var level = helper.getLevel();
    var north = net.minecraft.core.Direction.NORTH;
    pipe.setPipePluggable(north, new com.peco2282.bcreborn.transport.pipe.pluggable.PlugPluggable());
    var state = helper.getBlockState(POS);
    check(helper, state.getCollisionShape(level, abs).bounds().minZ == 0.25, "A plug does not block the way");
    check(helper, state.getShape(level, abs).bounds().minZ == 0.125, "A plug can be clicked");
    check(helper, !state.isFaceSturdy(level, abs, north), "A plug holds nothing");
    pipe.setPipePluggable(north, new com.peco2282.bcreborn.transport.pipe.pluggable.FacadePluggable(Blocks.STONE_BRICKS.defaultBlockState()));
    check(helper, state.getCollisionShape(level, abs).bounds().minZ == 0, "A facade blocks the way");
    check(helper, state.isFaceSturdy(level, abs, north), "A facade is a solid side");
    pipe.setPipePluggable(north, new com.peco2282.bcreborn.transport.pipe.pluggable.FacadePluggable(Blocks.STONE_BRICKS.defaultBlockState(), true));
    check(helper, !state.isFaceSturdy(level, abs, north), "A hollow facade is no solid side");
    helper.succeed();
  }

  /** Original: wires and pluggables come from the drops of the pipe, which creative mode does not ask for. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void creativeModeDropsNothingFromPipes(GameTestHelper helper) {
    var pipe = itemPipe(helper);
    pipe.setPipePluggable(net.minecraft.core.Direction.NORTH, new com.peco2282.bcreborn.transport.pipe.pluggable.PlugPluggable());
    pipe.addWire(com.peco2282.bcreborn.api.transport.PipeWire.RED);
    BlockPos abs = helper.absolutePos(POS);
    var player = helper.makeMockPlayer();
    player.getAbilities().instabuild = true;
    var state = helper.getBlockState(POS);
    check(helper, player.isCreative(), "The player is in creative mode");
    state.onDestroyedByPlayer(helper.getLevel(), abs, player, false, helper.getLevel().getFluidState(abs));
    check(helper, helper.getBlockState(POS).isAir(), "The pipe is gone");
    check(helper, drops(helper).isEmpty(), "Nothing drops in creative mode, got " + drops(helper));
    helper.succeed();
  }

  /** Original dropBlockAsItemWithChance(): a pipe ignores the chance, so an explosion never destroys it. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void explosionsAlwaysLeaveThePipe(GameTestHelper helper) {
    var pipe = itemPipe(helper);
    BlockPos abs = helper.absolutePos(POS);
    var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(helper.getLevel())
      .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, abs.getCenter())
      .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, ItemStack.EMPTY)
      .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY, pipe)
      .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.EXPLOSION_RADIUS, 1000.0F);
    for (int i = 0; i < 20; i++) {
      check(helper, helper.getBlockState(POS).getDrops(params).size() == 1, "The pipe must drop");
    }
    helper.succeed();
  }

  private static com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity itemPipe(GameTestHelper helper) {
    helper.setBlock(POS, com.peco2282.bcreborn.transport.TransportBlocks.get(com.peco2282.bcreborn.transport.pipe.PipeType.ITEM,
      com.peco2282.bcreborn.transport.pipe.PipeMaterial.STONE).get());
    return TestBlocks.be(helper, POS, com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity.class);
  }

  private static java.util.List<net.minecraft.world.entity.item.ItemEntity> drops(GameTestHelper helper) {
    return helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
      new net.minecraft.world.phys.AABB(helper.absolutePos(POS)).inflate(1), e -> e.isAlive());
  }

  /** Original ItemFacade: "Facade: Stone Bricks (Hollow)", and the default state is the first line of a phased one. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void facadesAreNamedLikeTheOriginal(GameTestHelper helper) {
    var item = (com.peco2282.bcreborn.transport.item.FacadeItem) com.peco2282.bcreborn.transport.TransportItems.FACADE.get();
    var bricks = Blocks.STONE_BRICKS.defaultBlockState();
    ItemStack hollow = new ItemStack(item);
    item.setFacadeStates(hollow, new com.peco2282.bcreborn.transport.item.FacadeItem.FacadeState[]{
      new com.peco2282.bcreborn.transport.item.FacadeItem.FacadeState(bricks, null, true)});
    check(helper, "Facade: Stone Bricks (Hollow)".equals(hollow.getHoverName().getString()), "Got " + hollow.getHoverName().getString());
    ItemStack phased = new ItemStack(item);
    item.setFacadeStates(phased, new com.peco2282.bcreborn.transport.item.FacadeItem.FacadeState[]{
      new com.peco2282.bcreborn.transport.item.FacadeItem.FacadeState(Blocks.GLASS.defaultBlockState(), com.peco2282.bcreborn.api.transport.PipeWire.RED, false),
      new com.peco2282.bcreborn.transport.item.FacadeItem.FacadeState(bricks, null, false)});
    var lines = new java.util.ArrayList<net.minecraft.network.chat.Component>(java.util.List.of(phased.getHoverName()));
    item.appendHoverText(phased, helper.getLevel(), lines, net.minecraft.world.item.TooltipFlag.NORMAL);
    check(helper, lines.size() == 3 && lines.get(1).getString().equals("Default: Stone Bricks")
      && lines.get(2).getString().equals("Red: Glass"), "Got " + lines);
    helper.succeed();
  }
}
