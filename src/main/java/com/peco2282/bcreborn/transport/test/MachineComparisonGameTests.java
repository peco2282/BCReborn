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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import com.peco2282.bcreborn.common.block.EngineBlock;
import com.peco2282.bcreborn.common.block.entity.EngineBlockEntity;
import com.peco2282.bcreborn.energy.EnergyBlocks;
import com.peco2282.bcreborn.factory.FactoryBlocks;
import com.peco2282.bcreborn.factory.block.entity.MiningWellBlockEntity;
import com.peco2282.bcreborn.silicon.SiliconBlocks;
import com.peco2282.bcreborn.silicon.block.entity.ChargingTableBlockEntity;
import com.peco2282.bcreborn.silicon.block.entity.PackagerBlockEntity;
import com.peco2282.bcreborn.silicon.menu.ChargingTableMenu;
import com.peco2282.bcreborn.silicon.menu.PackagerMenu;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;

/** Differences to the original engines and machines found by the second comparison (2026-12-31). */
@GameTestHolder(BCRebornTransport.MODID)
public class MachineComparisonGameTests {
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

  /** Original TileEngineWithInventory: the fuel is saved, and drops with the engine. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void enginesKeepAndDropTheirFuel(GameTestHelper helper) {
    for (Block block : new Block[]{EnergyBlocks.STONE_ENGINE.get(), EnergyBlocks.IRON_ENGINE.get()}) {
      helper.setBlock(CENTER, block.defaultBlockState());
      EngineBlockEntity<?> engine = TestBlocks.be(helper, CENTER, EngineBlockEntity.class);
      ((Container) engine).setItem(0, new ItemStack(Items.COAL, 7));
      var copy = TestBlocks.req(engine.getType().create(engine.getBlockPos(), engine.getBlockState()));
      copy.load(engine.saveWithoutMetadata());
      check(((Container) copy).getItem(0).getCount() == 7, block + " must save its item");
      AABB area = new AABB(helper.absolutePos(CENTER)).inflate(2);
      helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
      helper.getLevel().destroyBlock(helper.absolutePos(CENTER), true);
      int coal = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).stream()
        .filter(e -> e.getItem().is(Items.COAL)).mapToInt(e -> e.getItem().getCount()).sum();
      check(coal == 7, block + " must drop its item, dropped " + coal);
    }
    helper.succeed();
  }

  /** Original TilePump is an IFluidHandler: fluid pipes connect to it. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void fluidPipesConnectToThePump(GameTestHelper helper) {
    helper.setBlock(CENTER, FactoryBlocks.PUMP.get().defaultBlockState());
    pipe(helper, CENTER.east(), PipeType.FLUID, PipeMaterial.WOOD);
    check(PipeBlock.isConnected(helper.getBlockState(CENTER.east()), Direction.WEST), "The fluid pipe must connect to the pump");
    helper.succeed();
  }

  /** Original canConnectEnergy(): a machine counts also while its battery is full. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void enginesStayOnAFullMachine(GameTestHelper helper) {
    helper.setBlock(CENTER, FactoryBlocks.MINING_WELL.get().defaultBlockState());
    var well = TestBlocks.be(helper, CENTER, MiningWellBlockEntity.class);
    helper.setBlock(CENTER.west(), EnergyBlocks.STONE_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.EAST));
    EngineBlockEntity<?> engine = TestBlocks.be(helper, CENTER.west(), EngineBlockEntity.class);
    check(engine.isPoweredTile(Direction.EAST), "The mining well takes power");
    well.getBattery().setEnergy(well.getBattery().getMaxEnergyStored());
    check(engine.isPoweredTile(Direction.EAST), "The engine must not turn away from a full machine");
    helper.succeed();
  }

  /** Original description packet: the stage of the engine reaches a client that starts to track it. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void engineStageIsInTheUpdateTag(GameTestHelper helper) {
    helper.setBlock(CENTER, EnergyBlocks.STONE_ENGINE.get().defaultBlockState());
    EngineBlockEntity<?> engine = TestBlocks.be(helper, CENTER, EngineBlockEntity.class);
    engine.energyStage = EngineBlockEntity.EnergyStage.OVERHEAT;
    var client = (EngineBlockEntity<?>) TestBlocks.req(engine.getType().create(engine.getBlockPos(), engine.getBlockState()));
    client.load(engine.getUpdateTag());
    check(client.getEnergyStage() == EngineBlockEntity.EnergyStage.OVERHEAT, "The client must see the overheated engine");
    helper.succeed();
  }

  /** Original SlotValidated in the machine screens. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 100)
  public void machineSlotsTakeOnlyWhatFits(GameTestHelper helper) {
    var player = helper.makeMockPlayer();
    helper.setBlock(CENTER, SiliconBlocks.PACKAGER.get().defaultBlockState());
    var packager = new PackagerMenu(0, player.getInventory(), TestBlocks.be(helper, CENTER, PackagerBlockEntity.class));
    check(!packager.getSlot(0).mayPlace(new ItemStack(Items.COBBLESTONE)), "The paper slot refuses cobblestone");
    check(packager.getSlot(0).mayPlace(new ItemStack(Items.PAPER)), "The paper slot takes paper");
    helper.setBlock(CENTER, SiliconBlocks.CHARGING_TABLE.get().defaultBlockState());
    var charging = new ChargingTableMenu(0, player.getInventory(), TestBlocks.be(helper, CENTER, ChargingTableBlockEntity.class));
    check(!charging.getSlot(0).mayPlace(new ItemStack(Items.COBBLESTONE)), "The charging slot refuses cobblestone");
    helper.succeed();
  }
}
