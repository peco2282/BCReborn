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
package com.peco2282.bcreborn.common.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * The client player and game mode for screens. Vanilla declares them nullable because they are absent on the title
 * screen; a container screen only exists in a world, so they are always there.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientAccess {
  private ClientAccess() {
  }

  public static LocalPlayer player() {
    LocalPlayer player = Minecraft.getInstance().player;
    if (player == null) throw new IllegalStateException("No client player outside a world");
    return player;
  }

  public static MultiPlayerGameMode gameMode() {
    MultiPlayerGameMode gameMode = Minecraft.getInstance().gameMode;
    if (gameMode == null) throw new IllegalStateException("No game mode outside a world");
    return gameMode;
  }
}
