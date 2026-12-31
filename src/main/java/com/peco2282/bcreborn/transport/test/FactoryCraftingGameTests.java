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
import com.peco2282.bcreborn.factory.FactoryBlocks;
import com.peco2282.bcreborn.factory.block.entity.AutoWorkbenchBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The original crafting machines of the factory and silicon modules (ROADMAP 8-3 items 6 to 8). */
@GameTestHolder(BCRebornTransport.MODID)
public class FactoryCraftingGameTests {
  private static final BlockPos POS = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  /** Original TileAutoWorkbench: recipes whose ingredients leave a container (milk buckets) are never made. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void autoWorkbenchRefusesContainerIngredients(GameTestHelper helper) {
    helper.setBlock(POS, FactoryBlocks.AUTO_WORKBENCH.get());
    AutoWorkbenchBlockEntity bench = TestBlocks.be(helper, POS, AutoWorkbenchBlockEntity.class);
    ItemStack[] cake = {new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.MILK_BUCKET),
      new ItemStack(Items.SUGAR), new ItemStack(Items.EGG), new ItemStack(Items.SUGAR),
      new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT)};
    for (int i = 0; i < 9; i++) bench.craftMatrix.setItem(i, cake[i]);
    bench.craftMatrix.rebuildCache();
    check(helper, bench.craftMatrix.currentRecipe == null, "A cake needs milk buckets: the workbench must not take the recipe");
    check(helper, !bench.canPlaceItem(0, new ItemStack(Items.MILK_BUCKET)) && bench.canPlaceItem(0, new ItemStack(Items.WHEAT)),
      "Milk buckets may not be put into the workbench");
    for (int i = 0; i < 9; i++) bench.craftMatrix.setItem(i, ItemStack.EMPTY);
    bench.craftMatrix.setItem(0, new ItemStack(Items.OAK_LOG));
    bench.craftMatrix.rebuildCache();
    check(helper, bench.craftMatrix.currentRecipe != null, "Planks from a log are still made");
    helper.succeed();
  }

  /** The workbench keeps its pattern (it was lost before) and crafts from the input slots. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 600)
  public void autoWorkbenchCraftsFromItsPattern(GameTestHelper helper) {
    helper.setBlock(POS, FactoryBlocks.AUTO_WORKBENCH.get());
    AutoWorkbenchBlockEntity bench = TestBlocks.be(helper, POS, AutoWorkbenchBlockEntity.class);
    bench.craftMatrix.setItem(0, new ItemStack(Items.OAK_LOG));
    bench.setItem(0, new ItemStack(Items.OAK_LOG, 2));
    bench.load(bench.saveWithFullMetadata());
    check(helper, bench.craftMatrix.getItem(0).is(Items.OAK_LOG), "The pattern must survive a reload");
    helper.succeedWhen(() -> helper.assertTrue(bench.getItem(AutoWorkbenchBlockEntity.SLOT_RESULT).is(Items.OAK_PLANKS),
      "The workbench must craft planks, result " + bench.getItem(AutoWorkbenchBlockEntity.SLOT_RESULT)));
  }

  /**
   * Original TilePackager: empty used pattern slots all take one item that no other slot asks for, and the items can
   * come from a chest next to the packager.
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void packagerTakesAnyItemAndUsesNeighbours(GameTestHelper helper) {
    helper.setBlock(POS, com.peco2282.bcreborn.silicon.SiliconBlocks.PACKAGER.get());
    helper.setBlock(POS.east(), net.minecraft.world.level.block.Blocks.CHEST);
    var packager = TestBlocks.be(helper, POS, com.peco2282.bcreborn.silicon.block.entity.PackagerBlockEntity.class);
    var chest = TestBlocks.be(helper, POS.east(), net.minecraft.world.level.block.entity.ChestBlockEntity.class);
    packager.pattern.setItem(0, new ItemStack(Items.DIAMOND));
    packager.setPatternSlot(0, true);
    packager.setPatternSlot(1, true);
    packager.setPatternSlot(2, true);
    chest.setItem(0, new ItemStack(Items.DIAMOND, 1));
    chest.setItem(1, new ItemStack(Items.COBBLESTONE, 1));
    chest.setItem(2, new ItemStack(Items.STICK, 5));
    packager.setItem(9, new ItemStack(Items.PAPER, 2));
    check(helper, packager.attemptCrafting(), "The packager must fill the slots from the chest");
    ItemStack result = packager.getItem(11);
    check(helper, com.peco2282.bcreborn.silicon.item.PackageItem.getStack(result, 0).is(Items.DIAMOND)
      && com.peco2282.bcreborn.silicon.item.PackageItem.getStack(result, 1).is(Items.STICK)
      && com.peco2282.bcreborn.silicon.item.PackageItem.getStack(result, 2).is(Items.STICK),
      "The diamond slot takes the diamond, both any-item slots take sticks (one stack with two), got " + result.getTag());
    check(helper, chest.getItem(0).isEmpty() && chest.getItem(1).getCount() == 1 && chest.getItem(2).getCount() == 3,
      "The chest must give one diamond and two sticks; the single cobblestone is too few for two slots");
    check(helper, packager.getItem(9).getCount() == 1, "One paper is used");
    helper.succeed();
  }

  /** Original TileAdvancedCraftingTable.searchNeighborsForIngredients(): missing ingredients come from a chest below. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void advancedCraftingTablePullsFromNeighbours(GameTestHelper helper) {
    BlockPos tablePos = POS.above();
    helper.setBlock(POS, net.minecraft.world.level.block.Blocks.CHEST);
    helper.setBlock(tablePos, com.peco2282.bcreborn.silicon.SiliconBlocks.ADVANCED_CRAFTING_TABLE.get());
    var chest = TestBlocks.be(helper, POS, net.minecraft.world.level.block.entity.ChestBlockEntity.class);
    var table = TestBlocks.be(helper, tablePos, com.peco2282.bcreborn.silicon.block.entity.AdvancedCraftingTableBlockEntity.class);
    chest.setItem(3, new ItemStack(Items.OAK_PLANKS, 10));
    chest.setItem(4, new ItemStack(Items.COBBLESTONE, 10));
    // Two planks above each other make four sticks.
    table.setItem(com.peco2282.bcreborn.silicon.block.entity.AdvancedCraftingTableBlockEntity.PATTERN_START, new ItemStack(Items.OAK_PLANKS));
    table.setItem(com.peco2282.bcreborn.silicon.block.entity.AdvancedCraftingTableBlockEntity.PATTERN_START + 3, new ItemStack(Items.OAK_PLANKS));
    helper.succeedWhen(() -> {
      int planks = 0;
      for (int slot = 0; slot < 15; slot++) {
        if (table.getItem(slot).is(Items.OAK_PLANKS)) planks += table.getItem(slot).getCount();
      }
      helper.assertTrue(planks == 2, "The table must pull exactly the two planks the pattern uses, has " + planks);
      helper.assertTrue(chest.getItem(3).getCount() == 8 && chest.getItem(4).getCount() == 10,
        "Only planks are taken from the chest, left " + chest.getItem(3) + " and " + chest.getItem(4));
    });
  }

  /** Original TilePathMarker: a clicked path marker links to the nearest free one on its next tick. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void pathMarkersLinkWhenClicked(GameTestHelper helper) {
    placePathMarker(helper, new BlockPos(0, 1, 0));
    placePathMarker(helper, new BlockPos(2, 1, 2));
    var first = TestBlocks.be(helper, new BlockPos(0, 1, 0), com.peco2282.bcreborn.core.block.entity.PathMarkerBlockEntity.class);
    var second = TestBlocks.be(helper, new BlockPos(2, 1, 2), com.peco2282.bcreborn.core.block.entity.PathMarkerBlockEntity.class);
    helper.runAfterDelay(2, first::tryConnection);
    helper.succeedWhen(() -> helper.assertTrue(first.isLinkedTo(second) && second.isLinkedTo(first), "The markers must link"));
  }

  /** Original details: the refinery only takes recipe fluids, a pump without fluid has no work, direction actions turn. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void refineryPumpAndDirectionActionDetails(GameTestHelper helper) {
    helper.setBlock(POS, FactoryBlocks.REFINERY.get());
    var refinery = TestBlocks.be(helper, POS, com.peco2282.bcreborn.factory.block.entity.RefineryBlockEntity.class);
    var simulate = net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;
    check(helper, refinery.fill(new net.minecraftforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), simulate) == 0,
      "Water is no refinery ingredient");
    check(helper, refinery.fill(new net.minecraftforge.fluids.FluidStack(com.peco2282.bcreborn.energy.EnergyFluids.OIL_SOURCE.get(), 1000), simulate) > 0,
      "Oil is refined");
    helper.setBlock(POS.east(), FactoryBlocks.PUMP.get());
    var pump = TestBlocks.be(helper, POS.east(), com.peco2282.bcreborn.factory.block.entity.PumpBlockEntity.class);
    check(helper, !pump.hasWork(), "A pump over no fluid has no work");
    var north = com.peco2282.bcreborn.transport.TransportStatements.ACTION_PIPE_DIRECTION.get(net.minecraft.core.Direction.NORTH).get();
    var east = com.peco2282.bcreborn.transport.TransportStatements.ACTION_PIPE_DIRECTION.get(net.minecraft.core.Direction.EAST).get();
    var up = com.peco2282.bcreborn.transport.TransportStatements.ACTION_PIPE_DIRECTION.get(net.minecraft.core.Direction.UP).get();
    check(helper, north.rotateLeft() == east && up.rotateLeft() == up, "North turned with the blueprint is east; up stays");
    helper.succeed();
  }

  /** Original refinery filters: the first fluid binds a tank, the screen sets and clears the filter, and it is saved. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void refineryFiltersBindTheTanks(GameTestHelper helper) {
    helper.setBlock(POS, FactoryBlocks.REFINERY.get());
    var refinery = TestBlocks.be(helper, POS, com.peco2282.bcreborn.factory.block.entity.RefineryBlockEntity.class);
    var oil = com.peco2282.bcreborn.energy.EnergyFluids.OIL_SOURCE.get();
    var none = net.minecraft.world.level.material.Fluids.EMPTY;
    var execute = net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
    var stack = new net.minecraftforge.fluids.FluidStack(oil, 1000);
    check(helper, refinery.getFilter(0) == none, "A new refinery has no filter");
    refinery.fill(stack, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE);
    check(helper, refinery.getFilter(0) == none, "A simulated fill must not bind the tank");
    check(helper, refinery.fill(stack, execute) == 1000 && refinery.getFilter(0) == oil, "The first fluid must bind the tank");
    refinery.tanks[0].drain(1000, execute);
    check(helper, refinery.getFilter(0) == oil, "An empty tank must stay bound");

    var player = helper.makeMockPlayer();
    var menu = new com.peco2282.bcreborn.factory.menu.RefineryMenu(1, player.getInventory(), refinery);
    menu.setCarried(new ItemStack(Items.WATER_BUCKET));
    check(helper, menu.clickMenuButton(player, com.peco2282.bcreborn.factory.menu.RefineryMenu.buttonId(
      com.peco2282.bcreborn.factory.menu.RefineryMenu.FILTER_FROM_CARRIED, 0)), "A filled container must set the filter");
    check(helper, refinery.getFilter(0) == net.minecraft.world.level.material.Fluids.WATER && menu.getCarried().is(Items.WATER_BUCKET),
      "The filter must be water and the bucket must stay full");
    check(helper, refinery.fill(stack, execute) == 0, "A tank bound to water must refuse oil");

    var saved = refinery.saveWithoutMetadata();
    refinery.resetFilters();
    check(helper, refinery.getFilter(0) == none && refinery.fill(stack, execute) == 1000, "Without filter the tank takes oil again");
    refinery.load(saved);
    check(helper, refinery.getFilter(0) == net.minecraft.world.level.material.Fluids.WATER, "The filter must be saved");
    menu.clickMenuButton(player, com.peco2282.bcreborn.factory.menu.RefineryMenu.buttonId(
      com.peco2282.bcreborn.factory.menu.RefineryMenu.FILTER_CLEAR, 0));
    check(helper, refinery.getFilter(0) == none, "Shift-click must clear the filter");
    check(helper, !menu.clickMenuButton(player, 6) && !menu.clickMenuButton(player, -1), "Unknown buttons must be refused");
    helper.succeed();
  }

  /** The energy ledger of the laser tables: energy, required energy and the rate reach the client's menu unchanged. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void laserTableMenuSyncsTheLedgerValues(GameTestHelper helper) {
    BlockPos other = POS.above();
    helper.setBlock(POS, com.peco2282.bcreborn.silicon.SiliconBlocks.CHARGING_TABLE.get());
    helper.setBlock(other, com.peco2282.bcreborn.silicon.SiliconBlocks.CHARGING_TABLE.get());
    var server = TestBlocks.be(helper, POS, com.peco2282.bcreborn.silicon.block.entity.ChargingTableBlockEntity.class);
    var client = TestBlocks.be(helper, other, com.peco2282.bcreborn.silicon.block.entity.ChargingTableBlockEntity.class);
    var inventory = helper.makeMockPlayer().getInventory();
    var from = new com.peco2282.bcreborn.silicon.menu.ChargingTableMenu(1, inventory, server);
    var to = new com.peco2282.bcreborn.silicon.menu.ChargingTableMenu(1, inventory, client);
    server.setEnergy(123456);
    server.clientRequiredEnergy = 700001;
    server.setRecentEnergyAverage(98765);
    from.addSlotListener(new net.minecraft.world.inventory.ContainerListener() {
      @Override
      public void slotChanged(net.minecraft.world.inventory.AbstractContainerMenu menu, int slot, ItemStack stack) {
      }

      @Override
      public void dataChanged(net.minecraft.world.inventory.AbstractContainerMenu menu, int index, int value) {
        to.setData(index, (short) value); // the vanilla packet carries a short
      }
    });
    from.broadcastChanges();
    check(helper, client.getEnergy() == 123456 && client.clientRequiredEnergy == 700001 && client.getRecentEnergyAverage() == 98765,
      "Got " + client.getEnergy() + " / " + client.clientRequiredEnergy + " / " + client.getRecentEnergyAverage());
    helper.succeed();
  }

  /** Original TilePathMarker.removeFromWorld(): the markers a Builder has read the path from drop as items. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void pathMarkersDropWhenTheirPathIsTaken(GameTestHelper helper) {
    BlockPos a = new BlockPos(0, 1, 0);
    BlockPos b = new BlockPos(2, 1, 2);
    placePathMarker(helper, a);
    placePathMarker(helper, b);
    var first = TestBlocks.be(helper, a, com.peco2282.bcreborn.core.block.entity.PathMarkerBlockEntity.class);
    first.createAndConnect(TestBlocks.be(helper, b, com.peco2282.bcreborn.core.block.entity.PathMarkerBlockEntity.class));
    first.removeFromWorld();
    helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, a);
    helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, b);
    int dropped = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
        new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(1, 1, 1))).inflate(2),
        entity -> entity.getItem().is(com.peco2282.bcreborn.core.CoreBlocks.PATH_MARKER.get().asItem()))
      .stream().mapToInt(entity -> entity.getItem().getCount()).sum();
    check(helper, dropped == 2, "Both markers must drop, got " + dropped);
    helper.succeed();
  }

  /** Original BlockMarker.canPlaceBlockOnSide(): a marker goes on the clicked side or nowhere. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void markersOnlyGoOnTheClickedSide(GameTestHelper helper) {
    BlockPos ground = helper.absolutePos(new BlockPos(1, 1, 1));
    helper.setBlock(new BlockPos(1, 1, 1), net.minecraft.world.level.block.Blocks.STONE);
    helper.setBlock(new BlockPos(1, 2, 0), net.minecraft.world.level.block.Blocks.GLASS_PANE);
    helper.setBlock(new BlockPos(1, 1, 1).above(), net.minecraft.world.level.block.Blocks.AIR);
    var player = net.minecraftforge.common.util.FakePlayerFactory.get(helper.getLevel(),
      new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "MarkerPlacer"));
    BlockPos pane = helper.absolutePos(new BlockPos(1, 2, 0));
    ItemStack marker = new ItemStack(com.peco2282.bcreborn.core.CoreBlocks.BLUE_MARKER.get(), 2);
    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, marker);
    player.gameMode.useItemOn(player, helper.getLevel(), marker, net.minecraft.world.InteractionHand.MAIN_HAND,
      new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pane), net.minecraft.core.Direction.SOUTH, pane, false));
    helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, new BlockPos(1, 2, 1));
    player.gameMode.useItemOn(player, helper.getLevel(), marker, net.minecraft.world.InteractionHand.MAIN_HAND,
      new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ground), net.minecraft.core.Direction.UP, ground, false));
    helper.assertBlockPresent(com.peco2282.bcreborn.core.CoreBlocks.BLUE_MARKER.get(), new BlockPos(1, 2, 1));
    helper.succeed();
  }

  /** Original BlockPlainPipe: the pipe of the Mining Well is a solid half-block column that can be climbed. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void miningPipeIsSolid(GameTestHelper helper) {
    helper.setBlock(POS, FactoryBlocks.PLAIN_PIPE.get());
    var state = helper.getBlockState(POS);
    var shape = state.getCollisionShape(helper.getLevel(), helper.absolutePos(POS));
    check(helper, !shape.isEmpty() && shape.bounds().getXsize() == 0.5 && shape.bounds().getYsize() == 1.0, "The pipe must be solid, got " + shape);
    helper.succeed();
  }

  /** A path marker standing on a stone: without support it drops at once. */
  private static void placePathMarker(GameTestHelper helper, BlockPos pos) {
    helper.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE);
    helper.setBlock(pos, com.peco2282.bcreborn.core.CoreBlocks.PATH_MARKER.get().defaultBlockState()
      .setValue(com.peco2282.bcreborn.common.block.BuildCraftBlock.FACING, net.minecraft.core.Direction.UP));
  }
}
