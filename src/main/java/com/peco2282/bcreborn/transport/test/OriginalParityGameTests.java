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
import com.peco2282.bcreborn.api.robots.ResourceId;
import com.peco2282.bcreborn.api.robots.ResourceIdBlock;
import com.peco2282.bcreborn.builders.BuildersBlock;
import com.peco2282.bcreborn.builders.BuildersItems;
import com.peco2282.bcreborn.builders.block.entity.ConstructionMarkerBlockEntity;
import com.peco2282.bcreborn.common.block.EngineBlock;
import com.peco2282.bcreborn.common.block.entity.EngineBlockEntity;
import com.peco2282.bcreborn.common.energy.EngineEnergyStorage;
import com.peco2282.bcreborn.energy.EnergyBlocks;
import com.peco2282.bcreborn.factory.FactoryBlocks;
import com.peco2282.bcreborn.robotics.RobotCommands;
import com.peco2282.bcreborn.robotics.RoboticsBlocks;
import com.peco2282.bcreborn.robotics.RoboticsRedstoneRobots;
import com.peco2282.bcreborn.robotics.block.entity.RequesterBlockEntity;
import com.peco2282.bcreborn.robotics.entity.RobotEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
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

import java.util.List;

/**
 * Regression tests for the differences from the original 7.1.x listed in {@code docs/original-comparison.md}.
 */
@GameTestHolder(BCRebornTransport.MODID)
public class OriginalParityGameTests {
  private static final BlockPos CENTER = new BlockPos(1, 1, 1);

  private static void check(boolean condition, String message) {
    if (!condition) throw new GameTestAssertException(message);
  }

  private static List<ItemEntity> itemsAround(GameTestHelper helper, BlockPos pos) {
    return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(1.5));
  }

  private static void clearItems(GameTestHelper helper, BlockPos pos) {
    itemsAround(helper, pos).forEach(ItemEntity::discard);
  }

  /**
   * Original {@code BlockBuildCraft.breakBlock} drops the inventory, and the machines have a real hardness
   * (Builder / Filler / Architect / Library 5, Quarry 10, Frame 0.5).
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void brokenMachinesDropTheirInventory(GameTestHelper helper) {
    record Machine(Block block, int slot) {
    }
    List<Machine> machines = List.of(
      new Machine(BuildersBlock.BUILDER.get(), 1),
      new Machine(BuildersBlock.FILLER.get(), 0),
      new Machine(BuildersBlock.ARCHITECT.get(), 0),
      new Machine(BuildersBlock.BLUEPRINT_LIBRARY.get(), 0),
      new Machine(RoboticsBlocks.REQUESTER.get(), 0),
      new Machine(RoboticsBlocks.ZONE_PLAN.get(), 0),
      new Machine(FactoryBlocks.AUTO_WORKBENCH.get(), 0));
    for (Machine machine : machines) {
      clearItems(helper, CENTER);
      helper.setBlock(CENTER, machine.block().defaultBlockState());
      Container container = TestBlocks.be(helper, CENTER, Container.class);
      if (container instanceof RequesterBlockEntity requester) {
        requester.setRequest(machine.slot(), new ItemStack(Items.FLINT));
      }
      int count = 1; // the Architect's and the Library's slots hold one item
      container.setItem(machine.slot(), new ItemStack(Items.FLINT, count));
      helper.getLevel().destroyBlock(helper.absolutePos(CENTER), false);
      int dropped = itemsAround(helper, CENTER).stream().filter(e -> e.getItem().is(Items.FLINT))
        .mapToInt(e -> e.getItem().getCount()).sum();
      check(dropped == count, machine.block() + " must drop its " + count + " flint when broken, dropped " + dropped);
    }
    clearItems(helper, CENTER);

    record Hardness(Block block, float value) {
    }
    for (Hardness h : List.of(new Hardness(BuildersBlock.BUILDER.get(), 5F), new Hardness(BuildersBlock.FILLER.get(), 5F),
      new Hardness(BuildersBlock.ARCHITECT.get(), 5F), new Hardness(BuildersBlock.BLUEPRINT_LIBRARY.get(), 5F),
      new Hardness(BuildersBlock.QUARRY.get(), 10F), new Hardness(BuildersBlock.FRAME.get(), 0.5F))) {
      float actual = h.block().defaultBlockState().getDestroySpeed(helper.getLevel(), BlockPos.ZERO);
      check(actual == h.value(), h.block() + " must have hardness " + h.value() + ", has " + actual);
    }
    helper.succeed();
  }

  /** Original {@code TileEngineBase.isActive()} is always true: stored power still leaves after the fuel ran out. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void engineWithoutFuelStillSendsStoredPower(GameTestHelper helper) {
    BlockPos enginePos = new BlockPos(0, 1, 1);
    BlockPos receiverPos = new BlockPos(1, 1, 1);
    helper.setBlock(receiverPos, BuildersBlock.BUILDER.get().defaultBlockState());
    helper.setBlock(enginePos, EnergyBlocks.STONE_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.EAST));
    EngineBlockEntity engine = TestBlocks.be(helper, enginePos, EngineBlockEntity.class);
    EngineEnergyStorage<?> storage = (EngineEnergyStorage<?>) TestBlocks.req(
      engine.getCapability(ForgeCapabilities.ENERGY, Direction.WEST).resolve().orElse(null));
    storage.generateEnergy(5000, false);
    helper.setBlock(enginePos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    var receiver = TestBlocks.req(helper.getBlockEntity(receiverPos))
      .getCapability(ForgeCapabilities.ENERGY, Direction.WEST).resolve().orElseThrow();
    int start = receiver.getEnergyStored();
    helper.succeedWhen(() -> {
      check(!engine.isBurning(), "The engine has no fuel");
      helper.assertTrue(receiver.getEnergyStored() > start,
        "The stored power must reach the Builder, engine still holds " + engine.getEnergyStored());
    });
  }

  /** Forge 1.20.1 {@code onLivingAttack} returns true when the attack is allowed (1.7.10: when it was cancelled). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void playersCanDamageRobots(GameTestHelper helper) {
    RobotEntity robot = new RobotEntity(helper.getLevel(), RoboticsRedstoneRobots.ROBOT_LUMBERJACK.get());
    Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.5, 1.5));
    robot.setPos(at.x, at.y, at.z);
    robot.getBattery().receiveEnergy(RobotEntity.MAX_ENERGY, false);
    check(helper.getLevel().addFreshEntity(robot), "The robot must spawn");
    Player player = helper.makeMockPlayer();
    int before = robot.getBattery().getEnergyStored();
    check(robot.hurt(helper.getLevel().damageSources().playerAttack(player), 1F), "A player hit must hurt the robot");
    int lost = before - robot.getBattery().getEnergyStored();
    check(lost == 2600, "One damage point drains 2600 RF without armour, drained " + lost);

    // Original: each armour piece multiplies by 2 / (2 + defence); an iron helmet (2) halves it.
    robot.getWearables().add(new ItemStack(Items.IRON_HELMET));
    before = robot.getBattery().getEnergyStored();
    robot.invulnerableTime = 0;
    robot.hurt(helper.getLevel().damageSources().playerAttack(player), 1F);
    lost = before - robot.getBattery().getEnergyStored();
    check(lost == 1300, "An iron helmet halves the drain to 1300 RF, drained " + lost);
    robot.discard();
    helper.succeed();
  }

  /** {@code /robot} is not in the original; it needs permission level 2. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void robotCommandNeedsPermission(GameTestHelper helper) {
    var node = RobotCommands.command().build();
    var source = helper.getLevel().getServer().createCommandSourceStack();
    check(!node.canUse(source.withPermission(0)), "A normal player must not use /robot");
    check(node.canUse(source.withPermission(2)), "A game master can use /robot");
    helper.succeed();
  }

  /** Original {@code BlockConstructionMarker}: one blueprint at a time, taken back by sneaking with an empty hand. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 40)
  public void constructionMarkerKeepsAndReturnsItsBlueprint(GameTestHelper helper) {
    clearItems(helper, CENTER);
    helper.setBlock(CENTER, BuildersBlock.CONSTRUCTION_MARKER.get().defaultBlockState());
    ConstructionMarkerBlockEntity marker = TestBlocks.be(helper, CENTER, ConstructionMarkerBlockEntity.class);
    Player player = helper.makeMockPlayer();
    BlockState state = helper.getBlockState(CENTER);
    BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(CENTER)), Direction.UP, helper.absolutePos(CENTER), false);

    ItemStack first = new ItemStack(BuildersItems.BLUEPRINT_STANDARD.get());
    first.setHoverName(net.minecraft.network.chat.Component.literal("first"));
    player.setItemInHand(InteractionHand.MAIN_HAND, first);
    state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    check(marker.hasBlueprint() && player.getMainHandItem().isEmpty(), "The marker takes the first blueprint");

    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildersItems.BLUEPRINT_STANDARD.get()));
    state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    check(!player.getMainHandItem().isEmpty(), "A second blueprint stays in the hand");
    check(marker.getBlueprint().getHoverName().getString().equals("first"), "The first blueprint is kept");

    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    player.setShiftKeyDown(true);
    state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    check(!marker.hasBlueprint(), "Sneaking with an empty hand takes the blueprint back");
    check(itemsAround(helper, CENTER).stream().anyMatch(e -> e.getItem().getHoverName().getString().equals("first")),
      "The blueprint is dropped");
    clearItems(helper, CENTER);
    helper.succeed();
  }

  /** Original {@code TileRequester.isItemValidForSlot}: only the requested item fits a slot. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void requesterOnlyAcceptsRequestedItems(GameTestHelper helper) {
    helper.setBlock(CENTER, RoboticsBlocks.REQUESTER.get().defaultBlockState());
    RequesterBlockEntity requester = TestBlocks.be(helper, CENTER, RequesterBlockEntity.class);
    requester.setRequest(0, new ItemStack(Items.COBBLESTONE, 16));
    check(requester.canPlaceItem(0, new ItemStack(Items.COBBLESTONE)), "The requested item fits");
    check(!requester.canPlaceItem(0, new ItemStack(Items.DIRT)), "Another item does not fit a requested slot");
    check(!requester.canPlaceItem(1, new ItemStack(Items.COBBLESTONE)), "Nothing fits a slot without a request");
    var handler = requester.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve();
    handler.ifPresent(h -> check(h.insertItem(1, new ItemStack(Items.DIRT), true).getCount() == 1,
      "Pipes and hoppers follow the same rule"));
    helper.succeed();
  }

  /** Original {@code ResourceIdBlock}: a side-less reservation (UNKNOWN) stays side-less after a reload. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void blockReservationSurvivesReload(GameTestHelper helper) {
    ResourceIdBlock id = new ResourceIdBlock(new BlockPos(3, 4, 5));
    CompoundTag tag = new CompoundTag();
    id.writeToNBT(tag);
    ResourceIdBlock loaded = ResourceId.load(tag);
    check(loaded != null && loaded.equals(new ResourceIdBlock(new BlockPos(3, 4, 5))),
      "The reloaded reservation must equal a new side-less one, got side " + (loaded == null ? null : loaded.side));
    ResourceIdBlock sided = new ResourceIdBlock(new BlockPos(3, 4, 5));
    sided.side = Direction.DOWN;
    CompoundTag sidedTag = new CompoundTag();
    sided.writeToNBT(sidedTag);
    check(sided.equals(ResourceId.load(sidedTag)), "A reservation with a side keeps it");
    helper.succeed();
  }
}
