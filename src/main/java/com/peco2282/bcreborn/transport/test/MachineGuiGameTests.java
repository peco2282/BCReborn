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

import com.mojang.authlib.GameProfile;
import com.peco2282.bcreborn.BCRebornBuilders;
import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.api.RegistryUtil;
import com.peco2282.bcreborn.api.core.IZone;
import com.peco2282.bcreborn.api.library.LibraryAPI;
import com.peco2282.bcreborn.api.library.LibraryTypeHandler;
import com.peco2282.bcreborn.api.library.LibraryTypeHandlerNBT;
import com.peco2282.bcreborn.builders.BuildersBlock;
import com.peco2282.bcreborn.builders.block.entity.BlueprintLibraryBlockEntity;
import com.peco2282.bcreborn.builders.blueprints.LibraryDatabase;
import com.peco2282.bcreborn.common.packet.s2c.DownloadBlueprintPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import com.peco2282.bcreborn.common.Box;
import com.peco2282.bcreborn.common.blueprint.BptContext;
import com.peco2282.bcreborn.common.blueprint.LibraryId;
import com.peco2282.bcreborn.common.blueprint.Template;
import com.peco2282.bcreborn.core.CoreItems;
import com.peco2282.bcreborn.core.item.ListItem;
import com.peco2282.bcreborn.core.item.MapLocationItem;
import com.peco2282.bcreborn.robotics.RoboticsBlocks;
import com.peco2282.bcreborn.robotics.RoboticsItems;
import com.peco2282.bcreborn.robotics.block.entity.RequesterBlockEntity;
import com.peco2282.bcreborn.robotics.block.entity.ZonePlanBlockEntity;
import com.peco2282.bcreborn.robotics.map.MapManager;
import com.peco2282.bcreborn.robotics.map.MapUtils;
import com.peco2282.bcreborn.robotics.menu.RequesterMenu;
import com.peco2282.bcreborn.robotics.menu.ZonePlanMenu;
import com.peco2282.bcreborn.robotics.zone.ZoneChunk;
import com.peco2282.bcreborn.robotics.zone.ZonePlan;
import com.peco2282.bcreborn.common.packet.c2s.RequestZonePlanComputeMapPacket;
import com.peco2282.bcreborn.common.packet.ServerPacketAccess;
import com.peco2282.bcreborn.silicon.SiliconBlockEntityTypes;
import com.peco2282.bcreborn.silicon.SiliconBlocks;
import com.peco2282.bcreborn.silicon.block.entity.AssemblyTableBlockEntity;
import com.peco2282.bcreborn.silicon.block.entity.ProgrammingTableBlockEntity;
import com.peco2282.bcreborn.silicon.menu.ProgrammingTableMenu;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The server side of the machines whose GUI used to be unconnected: the Requester (original {@code GuiRequester}),
 * the Zone Planner ({@code TileZonePlan}, {@code ContainerZonePlan}), the Electronic Library
 * ({@code TileBlueprintLibrary}) and the List.
 */
@GameTestHolder(BCRebornTransport.MODID)
public class MachineGuiGameTests {
  private static final BlockPos POS = new BlockPos(1, 2, 1);

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  private static FakePlayer player(GameTestHelper helper, String name) {
    FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
    BlockPos abs = helper.absolutePos(POS);
    player.setPos(abs.getX() + 0.5, abs.getY() + 1, abs.getZ() + 0.5);
    return player;
  }

  /** The server takes a recipe selection only from the player who has that Assembly Table's menu open. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void assemblyTableAcceptsItsScreenRequests(GameTestHelper helper) {
    helper.setBlock(POS, SiliconBlocks.ASSEMBLY_TABLE.get().defaultBlockState());
    AssemblyTableBlockEntity table = TestBlocks.be(helper, POS, AssemblyTableBlockEntity.class);
    FakePlayer player = player(helper, "assembly");
    BlockPos abs = helper.absolutePos(POS);

    check(helper, ServerPacketAccess.getMenuBlockEntity(player, abs, SiliconBlockEntityTypes.ASSEMBLY_TABLE.get()).isEmpty(),
      "A player without the table's menu must be refused");
    player.containerMenu = TestBlocks.req(table.createMenu(1, player.getInventory(), player));
    check(helper, ServerPacketAccess.getMenuBlockEntity(player, abs, SiliconBlockEntityTypes.ASSEMBLY_TABLE.get()).orElse(null) == table,
      "The player with the table's menu open must reach the table");
    player.containerMenu = player.inventoryMenu;
    helper.succeed();
  }

  /** Original GuiProgrammingTable: every option is in the 6 x 4 grid; a click selects it, a second one deselects it. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void programmingTableOptionIsPickedInTheGrid(GameTestHelper helper) {
    helper.setBlock(POS, SiliconBlocks.PROGRAMMING_TABLE.get().defaultBlockState());
    ProgrammingTableBlockEntity table = TestBlocks.be(helper, POS, ProgrammingTableBlockEntity.class);
    FakePlayer player = player(helper, "programming");
    ProgrammingTableMenu menu = (ProgrammingTableMenu) TestBlocks.req(table.createMenu(1, player.getInventory(), player));
    int first = ProgrammingTableMenu.FIRST_OPTION;
    check(helper, menu.getSlot(first).getItem().isEmpty() && menu.getSelectedOption() == -1, "Without a board there are no options");

    ItemStack board = new ItemStack(RoboticsItems.REDSTONE_BOARDS.get("clean").get());
    table.setItem(0, board.copy());
    menu.broadcastChanges();
    int boards = RegistryUtil.getRedstoneBoardsList().size() - 1;
    for (int i = 0; i < 24; i++) {
      check(helper, menu.getSlot(first + i).hasItem() == (i < boards), "Every board but the empty one must be in the grid, wrong at " + i);
    }
    check(helper, menu.getSelectedOption() == -1 && !table.canCraft(), "Nothing is selected before a click");

    ItemStack option = menu.getSlot(first + 3).getItem().copy();
    menu.clicked(first + 3, 0, ClickType.PICKUP, player);
    menu.broadcastChanges();
    check(helper, menu.getSelectedOption() == 3 && table.canCraft() && table.getRequiredEnergy() > 0, "A click must select the option");
    check(helper, menu.getCarried().isEmpty() && ItemStack.matches(option, menu.getSlot(first + 3).getItem()), "The option must stay in the grid");
    menu.clicked(first + 5, 0, ClickType.PICKUP, player);
    menu.broadcastChanges();
    check(helper, menu.getSelectedOption() == 5, "A click on another option must select that one");
    menu.clicked(first + 23, 0, ClickType.PICKUP, player);
    menu.clicked(first + 5, 0, ClickType.THROW, player);
    menu.clicked(first + 5, 0, ClickType.SWAP, player);
    menu.broadcastChanges();
    check(helper, menu.getSelectedOption() == 5 && player.getInventory().isEmpty(), "Only a click on an option may change the selection");

    table.load(table.saveWithFullMetadata());
    menu.broadcastChanges();
    check(helper, menu.getSelectedOption() == 5, "The selection must survive a reload");
    menu.clicked(first + 5, 0, ClickType.PICKUP, player);
    menu.broadcastChanges();
    check(helper, menu.getSelectedOption() == -1 && !table.canCraft(), "A second click must deselect the option");

    table.setItem(0, ItemStack.EMPTY);
    player.getInventory().setItem(9, board.copy());
    menu.quickMoveStack(player, first + 24);
    // Not compared by tag: a clean board writes the empty board's id into itself when its stack size is asked for.
    check(helper, table.getItem(0).is(board.getItem()) && table.getItem(0).getCount() == 1 && player.getInventory().isEmpty(), "Shift-click must put the board into the input slot");
    helper.succeed();
  }

  /** Original GuiRequester: clicking a request slot sets it to the cursor stack (with its count) or clears it. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void requesterRequestIsSetFromCursor(GameTestHelper helper) {
    helper.setBlock(POS, RoboticsBlocks.REQUESTER.get().defaultBlockState());
    RequesterBlockEntity requester = TestBlocks.be(helper, POS, RequesterBlockEntity.class);
    FakePlayer player = player(helper, "requester");
    RequesterMenu menu = (RequesterMenu) requester.createMenu(1, player.getInventory(), player);

    TestBlocks.req(menu).setCarried(new ItemStack(Items.IRON_INGOT, 12));
    check(helper, menu.clickMenuButton(player, 7), "A request slot click must be accepted");
    check(helper, requester.getRequestTemplate(7).is(Items.IRON_INGOT) && requester.getRequestTemplate(7).getCount() == 12,
      "The request must be the cursor stack with its count, got " + requester.getRequestTemplate(7));
    check(helper, menu.getCarried().getCount() == 12, "Setting a request must not take the cursor stack");
    check(helper, requester.getRequest(7).getCount() == 12, "The request must be open for robots");

    menu.setCarried(ItemStack.EMPTY);
    menu.clickMenuButton(player, 7);
    check(helper, requester.getRequestTemplate(7).isEmpty(), "An empty cursor must clear the request");
    check(helper, !menu.clickMenuButton(player, RequesterBlockEntity.NB_ITEMS), "Only the request slots are buttons");
    helper.succeed();
  }

  /** Original TileZonePlan: a map in slot 0 is written with the selected zone and the planner's name. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 300)
  public void zonePlannerWritesSelectedZoneOntoMap(GameTestHelper helper) {
    helper.setBlock(POS, RoboticsBlocks.ZONE_PLAN.get().defaultBlockState());
    ZonePlanBlockEntity planner = TestBlocks.be(helper, POS, ZonePlanBlockEntity.class);
    FakePlayer player = player(helper, "planner");
    check(helper, planner.createMenu(1, player.getInventory(), player) instanceof ZonePlanMenu, "The planner must open its menu (it returned null)");

    ZonePlan zone = new ZonePlan();
    for (int x = 100; x < 104; x++) zone.set(x, -50, true);
    planner.selectArea(3);
    planner.setArea(3, zone);
    planner.doSetName("Farm");
    planner.setItem(ZonePlanBlockEntity.SLOT_INPUT, new ItemStack(CoreItems.MAP_LOCATION.get()));

    helper.succeedWhen(() -> {
      ItemStack map = planner.getItem(ZonePlanBlockEntity.SLOT_OUTPUT);
      helper.assertTrue(!map.isEmpty(), "The map is not written yet, progress " + planner.progress);
      IZone written = ((MapLocationItem) map.getItem()).getZone(map);
      helper.assertTrue(written instanceof ZonePlan, "The map must hold a zone, got " + written);
      helper.assertTrue(written.contains(101.5, 64, -49.5) && !written.contains(99.5, 64, -49.5),
        "The written zone must be the painted one");
      helper.assertTrue(map.getHoverName().getString().equals("Farm"), "The map must take the planner's name, got " + map.getHoverName().getString());
      helper.assertTrue(planner.getItem(ZonePlanBlockEntity.SLOT_INPUT).isEmpty(), "The blank map must be used up");
    });
  }

  /** Original importMap(): a map with a zone put into slot 2 replaces the selected zone. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void zonePlannerImportsZoneFromMap(GameTestHelper helper) {
    helper.setBlock(POS, RoboticsBlocks.ZONE_PLAN.get().defaultBlockState());
    ZonePlanBlockEntity planner = TestBlocks.be(helper, POS, ZonePlanBlockEntity.class);
    ZonePlan zone = new ZonePlan();
    zone.set(-20, 30, true);
    ItemStack map = new ItemStack(CoreItems.MAP_LOCATION.get());
    MapLocationItem.setZone(map, zone);

    planner.selectArea(5);
    planner.setItem(ZonePlanBlockEntity.SLOT_IMPORT, map);
    ZonePlan imported = planner.getArea(5);
    check(helper, imported != null && imported.get(-20, 30) && !imported.get(-21, 30), "The map's zone must become the selected zone");
    check(helper, planner.getArea(4) == null, "Other zones stay untouched");
    check(helper, !planner.canPlaceItem(ZonePlanBlockEntity.SLOT_OUTPUT, map) && !planner.canPlaceItem(ZonePlanBlockEntity.SLOT_INPUT, new ItemStack(Items.PAPER)),
      "Only maps go into the planner, and nothing into its output");

    CompoundTag saved = planner.saveWithFullMetadata();
    planner.load(saved);
    check(helper, planner.getCurrentSelectedArea() == 5 && TestBlocks.req(planner.getArea(5)).get(-20, 30), "The zones and the selection must be saved");
    helper.succeed();
  }

  /** ContainerZonePlan.computeMap(): the map colours of the block columns around the planner. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void zonePlannerComputesMapImage(GameTestHelper helper) {
    check(helper, MapManager.get() != null, "The map manager must run while the server runs");
    helper.setBlock(POS, RoboticsBlocks.ZONE_PLAN.get().defaultBlockState());
    ZonePlanBlockEntity planner = TestBlocks.be(helper, POS, ZonePlanBlockEntity.class);
    BlockPos abs = helper.absolutePos(POS);
    byte[] image = RequestZonePlanComputeMapPacket.computeMap(planner, abs.getX(), abs.getZ(), 16, 16, 1.0f);
    int mapped = 0;
    for (byte b : image) if (b != MapColor.NONE.id) mapped++;
    check(helper, mapped > 0, "The loaded chunks around the planner must be mapped");

    BlockPos far = abs.offset(ZonePlanBlockEntity.RESOLUTION * 2, 0, 0);
    byte[] outside = RequestZonePlanComputeMapPacket.computeMap(planner, far.getX(), far.getZ(), 4, 4, 1.0f);
    for (byte b : outside) check(helper, b == 0, "Outside the planner's area the map is empty");
    helper.succeed();
  }

  /** Small fixes found on the way: region ids with negative coordinates, clearing a full zone chunk. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void mapAndZoneHelpersRoundTrip(GameTestHelper helper) {
    for (int[] c : new int[][]{{-3, 7}, {5, -9}, {-1, -1}, {0, 0}}) {
      long id = MapUtils.getIDFromCoords(c[0], c[1]);
      check(helper, MapUtils.getXFromID(id) == c[0] && MapUtils.getZFromID(id) == c[1],
        "Region id must decode back to " + c[0] + "," + c[1] + ", got " + MapUtils.getXFromID(id) + "," + MapUtils.getZFromID(id));
    }
    ZoneChunk chunk = new ZoneChunk();
    for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) chunk.set(x, z, true);
    chunk.set(0, 0, false);
    check(helper, chunk.get(15, 15) && !chunk.get(0, 0), "Clearing one block of a full chunk must keep the last block");
    ZonePlan zone = new ZonePlan();
    zone.set(40, 40, true);
    check(helper, zone.distanceToSquared(new BlockPos(40, 0, 40)) < 100, "The distance to a zone is to its chunk centre, got " + zone.distanceToSquared(new BlockPos(40, 0, 40)));
    helper.succeed();
  }

  /**
   * Original TileBlueprintLibrary: an item put into slot 0 is stored to the player after the progress time and
   * moves on to slot 1; an upload is written onto the item in slot 2, which moves to slot 3.
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 300)
  public void libraryStoresAndLoadsBlueprints(GameTestHelper helper) {
    helper.setBlock(POS, BuildersBlock.BLUEPRINT_LIBRARY.get().defaultBlockState());
    BlueprintLibraryBlockEntity library = TestBlocks.be(helper, POS, BlueprintLibraryBlockEntity.class);

    Template template = new Template(1, 1, 1);
    BlockPos abs = helper.absolutePos(POS.above());
    BptContext context = template.getContext(helper.getLevel(), new Box(abs, abs));
    template.readFromWorld(context, library, abs.getX(), abs.getY(), abs.getZ());
    template.id.name = "gametest_library";
    template.author = "GameTest";
    BCRebornBuilders.getServerDB().add(template.id, template.getNBT());
    ItemStack recorded = template.getStack();
    library.setItem(0, recorded);
    check(helper, library.progressIn == 1, "A readable blueprint must start the store progress");

    // The upload half: what the client would send for the same template.
    LibraryTypeHandler handler = LibraryAPI.getHandlerFor("tpl");
    CompoundTag nbt = new CompoundTag();
    check(helper, handler instanceof LibraryTypeHandlerNBT nbtHandler && nbtHandler.store(recorded, nbt), "The template must be storable");
    byte[] data = TestBlocks.req(BlueprintLibraryBlockEntity.compress(nbt));
    library.setItem(2, new ItemStack(recorded.getItem()));
    LibraryId id = new LibraryId();
    id.name = "gametest_library";
    id.extension = "tpl";
    library.beginUpload(id, data.length);
    library.setBlueprintDownload(0, data);
    library.finishUpload();
    check(helper, library.getItem(2).isEmpty() && !library.getItem(3).isEmpty(), "The upload must be written onto the item and move it to slot 3");
    check(helper, library.getBlueprintDownload() == null, "The upload buffer must be released");

    helper.succeedWhen(() -> {
      helper.assertTrue(library.getItem(0).isEmpty() && !library.getItem(1).isEmpty(),
        "The stored item must move on to slot 1, progress " + library.progressIn);
      helper.assertTrue(library.progressIn == 0, "The store progress must reset");
    });
  }

  /**
   * Storing sends the entry to the player with an id that has only a name and an extension; the player's library
   * derives the unique id when it saves the data. The packet must be encodable in that state.
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void libraryDownloadPacketNeedsNoUniqueId(GameTestHelper helper) {
    LibraryId id = new LibraryId();
    id.name = "gametest_download";
    id.extension = "bpt";
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    new DownloadBlueprintPacket(helper.absolutePos(POS), id, new byte[]{1, 2, 3}).encode(buffer);
    DownloadBlueprintPacket decoded = DownloadBlueprintPacket.decode(buffer);
    check(helper, decoded.libraryId().name.equals("gametest_download") && decoded.libraryId().extension.equals("bpt")
      && decoded.libraryId().uniqueId.length == 0 && decoded.data().length == 3, "The packet must keep the id and the data");

    LibraryDatabase database = new LibraryDatabase();
    database.add(decoded.libraryId(), new CompoundTag());
    check(helper, decoded.libraryId().getCompleteId().startsWith("gametest_download" + LibraryId.BPT_SEP_CHARACTER),
      "Storing must derive the unique id, got " + decoded.libraryId().getCompleteId());
    helper.succeed();
  }

  /** The List's match handlers are registered, so "same type" finds the containers of a fluid and an item matches. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void listMatchHandlersAreRegistered(GameTestHelper helper) {
    check(helper, !com.peco2282.bcreborn.api.lists.ListRegistry.getHandlers().isEmpty(), "The List needs its match handlers");

    com.peco2282.bcreborn.core.list.ListHandlerNew.Line line = new com.peco2282.bcreborn.core.list.ListHandlerNew.Line();
    line.stacks.set(0, new ItemStack(Items.WATER_BUCKET));
    line.byType = true;
    check(helper, line.matches(new ItemStack(Items.LAVA_BUCKET)), "By type, a lava bucket is the same kind of item as a water bucket");
    check(helper, !line.matches(new ItemStack(Items.IRON_INGOT)), "By type, an ingot is not");
    boolean hasLava = line.getExamples().stream().anyMatch(stack -> stack.is(Items.LAVA_BUCKET));
    check(helper, hasLava, "By type, the examples must include the lava bucket, got " + line.getExamples());
    helper.succeed();
  }

  /** A blank blueprint shows the item's name; a recorded one shows the name recorded on it. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void blueprintItemIsNamedWhenBlank(GameTestHelper helper) {
    ItemStack stack = new ItemStack(com.peco2282.bcreborn.builders.BuildersItems.BLUEPRINT_STANDARD.get());
    check(helper, !stack.getHoverName().getString().isEmpty(), "A blank blueprint must not have an empty name");
    check(helper, !stack.hasTag(), "Asking for the name must not tag the blank item");
    stack.getOrCreateTag().putString("name", "gametest_named");
    check(helper, stack.getHoverName().getString().equals("gametest_named"), "A recorded blueprint shows its name");
    helper.succeed();
  }

  /** LibraryBookTypeHandler: a written book keeps its title and pages through the library. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void libraryBookHandlerRoundTrip(GameTestHelper helper) {
    ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
    book.getOrCreateTag().putString("title", "Notes");
    book.getOrCreateTag().putString("author", "GameTest");
    ListTag pages = new ListTag();
    pages.add(StringTag.valueOf("{\"text\":\"page one\"}"));
    book.getOrCreateTag().put("pages", pages);

    LibraryTypeHandlerNBT handler = (LibraryTypeHandlerNBT) LibraryAPI.getHandlerFor("book");
    check(helper, TestBlocks.req(handler).getName(book).equals("Notes"), "The book's library name must be its title, got '" + TestBlocks.req(handler).getName(book) + "'");
    CompoundTag nbt = new CompoundTag();
    handler.store(book, nbt);
    ItemStack loaded = handler.load(new ItemStack(Items.WRITABLE_BOOK), nbt);
    check(helper, loaded.is(Items.WRITTEN_BOOK) && loaded.getTag() != null && loaded.getTag().getString("title").equals("Notes")
      && loaded.getTag().getList("pages", 8).size() == 1, "Loading must give back the written book, got " + loaded.getTag());
    helper.succeed();
  }

  /** The List: one item in 1.20; only lists that hold data of the old format open the old GUI. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void listOpensTheNewGuiUnlessOldData(GameTestHelper helper) {
    ItemStack list = new ItemStack(CoreItems.LIST.get());
    check(helper, !ListItem.isOldList(list), "A new list must open the new GUI (it always opened the old one)");
    check(helper, !list.getHoverName().getString().isEmpty(), "An unnamed list must still have a name");
    ItemStack old = new ItemStack(CoreItems.LIST.get());
    old.getOrCreateTag().put("line[0]", new CompoundTag());
    old.getOrCreateTag().putBoolean("written", true);
    check(helper, ListItem.isOldList(old), "A list with old data must open the old GUI");
    ListItem.saveLabel(list, Component.literal("Ores"));
    var tooltip = new java.util.ArrayList<Component>();
    list.getItem().appendHoverText(list, null, tooltip, net.minecraft.world.item.TooltipFlag.NORMAL);
    check(helper, !list.getHoverName().getString().equals("Ores") && tooltip.stream().filter(line -> line.getString().equals("Ores")).count() == 1,
      "Original ItemList: a labelled list keeps its name and shows the label once below it");
    helper.succeed();
  }

  /** Original {@code ContainerBC.slotClickPhantom()}: Shift halves or doubles the amount, a left drag sets one item. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void phantomSlotsFollowShiftAndDrag(GameTestHelper helper) {
    FakePlayer player = player(helper, "PhantomTest");
    var filters = new net.minecraft.world.SimpleContainer(2);
    class PhantomMenu extends com.peco2282.bcreborn.common.menu.BuildCraftMenu<PhantomMenu> {
      PhantomMenu() {
        super(null, 1, player.getInventory());
        addSlot(new com.peco2282.bcreborn.common.gui.slots.SlotPhantom(filters, 0, 0, 0));
        addSlot(new com.peco2282.bcreborn.common.gui.slots.SlotPhantom(filters, 1, 18, 0));
      }

      @Override
      public boolean stillValid(net.minecraft.world.entity.player.Player anyone) {
        return true;
      }
    }
    var menu = new PhantomMenu();
    menu.setCarried(new ItemStack(Items.DIRT, 9));
    menu.clicked(0, 0, ClickType.PICKUP, player);
    check(helper, filters.getItem(0).getCount() == 9 && menu.getCarried().getCount() == 9, "A click copies the held stack");
    menu.setCarried(ItemStack.EMPTY);
    menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
    check(helper, filters.getItem(0).getCount() == 5, "Shift + left click halves 9 to 5, got " + filters.getItem(0));
    menu.clicked(0, 1, ClickType.QUICK_MOVE, player);
    check(helper, filters.getItem(0).getCount() == 10, "Shift + right click doubles 5 to 10, got " + filters.getItem(0));

    menu.setCarried(new ItemStack(Items.STONE, 9));
    menu.clicked(-999, net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftMask(0, 0), ClickType.QUICK_CRAFT, player);
    menu.clicked(1, net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftMask(1, 0), ClickType.QUICK_CRAFT, player);
    menu.clicked(-999, net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftMask(2, 0), ClickType.QUICK_CRAFT, player);
    check(helper, filters.getItem(1).is(Items.STONE) && filters.getItem(1).getCount() == 1 && menu.getCarried().getCount() == 9,
      "A left drag puts one item in the slot and keeps the held stack, got " + filters.getItem(1) + " and " + menu.getCarried());
    helper.succeed();
  }

  /** Original {@code ContainerPackager.slotClick()}: every way to click a pattern slot uses it. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void packagerPatternTakesShiftClicks(GameTestHelper helper) {
    helper.setBlock(POS, SiliconBlocks.PACKAGER.get());
    var packager = TestBlocks.be(helper, POS, com.peco2282.bcreborn.silicon.block.entity.PackagerBlockEntity.class);
    FakePlayer player = player(helper, "PackagerShiftTest");
    var menu = new com.peco2282.bcreborn.silicon.menu.PackagerMenu(1, player.getInventory(), packager);
    menu.setCarried(new ItemStack(Items.DIRT, 3));
    menu.clicked(10, 0, ClickType.QUICK_MOVE, player);
    check(helper, packager.isPatternSlotSet(0) && menu.getSlot(10).getItem().is(Items.DIRT), "Shift-clicking an item in sets the pattern");
    menu.clicked(11, net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftMask(1, 0), ClickType.QUICK_CRAFT, player);
    check(helper, packager.isPatternSlotSet(1) && menu.getSlot(11).getItem().is(Items.DIRT), "Dragging an item over a slot sets the pattern");
    helper.succeed();
  }

  /** Original {@code ContainerBC.transferStackInSlot()}: a stack the chute has no room for moves inside the inventory. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void chuteShiftClickFallsBackToTheInventory(GameTestHelper helper) {
    helper.setBlock(POS, com.peco2282.bcreborn.factory.FactoryBlocks.HOPPER.get());
    var chute = TestBlocks.be(helper, POS, com.peco2282.bcreborn.factory.block.entity.HopperBlockEntity.class);
    FakePlayer player = player(helper, "ChuteShiftTest");
    player.getInventory().clearContent();
    var menu = new com.peco2282.bcreborn.factory.menu.HopperMenu(1, player.getInventory(), chute);
    for (int slot = 0; slot < 3; slot++) {
      chute.setItem(slot, new ItemStack(Items.STONE, 64));
    }
    player.getInventory().setItem(9, new ItemStack(Items.DIRT, 5));
    menu.clicked(4, 0, ClickType.QUICK_MOVE, player);
    check(helper, chute.getItem(3).is(Items.DIRT) && player.getInventory().getItem(9).isEmpty(), "A free slot of the chute takes the stack");
    player.getInventory().setItem(9, new ItemStack(Items.APPLE, 5));
    menu.clicked(4, 0, ClickType.QUICK_MOVE, player);
    check(helper, player.getInventory().getItem(9).isEmpty() && player.getInventory().countItem(Items.APPLE) == 5,
      "With a full chute the stack moves to the hotbar");
    helper.succeed();
  }

}
