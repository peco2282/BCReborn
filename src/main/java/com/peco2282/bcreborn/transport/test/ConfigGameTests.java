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
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The config keys that were defined but never read (ROADMAP 8-3 item 10), at their default values. */
@GameTestHolder(BCRebornTransport.MODID)
public class ConfigGameTests {

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void configDefaultsKeepTheOriginalValues(GameTestHelper helper) {
    check(helper, com.peco2282.bcreborn.transport.pipe.PipeMaterial.WOOD.getFluidTransferRate() == 10
      && com.peco2282.bcreborn.transport.pipe.PipeMaterial.GOLD.getFluidTransferRate() == 80, "baseFluidRate 10 keeps the pipe rates");
    check(helper, com.peco2282.bcreborn.common.block.entity.MarkerBlockEntity.markerRange() == 64, "markerRange is 64");
    check(helper, !com.peco2282.bcreborn.transport.item.FacadeItem.isBlockBlacklisted(Blocks.STONE), "No facade is blacklisted by default");
    check(helper, !com.peco2282.bcreborn.transport.recipes.FacadeCraftingRecipe.enabled(), "Facades are assembled, not crafted, by default");
    check(helper, com.peco2282.bcreborn.common.blueprint.SchematicRegistry.INSTANCE.isAllowedForBuilding(Blocks.STONE.defaultBlockState()),
      "Nothing is excluded from building by default");
    var gate = com.peco2282.bcreborn.api.recipes.BuildcraftRecipeRegistry.assembly()
      .getRecipe(net.minecraft.resources.ResourceLocation.parse("bcrebornsilicon:iron_gate"));
    check(helper, gate != null && gate.energy() == 200000, "gateCostMultiplier 1 keeps 200000 RF for an iron gate");
    helper.setBlock(new BlockPos(1, 1, 1), com.peco2282.bcreborn.factory.FactoryBlocks.PUMP.get());
    var pump = TestBlocks.be(helper, new BlockPos(1, 1, 1), com.peco2282.bcreborn.factory.block.entity.PumpBlockEntity.class);
    check(helper, pump.canConnectRedstoneEngine(Direction.UP), "Redstone engines drive pumps unless pumpsNeedRealPower");
    var pipe = com.peco2282.bcreborn.transport.TransportBlocks.get(com.peco2282.bcreborn.transport.pipe.PipeType.ITEM,
      com.peco2282.bcreborn.transport.pipe.PipeMaterial.COBBLESTONE).get().defaultBlockState();
    var player = helper.makeMockPlayer();
    float progress = pipe.getDestroyProgress(player, helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)));
    check(helper, progress > 0 && progress < 1, "A pipe (hardness 0.25) is no longer broken instantly, progress " + progress);
    helper.succeed();
  }
}
