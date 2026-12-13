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
import com.peco2282.bcreborn.common.utils.BlockUtils;
import com.peco2282.bcreborn.core.CoreConfig;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import com.peco2282.bcreborn.transport.pipe.TravelingItem;
import com.peco2282.bcreborn.transport.pipe.behaviour.ItemPipeBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** Behaviour and values of the original 7.1.x (docs/original-comparison.md P2). */
@GameTestHolder(BCRebornTransport.MODID)
public class OriginalBehaviourGameTests {
  private static final BlockPos CENTER = new BlockPos(1, 1, 1);

  private static void check(boolean condition, String message) {
    if (!condition) throw new GameTestAssertException(message);
  }

  private static PipeBlockEntity placePipe(GameTestHelper helper, BlockPos pos, PipeType type, PipeMaterial material) {
    BlockState state = TransportBlocks.get(type, material).get().defaultBlockState();
    helper.setBlock(pos, Block.updateFromNeighbourShapes(state, helper.getLevel(), helper.absolutePos(pos)));
    return TestBlocks.be(helper, pos, PipeBlockEntity.class);
  }

  /** Original BlockUtils.computeBlockBreakEnergy: BREAK_ENERGY * multiplier * (hardness + 1) * 2. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void blockBreakEnergyFollowsTheOriginalFormula(GameTestHelper helper) {
    helper.setBlock(CENTER, Blocks.STONE.defaultBlockState());
    double mult = CoreConfig.getMiningUsageMultiplier();
    int stone = BlockUtils.computeBlockBreakEnergy(helper.getLevel(), helper.absolutePos(CENTER));
    check(stone == (int) Math.floor(160 * mult * (1.5 + 1) * 2), "Stone costs 800 RF at multiplier 1, got " + stone);
    helper.setBlock(CENTER, Blocks.TORCH.defaultBlockState());
    int torch = BlockUtils.computeBlockBreakEnergy(helper.getLevel(), helper.absolutePos(CENTER));
    check(torch > 0, "A hardness-0 block is not free, got " + torch);
    helper.succeed();
  }

  /** Original TileAbstractBuilder: RFBattery(30720, 1000, 0); TileQuarry.hasWork(). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void builderBatteriesAndQuarryWork(GameTestHelper helper) {
    for (Block block : new Block[]{BuildersBlock.BUILDER.get(), BuildersBlock.FILLER.get()}) {
      helper.setBlock(CENTER, block.defaultBlockState());
      var machine = TestBlocks.be(helper, CENTER, com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity.class);
      var battery = TestBlocks.req(machine.getBattery());
      check(battery.getMaxEnergyStored() == 30720, block + " holds 30720 RF, holds " + battery.getMaxEnergyStored());
      battery.receiveEnergy(1000, false);
      check(battery.extractEnergy(1000, false) == 0, block + ": nothing can be pulled out");
    }
    helper.setBlock(CENTER, BuildersBlock.QUARRY.get().defaultBlockState());
    check(TestBlocks.be(helper, CENTER, com.peco2282.bcreborn.api.tiles.IHasWork.class).hasWork(), "A new Quarry has work");
    helper.succeed();
  }

  /** Original AdjustSpeed handlers: Quartz, Lapis and Daizuli slow down by 0.0025, Sandstone by the default 0.01. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void itemPipeSlowdowns(GameTestHelper helper) {
    record Case(PipeMaterial material, float expected) {
    }
    for (Case c : List.of(new Case(PipeMaterial.QUARTZ, 0.0975f), new Case(PipeMaterial.LAPIS, 0.0975f),
      new Case(PipeMaterial.DAIZULI, 0.0975f), new Case(PipeMaterial.SANDSTONE, 0.09f))) {
      PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, c.material());
      TravelingItem item = new TravelingItem(new ItemStack(Items.FLINT), Direction.WEST, 0.1f);
      ((ItemPipeBehaviour) pipe.getBehaviour()).adjustSpeed(pipe, item);
      check(Math.abs(item.getSpeed() - c.expected()) < 1e-5, c.material() + ": 0.1 must become " + c.expected() + ", got " + item.getSpeed());
    }
    helper.succeed();
  }

  /** Original PipeItemsDiamond: a clean filter matches a damaged tool (damage and NBT are ignored). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void diamondFilterIgnoresDamage(GameTestHelper helper) {
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.DIAMOND);
    pipe.getFilter(Direction.EAST).setItem(0, new ItemStack(Items.IRON_PICKAXE));
    ItemStack damaged = new ItemStack(Items.IRON_PICKAXE);
    damaged.setDamageValue(100);
    List<Direction> destinations = new ArrayList<>(List.of(Direction.EAST, Direction.WEST));
    ((ItemPipeBehaviour) pipe.getBehaviour()).filterDestinations(pipe, new TravelingItem(damaged, Direction.NORTH), destinations);
    check(destinations.equals(List.of(Direction.EAST)), "The damaged pickaxe goes to the pickaxe side, got " + destinations);
    List<Direction> others = new ArrayList<>(List.of(Direction.EAST, Direction.WEST));
    ((ItemPipeBehaviour) pipe.getBehaviour()).filterDestinations(pipe, new TravelingItem(new ItemStack(Items.DIRT), Direction.NORTH), others);
    check(others.equals(List.of(Direction.WEST)), "Unmatched items avoid filtered sides, got " + others);
    helper.succeed();
  }

  /** Original PipeItemsIron: only the output is open; a full output means the item is dropped, not shuttled. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void ironPipeDropsItemsWhenTheOutputIsFull(GameTestHelper helper) {
    BlockPos abs = helper.absolutePos(CENTER);
    helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1.5)).forEach(ItemEntity::discard);
    helper.setBlock(CENTER.east(), Blocks.CHEST.defaultBlockState());
    var chest = TestBlocks.be(helper, CENTER.east(), net.minecraft.world.level.block.entity.ChestBlockEntity.class);
    for (int i = 0; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.DIRT, 64));
    PipeBlockEntity pipe = placePipe(helper, CENTER, PipeType.ITEM, PipeMaterial.IRON);
    pipe.setIronPipeOutput(Direction.EAST);
    pipe.injectItem(new ItemStack(Items.FLINT), Direction.WEST);
    helper.succeedWhen(() -> {
      helper.assertTrue(pipe.getTravelingItems().isEmpty(), "The item must not stay in the pipe");
      helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1.5)).stream()
        .anyMatch(e -> e.getItem().is(Items.FLINT)), "The item must be dropped");
    });
  }
}
