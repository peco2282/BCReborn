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
import com.peco2282.bcreborn.common.utils.BCFakePlayer;
import com.peco2282.bcreborn.factory.PumpDimensionList;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeToolTips;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The original pipe tooltips, /buildcraft command and pump dimension list (ROADMAP 6-2). */
@GameTestHolder(BCRebornTransport.MODID)
public class OriginalExtrasGameTests {
  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void pipeTooltipsFollowTheOriginal(GameTestHelper helper) {
    check(helper, PipeToolTips.className(PipeType.ITEM, PipeMaterial.WOOD).equals("PipeItemsWood")
        && PipeToolTips.className(PipeType.FLUID, PipeMaterial.EMERALD).equals("PipeFluidsEmerald")
        && PipeToolTips.className(PipeType.ENERGY, PipeMaterial.IRON).equals("PipePowerIron")
        && PipeToolTips.className(PipeType.STRUCTURE, PipeMaterial.COBBLESTONE).equals("PipeStructureCobblestone"),
      "The keys keep the original pipe class names");
    Map<String, String> lang = Map.of(
      "tip.PipeItemsCobblestone", "Basic pipe, high drag\nWon't connect to Stone or Quartz",
      "tip.PipePowerIron", "Selectable Limiter Pipe",
      "tip.shift.PipePowerIron", "Change the limit with a wrench or gates");
    List<String> cobble = PipeToolTips.lines(PipeType.ITEM, PipeMaterial.COBBLESTONE, false, lang::get, lang::containsKey);
    check(helper, cobble.equals(List.of("Basic pipe, high drag", "Won't connect to Stone or Quartz")),
      "A tip splits into lines, and item pipes show no number, got " + cobble);
    List<String> iron = PipeToolTips.lines(PipeType.ENERGY, PipeMaterial.IRON, false, lang::get, lang::containsKey);
    check(helper, iron.equals(List.of("Selectable Limiter Pipe", PipeMaterial.IRON.getEnergyTransferRate() + " RF/t")),
      "A power pipe shows what it carries, got " + iron);
    List<String> ironShift = PipeToolTips.lines(PipeType.ENERGY, PipeMaterial.IRON, true, lang::get, lang::containsKey);
    check(helper, ironShift.size() == 3 && ironShift.get(2).equals("Change the limit with a wrench or gates"),
      "Shift adds the shift tip, got " + ironShift);
    List<String> fluid = PipeToolTips.lines(PipeType.FLUID, PipeMaterial.GOLD, false, lang::get, lang::containsKey);
    check(helper, fluid.equals(List.of(PipeMaterial.GOLD.getFluidTransferRate() + " mB/t")),
      "A fluid pipe without a tip still shows its rate, got " + fluid);
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void pumpDimensionListFollowsTheOriginal(GameTestHelper helper) {
    PumpDimensionList standard = new PumpDimensionList(PumpDimensionList.DEFAULT);
    check(helper, standard.isFluidAllowed(Fluids.LAVA, Level.NETHER) && standard.isFluidAllowed(Fluids.WATER, Level.OVERWORLD),
      "The default allows everything");
    PumpDimensionList noNetherLava = new PumpDimensionList("+/*/*,-/-1/Lava");
    check(helper, !noNetherLava.isFluidAllowed(Fluids.LAVA, Level.NETHER), "-/-1/Lava forbids lava in the nether");
    check(helper, noNetherLava.isFluidAllowed(Fluids.LAVA, Level.OVERWORLD) && noNetherLava.isFluidAllowed(Fluids.WATER, Level.NETHER),
      "It forbids nothing else");
    PumpDimensionList overworldOnly = new PumpDimensionList("+/minecraft:overworld/*");
    check(helper, overworldOnly.isFluidAllowed(Fluids.WATER, Level.OVERWORLD) && !overworldOnly.isFluidAllowed(Fluids.WATER, Level.END),
      "Dimension ids work, and nothing matching means no");
    PumpDimensionList laterWins = new PumpDimensionList("-/*/minecraft:water,+/0/water");
    check(helper, laterWins.isFluidAllowed(Fluids.WATER, Level.OVERWORLD) && !laterWins.isFluidAllowed(Fluids.WATER, Level.NETHER),
      "Later entries are checked first");
    boolean threw = false;
    try {
      new PumpDimensionList("*/0/water");
    } catch (IllegalArgumentException e) {
      threw = true;
    }
    check(helper, threw, "An entry must start with +/ or -/");
    check(helper, PumpDimensionList.current("nonsense").isFluidAllowed(Fluids.LAVA, Level.NETHER),
      "A malformed setting falls back to the default");
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void buildcraftCommandRunsItsSubCommands(GameTestHelper helper) {
    var server = helper.getLevel().getServer();
    List<Component> messages = new ArrayList<>();
    CommandSource sink = new CommandSource() {
      @Override
      public void sendSystemMessage(Component component) {
        messages.add(component);
      }

      @Override
      public boolean acceptsSuccess() {
        return true;
      }

      @Override
      public boolean acceptsFailure() {
        return true;
      }

      @Override
      public boolean shouldInformAdmins() {
        return false;
      }
    };
    CommandSourceStack admin = new CommandSourceStack(sink, Vec3.ZERO, Vec2.ZERO, helper.getLevel(), 4, "test",
      Component.literal("test"), server, null);
    server.getCommands().performPrefixedCommand(admin, "buildcraft version");
    check(helper, messages.stream().anyMatch(m -> m.getString().contains("command.bcreborn.version") || m.getString().contains("BCReborn")),
      "/buildcraft version must answer, got " + messages);
    server.getCommands().performPrefixedCommand(admin, "buildcraft op");
    check(helper, server.getPlayerList().isOp(BCFakePlayer.GAME_PROFILE), "/buildcraft op makes the BuildCraft player an operator");
    server.getCommands().performPrefixedCommand(admin, "bc deop");
    check(helper, !server.getPlayerList().isOp(BCFakePlayer.GAME_PROFILE), "/bc deop (the alias) takes it back");
    CommandSourceStack player = admin.withPermission(0);
    server.getCommands().performPrefixedCommand(player, "buildcraft op");
    check(helper, !server.getPlayerList().isOp(BCFakePlayer.GAME_PROFILE), "Only server admins may use op");
    helper.succeed();
  }
}
