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
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import com.peco2282.bcreborn.transport.pipe.extraction.StandardItemExtractionModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Wooden pipe family extraction as in the original PipeItemsWood / PipeItemsEmerald: the stored energy pays 10 RF per
 * item, a pull empties the battery, and the Emerald round robin takes one item of each filter in turn.
 */
@GameTestHolder(BCRebornTransport.MODID)
public class WoodExtractionGameTests {
  private static final BlockPos CHEST = new BlockPos(0, 1, 1);
  private static final BlockPos PIPE = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  private static ChestBlockEntity chest(GameTestHelper helper, ItemStack... stacks) {
    helper.setBlock(CHEST, Blocks.CHEST.defaultBlockState());
    ChestBlockEntity chest = TestBlocks.be(helper, CHEST, ChestBlockEntity.class);
    for (int i = 0; i < stacks.length; i++) chest.setItem(i, stacks[i]);
    return chest;
  }

  private static PipeBlockEntity pipe(GameTestHelper helper, PipeMaterial material) {
    helper.setBlock(PIPE, TransportBlocks.get(PipeType.ITEM, material).get().defaultBlockState());
    helper.setBlock(PIPE.east(), TransportBlocks.get(PipeType.ITEM, PipeMaterial.COBBLESTONE).get().defaultBlockState());
    PipeBlockEntity pipe = TestBlocks.be(helper, PIPE, PipeBlockEntity.class);
    check(helper, pipe.getExtractionSide() == Direction.WEST, "The pipe must extract from the chest, got " + pipe.getExtractionSide());
    return pipe;
  }

  private static int count(ChestBlockEntity chest, int slot) {
    return chest.getItem(slot).getCount();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void woodPipeTakesWhatItsEnergyPaysFor(GameTestHelper helper) {
    ChestBlockEntity chest = chest(helper, new ItemStack(Items.COBBLESTONE, 64));
    PipeBlockEntity pipe = pipe(helper, PipeMaterial.WOOD);
    check(helper, TestBlocks.req(pipe.getBattery()).getMaxEnergyStored() == 2560 && TestBlocks.req(pipe.getBattery()).receiveEnergy(1000, true) == 80,
      "The wooden pipe battery holds 2560 RF and takes 80 RF/t");
    pipe.getBattery().setEnergy(55);
    helper.succeedWhen(() -> {
      helper.assertTrue(count(chest, 0) < 64, "The pipe must pull once 16 ticks have passed");
      helper.assertTrue(count(chest, 0) == 59, "55 RF pay for 5 items, took " + (64 - count(chest, 0)));
      helper.assertTrue(pipe.getExtractionEnergy() == 0, "A pull empties the battery, left " + pipe.getExtractionEnergy());
    });
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void woodPipePullsEarlyWhenTheStackIsPaidFor(GameTestHelper helper) {
    ChestBlockEntity chest = chest(helper, new ItemStack(Items.COBBLESTONE, 3));
    PipeBlockEntity pipe = pipe(helper, PipeMaterial.WOOD);
    pipe.resetTicksSincePull();
    TestBlocks.req(pipe.getBattery()).setEnergy(30);
    helper.onEachTick(() -> {
      if (!chest.getItem(0).isEmpty()) {
        check(helper, pipe.getTicksSincePull() < StandardItemExtractionModule.MAX_PULL_TICKS,
          "30 RF pay for the whole stack of 3, so the pull must come before 16 ticks");
      }
    });
    helper.succeedWhen(() -> helper.assertTrue(chest.getItem(0).isEmpty(), "The whole stack of 3 must be taken at once"));
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void woodPipeWithoutEnergyTakesNothing(GameTestHelper helper) {
    ChestBlockEntity chest = chest(helper, new ItemStack(Items.COBBLESTONE, 64));
    pipe(helper, PipeMaterial.WOOD);
    helper.runAfterDelay(40, () -> {
      check(helper, count(chest, 0) == 64, "A wooden pipe without power must not extract");
      helper.succeed();
    });
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void emeraldRoundRobinTakesOneOfEachFilter(GameTestHelper helper) {
    ChestBlockEntity chest = chest(helper, new ItemStack(Items.COBBLESTONE, 16), new ItemStack(Items.DIRT, 16));
    PipeBlockEntity pipe = pipe(helper, PipeMaterial.EMERALD);
    pipe.getEmeraldFilters().setItem(0, new ItemStack(Items.COBBLESTONE));
    pipe.getEmeraldFilters().setItem(1, new ItemStack(Items.DIRT));
    pipe.setExtractFilterMode(PipeBlockEntity.ExtractFilterMode.ROUND_ROBIN);
    helper.onEachTick(() -> {
      TestBlocks.req(pipe.getBattery()).setEnergy(2560);
      int cobble = 16 - count(chest, 0);
      int dirt = 16 - count(chest, 1);
      check(helper, Math.abs(cobble - dirt) <= 1, "Round robin alternates one item at a time, took " + cobble + " cobblestone and " + dirt + " dirt");
    });
    helper.succeedWhen(() -> {
      helper.assertTrue(count(chest, 0) <= 14 && count(chest, 1) <= 14, "Both filters must be served");
    });
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void emeraldWhiteListTakesOnlyFilteredStacks(GameTestHelper helper) {
    ChestBlockEntity chest = chest(helper, new ItemStack(Items.DIRT, 16), new ItemStack(Items.COBBLESTONE, 16));
    PipeBlockEntity pipe = pipe(helper, PipeMaterial.EMERALD);
    pipe.getEmeraldFilters().setItem(0, new ItemStack(Items.COBBLESTONE));
    pipe.setExtractFilterMode(PipeBlockEntity.ExtractFilterMode.WHITE_LIST);
    TestBlocks.req(pipe.getBattery()).setEnergy(2560);
    helper.onEachTick(() -> check(helper, count(chest, 0) == 16, "Dirt is not in the white list"));
    helper.succeedWhen(() -> helper.assertTrue(chest.getItem(1).isEmpty(),
      "2560 RF pay for the whole cobblestone stack, left " + chest.getItem(1)));
  }

  private static net.minecraftforge.common.util.FakePlayer player(GameTestHelper helper) {
    return net.minecraftforge.common.util.FakePlayerFactory.get(helper.getLevel(),
      new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "WoodTest"));
  }

  private static void use(GameTestHelper helper, PipeBlockEntity pipe, boolean wrench) {
    var player = player(helper);
    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
      wrench ? new ItemStack(com.peco2282.bcreborn.core.CoreItems.WRENCH.get()) : ItemStack.EMPTY);
    var hit = new net.minecraft.world.phys.BlockHitResult(pipe.getBlockPos().getCenter(), Direction.UP, pipe.getBlockPos(), false);
    var state = pipe.getBlockState();
    state.use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void woodPipeTurnsOnlyWithTheWrench(GameTestHelper helper) {
    chest(helper);
    PipeBlockEntity pipe = pipe(helper, PipeMaterial.WOOD);
    helper.setBlock(PIPE.east(), Blocks.AIR);
    helper.setBlock(PIPE.north(), Blocks.CHEST);
    check(helper, pipe.getExtractionSide() == Direction.WEST, "Another chest must not take the side over, got " + pipe.getExtractionSide());
    use(helper, pipe, false);
    check(helper, pipe.getExtractionSide() == Direction.WEST, "A bare hand must not turn the pipe");
    use(helper, pipe, true);
    check(helper, pipe.getExtractionSide() == Direction.NORTH, "The wrench turns to the next inventory, skipping empty sides, got " + pipe.getExtractionSide());
    use(helper, pipe, true);
    check(helper, pipe.getExtractionSide() == Direction.WEST, "And back to the first one, got " + pipe.getExtractionSide());
    check(helper, helper.getBlockState(PIPE).getValue(com.peco2282.bcreborn.transport.block.PipeBlock.EXTRACTION_SIDE) == Direction.WEST.get3DDataValue(),
      "The block state shows the side");
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void woodPipeMovesOnWhenItsInventoryGoes(GameTestHelper helper) {
    chest(helper);
    PipeBlockEntity pipe = pipe(helper, PipeMaterial.WOOD);
    helper.setBlock(PIPE.north(), Blocks.CHEST);
    helper.setBlock(CHEST, Blocks.AIR);
    check(helper, pipe.getExtractionSide() == Direction.NORTH, "Without its chest the pipe must face the other one, got " + pipe.getExtractionSide());
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void woodenFluidPipeFacesATank(GameTestHelper helper) {
    helper.setBlock(PIPE.north(), com.peco2282.bcreborn.factory.FactoryBlocks.TANK.get());
    helper.setBlock(PIPE, TransportBlocks.get(PipeType.FLUID, PipeMaterial.WOOD).get());
    PipeBlockEntity pipe = TestBlocks.be(helper, PIPE, PipeBlockEntity.class);
    check(helper, pipe.getExtractionSide() == Direction.NORTH, "A wooden fluid pipe must face the tank, got " + pipe.getExtractionSide());
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void emeraldButtonsSetTheModeAndFiltersStay(GameTestHelper helper) {
    chest(helper);
    PipeBlockEntity pipe = pipe(helper, PipeMaterial.EMERALD);
    pipe.getEmeraldFilters().setItem(0, new ItemStack(Items.COBBLESTONE));
    var menu = new com.peco2282.bcreborn.transport.menu.EmeraldPipeMenu(1, player(helper).getInventory(), pipe);
    check(helper, menu.clickMenuButton(player(helper), PipeBlockEntity.ExtractFilterMode.ROUND_ROBIN.ordinal())
      && pipe.getExtractFilterMode() == PipeBlockEntity.ExtractFilterMode.ROUND_ROBIN, "The round robin button sets the mode");
    check(helper, menu.getMode() == PipeBlockEntity.ExtractFilterMode.ROUND_ROBIN, "The menu shows the mode");
    helper.setBlock(PIPE.north(), Blocks.CHEST);
    use(helper, pipe, true);
    check(helper, pipe.getExtractionSide() == Direction.NORTH && pipe.getExtractFilterMode() == PipeBlockEntity.ExtractFilterMode.ROUND_ROBIN,
      "The wrench turns the side, not the mode");
    check(helper, pipe.getEmeraldFilters().getItem(0).is(Items.COBBLESTONE), "The filters stay when the side turns");
    helper.succeed();
  }

  /** Original PipeItemsWood has no connection rule: like any item pipe it joins every adjacent inventory. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void woodPipeJoinsEveryAdjacentInventory(GameTestHelper helper) {
    chest(helper, new ItemStack(Items.COBBLESTONE, 64));
    helper.setBlock(PIPE.east(), Blocks.CHEST.defaultBlockState());
    helper.setBlock(PIPE.above(), Blocks.CHEST.defaultBlockState());
    helper.setBlock(PIPE, TransportBlocks.get(PipeType.ITEM, PipeMaterial.WOOD).get().defaultBlockState());
    helper.succeedWhen(() -> {
      var state = helper.getBlockState(PIPE);
      helper.assertTrue(state.getValue(com.peco2282.bcreborn.transport.block.PipeBlock.PROPERTY_MAP.get(Direction.WEST)), "joins the chest it extracts from");
      helper.assertTrue(state.getValue(com.peco2282.bcreborn.transport.block.PipeBlock.PROPERTY_MAP.get(Direction.EAST)), "also joins the chest on the other side");
      helper.assertTrue(state.getValue(com.peco2282.bcreborn.transport.block.PipeBlock.PROPERTY_MAP.get(Direction.UP)), "also joins the chest above");
    });
  }

  /** Original PipeConnectionBans: wood-family fluid pipes stay apart from each other, but join other fluid pipes and tanks. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void woodFluidPipesDoNotJoinEachOther(GameTestHelper helper) {
    helper.setBlock(PIPE, TransportBlocks.get(PipeType.FLUID, PipeMaterial.WOOD).get().defaultBlockState());
    helper.setBlock(PIPE.east(), TransportBlocks.get(PipeType.FLUID, PipeMaterial.WOOD).get().defaultBlockState());
    helper.setBlock(PIPE.west(), TransportBlocks.get(PipeType.FLUID, PipeMaterial.EMERALD).get().defaultBlockState());
    helper.setBlock(PIPE.above(), TransportBlocks.get(PipeType.FLUID, PipeMaterial.COBBLESTONE).get().defaultBlockState());
    helper.setBlock(PIPE.north(), com.peco2282.bcreborn.factory.FactoryBlocks.TANK.get().defaultBlockState());
    helper.succeedWhen(() -> {
      var state = helper.getBlockState(PIPE);
      var props = com.peco2282.bcreborn.transport.block.PipeBlock.PROPERTY_MAP;
      helper.assertTrue(!state.getValue(props.get(Direction.EAST)), "a Wood fluid pipe must not join another Wood fluid pipe");
      helper.assertTrue(!state.getValue(props.get(Direction.WEST)), "a Wood fluid pipe must not join an Emerald fluid pipe");
      helper.assertTrue(state.getValue(props.get(Direction.UP)), "a Wood fluid pipe joins a Cobblestone fluid pipe");
      helper.assertTrue(state.getValue(props.get(Direction.NORTH)), "a Wood fluid pipe joins a tank");
    });
  }

  private static boolean joins(GameTestHelper helper, PipeType type, PipeMaterial a, PipeMaterial b) {
    helper.setBlock(PIPE, Blocks.AIR.defaultBlockState());
    helper.setBlock(PIPE.east(), Blocks.AIR.defaultBlockState());
    helper.setBlock(PIPE, TransportBlocks.get(type, a).get().defaultBlockState());
    helper.setBlock(PIPE.east(), TransportBlocks.get(type, b).get().defaultBlockState());
    return helper.getBlockState(PIPE).getValue(com.peco2282.bcreborn.transport.block.PipeBlock.PROPERTY_MAP.get(Direction.EAST))
      && helper.getBlockState(PIPE.east()).getValue(com.peco2282.bcreborn.transport.block.PipeBlock.PROPERTY_MAP.get(Direction.WEST));
  }

  /** Original PipeConnectionBans, all of it (the item wood family and the fluid wood / emerald pairs are covered above). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void connectionBansFollowTheOriginal(GameTestHelper helper) {
    helper.succeedWhen(() -> {
      PipeType item = PipeType.ITEM;
      helper.assertTrue(!joins(helper, item, PipeMaterial.STONE, PipeMaterial.QUARTZ), "Stone item pipe must not join Quartz");
      helper.assertTrue(!joins(helper, item, PipeMaterial.QUARTZ, PipeMaterial.COBBLESTONE), "Quartz item pipe must not join Cobblestone");
      helper.assertTrue(!joins(helper, item, PipeMaterial.COBBLESTONE, PipeMaterial.STONE), "Cobblestone item pipe must not join Stone");
      helper.assertTrue(joins(helper, item, PipeMaterial.QUARTZ, PipeMaterial.QUARTZ), "Quartz item pipes join each other");
      helper.assertTrue(joins(helper, item, PipeMaterial.STONE, PipeMaterial.STONE), "Stone item pipes join each other");
      helper.assertTrue(!joins(helper, item, PipeMaterial.OBSIDIAN, PipeMaterial.OBSIDIAN), "Obsidian item pipes must not join each other");
      helper.assertTrue(joins(helper, item, PipeMaterial.OBSIDIAN, PipeMaterial.STRIPES), "Obsidian joins a Stripes pipe in the original");
      PipeType fluid = PipeType.FLUID;
      helper.assertTrue(!joins(helper, fluid, PipeMaterial.QUARTZ, PipeMaterial.STONE), "Quartz fluid pipe must not join Stone");
      helper.assertTrue(!joins(helper, fluid, PipeMaterial.COBBLESTONE, PipeMaterial.QUARTZ), "Cobblestone fluid pipe must not join Quartz");
      helper.assertTrue(joins(helper, fluid, PipeMaterial.QUARTZ, PipeMaterial.QUARTZ), "Quartz fluid pipes join each other");
      PipeType energy = PipeType.ENERGY;
      helper.assertTrue(!joins(helper, energy, PipeMaterial.WOOD, PipeMaterial.WOOD), "Wood power pipes must not join each other");
      helper.assertTrue(!joins(helper, energy, PipeMaterial.EMERALD, PipeMaterial.EMERALD), "Emerald power pipes must not join each other");
      helper.assertTrue(!joins(helper, energy, PipeMaterial.WOOD, PipeMaterial.EMERALD), "Wood and Emerald power pipes must not join");
      helper.assertTrue(joins(helper, energy, PipeMaterial.STONE, PipeMaterial.COBBLESTONE), "Stone and Cobblestone power pipes join (no ban in the original)");
      helper.assertTrue(joins(helper, energy, PipeMaterial.WOOD, PipeMaterial.STONE), "A Wood power pipe joins a Stone one");
    });
  }
}
