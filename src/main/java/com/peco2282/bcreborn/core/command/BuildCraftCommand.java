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

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.peco2282.bcreborn.BCRebornCore;
import com.peco2282.bcreborn.common.utils.BCFakePlayer;
import net.minecraft.SharedConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.ModList;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Original {@code /buildcraft} (alias {@code /bc}): {@code version} prints the mod and Minecraft versions, and
 * {@code op} / {@code deop} (server admins) give or take operator rights from the BuildCraft fake player that
 * machines and robots act as. {@code help} (or no sub-command) lists them. The original {@code changelog} fetched the changelog from the web and is left out.
 */
public final class BuildCraftCommand {
  /** Original PermLevel.SERVER_ADMIN. */
  public static final int SERVER_ADMIN = 3;

  /** The sub-commands with the permission level each needs, in the order the help lists them. */
  private static final Map<String, Integer> SUB_COMMANDS = new LinkedHashMap<>();

  static {
    SUB_COMMANDS.put("version", 0);
    SUB_COMMANDS.put("op", SERVER_ADMIN);
    SUB_COMMANDS.put("deop", SERVER_ADMIN);
  }

  private BuildCraftCommand() {
  }

  public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
    LiteralCommandNode<CommandSourceStack> root = dispatcher.register(Commands.literal("buildcraft")
      .executes(context -> list(context.getSource()))
      .then(Commands.literal("help").executes(context -> list(context.getSource()))
        .then(Commands.argument("command", StringArgumentType.word())
          .suggests((context, builder) -> SharedSuggestionProvider.suggest(SUB_COMMANDS.keySet(), builder))
          .executes(context -> help(context.getSource(), StringArgumentType.getString(context, "command")))))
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
    dispatcher.register(LiteralArgumentBuilder.<CommandSourceStack>literal("bc")
      .executes(context -> list(context.getSource())).redirect(root));
  }

  /** Original {@code CommandHelpers.printHelp()} of the root command: what it is for and the sub-commands. */
  private static int list(CommandSourceStack source) {
    source.sendSuccess(() -> Component.translatable("command.buildcraft.buildcraft.help"), false);
    source.sendSuccess(() -> Component.translatable("command.buildcraft.aliases", "bc").withStyle(ChatFormatting.GRAY), false);
    source.sendSuccess(() -> Component.translatable("command.buildcraft.buildcraft.format", "buildcraft").withStyle(ChatFormatting.GRAY), false);
    source.sendSuccess(() -> Component.translatable("command.buildcraft.list"), false);
    for (String name : SUB_COMMANDS.keySet()) {
      source.sendSuccess(() -> Component.translatable("command.buildcraft.buildcraft." + name + ".desc", name), false);
    }
    return SUB_COMMANDS.size();
  }

  private static int help(CommandSourceStack source, String name) {
    Integer permission = SUB_COMMANDS.get(name);
    if (permission == null) {
      source.sendFailure(Component.translatable("command.buildcraft.help", "/buildcraft help"));
      return 0;
    }
    source.sendSuccess(() -> Component.translatable("command.buildcraft.buildcraft." + name + ".help"), false);
    source.sendSuccess(() -> Component.translatable("command.buildcraft.buildcraft." + name + ".format", "buildcraft " + name)
      .withStyle(ChatFormatting.GRAY), false);
    source.sendSuccess(() -> Component.translatable("command.buildcraft.permlevel", permission).withStyle(ChatFormatting.GRAY), false);
    return 1;
  }

  /** The version of the core module. */
  public static String version() {
    return ModList.get().getModContainerById(BCRebornCore.MODID)
      .map(container -> container.getModInfo().getVersion().toString()).orElse("?");
  }
}
