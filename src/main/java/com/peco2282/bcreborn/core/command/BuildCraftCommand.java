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
package com.peco2282.bcreborn.core.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.peco2282.bcreborn.BCRebornCore;
import com.peco2282.bcreborn.common.utils.BCFakePlayer;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.ModList;

/**
 * Original {@code /buildcraft} (alias {@code /bc}): {@code version} prints the mod and Minecraft versions, and
 * {@code op} / {@code deop} (server admins) give or take operator rights from the BuildCraft fake player that
 * machines and robots act as. The original {@code changelog} fetched the changelog from the web and is left out.
 */
public final class BuildCraftCommand {
  /** Original PermLevel.SERVER_ADMIN. */
  public static final int SERVER_ADMIN = 3;

  private BuildCraftCommand() {
  }

  public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
    LiteralCommandNode<CommandSourceStack> root = dispatcher.register(Commands.literal("buildcraft")
      .then(Commands.literal("version").executes(context -> {
        context.getSource().sendSuccess(() -> Component.translatable("command.bcreborn.version", version(),
          SharedConstants.getCurrentVersion().getName()), false);
        return 1;
      }))
      .then(Commands.literal("op").requires(source -> source.hasPermission(SERVER_ADMIN)).executes(context -> {
        context.getSource().getServer().getPlayerList().op(BCFakePlayer.GAME_PROFILE);
        context.getSource().sendSuccess(() -> Component.translatable("commands.op.success", BCFakePlayer.GAME_PROFILE.getName()), true);
        return 1;
      }))
      .then(Commands.literal("deop").requires(source -> source.hasPermission(SERVER_ADMIN)).executes(context -> {
        context.getSource().getServer().getPlayerList().deop(BCFakePlayer.GAME_PROFILE);
        context.getSource().sendSuccess(() -> Component.translatable("commands.deop.success", BCFakePlayer.GAME_PROFILE.getName()), true);
        return 1;
      })));
    dispatcher.register(LiteralArgumentBuilder.<CommandSourceStack>literal("bc").redirect(root));
  }

  /** The version of the core module. */
  public static String version() {
    return ModList.get().getModContainerById(BCRebornCore.MODID)
      .map(container -> container.getModInfo().getVersion().toString()).orElse("?");
  }
}
