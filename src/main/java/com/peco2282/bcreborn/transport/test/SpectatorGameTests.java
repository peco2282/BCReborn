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
import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.common.block.BuildCraftBlock;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** What a player in spectator mode can do with the machines. */
@GameTestHolder(BCRebornTransport.MODID)
public class SpectatorGameTests {
  private static final BlockPos MACHINE = new BlockPos(1, 1, 1);

  /**
   * Vanilla opens a spectator's screen from {@code getMenuProvider}, without the block position that the client menus
   * read; no machine may offer a menu that way.
   */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void spectatorsOpenNoMachineScreen(GameTestHelper helper) {
    var level = helper.getLevel();
    var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "SpectatorTest"));
    player.gameMode.changeGameModeForPlayer(GameType.SPECTATOR);
    BlockPos pos = helper.absolutePos(MACHINE);
    BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    int machines = 0;
    for (Block block : ForgeRegistries.BLOCKS) {
      if (!(block instanceof BuildCraftBlock machine)
        || !(machine.newBlockEntity(pos, block.defaultBlockState()) instanceof MenuProvider)) continue;
      machines++;
      helper.setBlock(MACHINE, block);
      InteractionResult result = player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
      if (result != InteractionResult.PASS) {
        throw new GameTestAssertException("A spectator must not open " + ForgeRegistries.BLOCKS.getKey(block) + ", got " + result);
      }
      helper.setBlock(MACHINE, Blocks.AIR);
    }
    if (machines < 10) throw new GameTestAssertException("The machines with a screen must be checked, found " + machines);
    helper.succeed();
  }
}
