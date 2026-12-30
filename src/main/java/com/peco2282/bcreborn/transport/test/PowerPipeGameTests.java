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
import com.peco2282.bcreborn.common.block.EngineBlock;
import com.peco2282.bcreborn.energy.EnergyBlocks;
import com.peco2282.bcreborn.factory.FactoryBlocks;
import com.peco2282.bcreborn.factory.block.entity.RefineryBlockEntity;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The Sandstone and Emerald power pipes (original PipePowerSandstone / PipePowerEmerald): Sandstone carries power
 * between pipes only, Emerald takes power from engines like the wooden power pipe.
 */
@GameTestHolder(BCRebornTransport.MODID)
public class PowerPipeGameTests {
  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  private static void engine(GameTestHelper helper, BlockPos pos) {
    helper.setBlock(pos.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    helper.setBlock(pos, EnergyBlocks.CREATIVE_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, Direction.EAST));
  }

  private static void pipe(GameTestHelper helper, BlockPos pos, PipeMaterial material) {
    helper.setBlock(pos, TransportBlocks.get(PipeType.ENERGY, material).get().defaultBlockState());
  }

  /** A machine that only stores power (a mining well would dig out of the test area). */
  private static RefineryBlockEntity machine(GameTestHelper helper, BlockPos pos) {
    helper.setBlock(pos, FactoryBlocks.REFINERY.get().defaultBlockState());
    return TestBlocks.be(helper, pos, RefineryBlockEntity.class);
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void emeraldPowerPipeExtractsFromEngine(GameTestHelper helper) {
    check(helper, PipeMaterial.EMERALD.getEnergyTransferRate() == 2560 && PipeMaterial.SANDSTONE.getEnergyTransferRate() == 320,
      "Emerald carries 32 and Sandstone 4 times the cobblestone power pipe");
    engine(helper, new BlockPos(0, 1, 1));
    pipe(helper, new BlockPos(1, 1, 1), PipeMaterial.EMERALD);
    pipe(helper, new BlockPos(2, 1, 1), PipeMaterial.GOLD);
    RefineryBlockEntity machine = machine(helper, new BlockPos(2, 1, 2));
    helper.succeedWhen(() -> helper.assertTrue(machine.getEnergyStored() > 0,
      "An emerald power pipe must pass engine power on, the machine has " + machine.getEnergyStored()));
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void sandstonePowerPipeSkipsMachines(GameTestHelper helper) {
    // Engine -> wood -> sandstone -> gold (above) -> far machine; a second machine sits right beside the sandstone pipe.
    engine(helper, new BlockPos(0, 1, 1));
    pipe(helper, new BlockPos(1, 1, 1), PipeMaterial.WOOD);
    BlockPos sandstonePos = new BlockPos(2, 1, 1);
    pipe(helper, sandstonePos, PipeMaterial.SANDSTONE);
    pipe(helper, new BlockPos(2, 2, 1), PipeMaterial.GOLD);
    RefineryBlockEntity beside = machine(helper, new BlockPos(2, 1, 2));
    RefineryBlockEntity far = machine(helper, new BlockPos(2, 2, 0));
    PipeBlockEntity sandstone = TestBlocks.be(helper, sandstonePos, PipeBlockEntity.class);
    check(helper, !sandstone.canTransferEnergy(Direction.SOUTH) && sandstone.canTransferEnergy(Direction.WEST)
        && sandstone.canTransferEnergy(Direction.UP),
      "A sandstone power pipe joins pipes but not machines");
    check(helper, !sandstone.getCapability(ForgeCapabilities.ENERGY, Direction.SOUTH).isPresent(),
      "A sandstone power pipe offers no energy to a machine");
    helper.onEachTick(() -> {
      check(helper, !helper.getBlockState(sandstonePos).getValue(PipeBlock.PROPERTY_MAP.get(Direction.SOUTH)),
        "The sandstone pipe must not show an arm towards the machine");
      check(helper, beside.getEnergyStored() == 0,
        "The machine beside the sandstone pipe must get nothing, has " + beside.getEnergyStored());
    });
    helper.succeedWhen(() -> helper.assertTrue(far.getEnergyStored() > 0,
      "Power must cross the sandstone pipe to the gold pipe's machine, has " + far.getEnergyStored()));
  }

  /** Original PipePowerIron: only a wrench changes the limit, sneaking steps back, and the model follows it. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void ironPowerPipeLimitIsSetWithAWrench(GameTestHelper helper) {
    BlockPos pos = new BlockPos(1, 1, 1);
    pipe(helper, pos, PipeMaterial.IRON);
    PipeBlockEntity iron = TestBlocks.be(helper, pos, PipeBlockEntity.class);
    var player = helper.makeMockPlayer();
    var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
    BlockPos at = helper.absolutePos(pos);
    var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), Direction.UP, at, false);
    // Through the block, as a right click does: the block picks which behaviour method gets the click.
    Runnable click = () -> iron.getBlockState().use(helper.getLevel(), player, hand, hit);
    check(helper, iron.getIronPipeEnergyLimit() == 1280, "A new pipe carries 1280 RF/t");
    click.run();
    check(helper, iron.getIronPipeEnergyLimit() == 1280, "An empty hand must not change the limit");
    player.setItemInHand(hand, new net.minecraft.world.item.ItemStack(com.peco2282.bcreborn.core.CoreItems.WRENCH.get()));
    click.run();
    check(helper, iron.getIronPipeEnergyLimit() == 20, "After the highest limit comes the lowest, got " + iron.getIronPipeEnergyLimit());
    click.run();
    check(helper, iron.getIronPipeEnergyLimit() == 40, "A wrench must select the next limit, got " + iron.getIronPipeEnergyLimit());
    check(helper, iron.getModelData().get(PipeBlockEntity.POWER_MODE) == com.peco2282.bcreborn.api.transport.PowerMode.M4,
      "The model must get the limit");
    player.setShiftKeyDown(true);
    click.run();
    click.run();
    check(helper, iron.getIronPipeEnergyLimit() == 1280, "Sneak + wrench must step back, got " + iron.getIronPipeEnergyLimit());
    for (var mode : com.peco2282.bcreborn.api.transport.PowerMode.VALUES) {
      check(helper, BCRebornTransport.class.getResource("/assets/" + BCRebornTransport.MODID + "/textures/block/pipes/pipe_power_iron_"
        + mode.getSerializedName() + ".png") != null, "No texture for " + mode);
    }
    helper.succeed();
  }

  /**
   * A world reload builds a pipe through its block entity type: it must come back with the type the block uses,
   * or the client drops the synced data and the server gives it no ticker. Saves written before this was fixed
   * hold {@code item_pipe} for every reloaded pipe.
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void reloadedPipesKeepTheirKind(GameTestHelper helper) {
    BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
    TransportBlocks.pipesForEach((type, material, block) -> {
      if (block == null) return;
      var state = block.get().defaultBlockState();
      var placed = ((PipeBlock) block.get()).newBlockEntity(at, state);
      var saved = TestBlocks.req(placed).saveWithFullMetadata();
      for (String id : new String[]{saved.getString("id"), BCRebornTransport.MODID + ":item_pipe"}) {
        var tag = saved.copy();
        tag.putString("id", id);
        var loaded = (PipeBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(at, state, tag);
        check(helper, loaded != null && loaded.getType() == PipeBlockEntity.getBlockEntityType(type),
          type + " " + material + " saved as " + id + " must load with the " + type + " block entity type");
        check(helper, TestBlocks.req(loaded).getRuntime().type() == type && loaded.getRuntime().material() == material,
          type + " " + material + " saved as " + id + " must keep its type and material");
      }
    });
    helper.succeed();
  }

  /** {@code /buildcraft}, {@code /bc} and {@code /buildcraft help <command>} print the help. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void buildcraftCommandHasHelp(GameTestHelper helper) {
    var server = helper.getLevel().getServer();
    var source = server.createCommandSourceStack().withSuppressedOutput();
    check(helper, server.getCommands().performPrefixedCommand(source, "buildcraft") == 3, "The bare command lists three sub-commands");
    check(helper, server.getCommands().performPrefixedCommand(source, "bc") == 3, "So does the alias");
    check(helper, server.getCommands().performPrefixedCommand(source, "bc help op") == 1, "A sub-command has its own help");
    check(helper, server.getCommands().performPrefixedCommand(source, "buildcraft help nothing") == 0, "An unknown one has none");
    helper.succeed();
  }
}
