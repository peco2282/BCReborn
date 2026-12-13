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
import com.peco2282.bcreborn.builders.BuildersItems;
import com.peco2282.bcreborn.common.data.tag.CommonItemTags;
import com.peco2282.bcreborn.core.CoreBlocks;
import com.peco2282.bcreborn.core.CoreItems;
import com.peco2282.bcreborn.factory.FactoryBlocks;
import com.peco2282.bcreborn.robotics.RoboticsBlocks;
import com.peco2282.bcreborn.robotics.RoboticsItems;
import com.peco2282.bcreborn.silicon.SiliconBlocks;
import com.peco2282.bcreborn.silicon.SiliconItems;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.TransportItems;
import com.peco2282.bcreborn.transport.pipe.PipeGlassColor;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The crafting recipes of the original 7.1.x {@code loadRecipes()} methods (docs/original-comparison.md P1). */
@GameTestHolder(BCRebornTransport.MODID)
public class RecipeParityGameTests {
  private static final ItemLike _0 = Items.AIR;

  private static void check(boolean condition, String message) {
    if (!condition) throw new GameTestAssertException(message);
  }

  private static void crafts(GameTestHelper helper, ItemLike expected, int count, ItemLike... grid) {
    ItemStack result = RecipeGameTests.craft(helper, grid);
    check(result.is(expected.asItem()) && result.getCount() == count,
      "Expected " + count + " " + expected.asItem() + ", got " + result);
  }

  private static Item pipe(PipeType type, PipeMaterial material) {
    return TransportBlocks.get(type, material).get().asItem();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void itemPipesUseMaterialGlassMaterial(GameTestHelper helper) {
    crafts(helper, pipe(PipeType.ITEM, PipeMaterial.WOOD), 8, Items.BIRCH_PLANKS, Items.GLASS, Items.BIRCH_PLANKS);
    check(RecipeGameTests.craft(helper, Items.GLASS, Items.OAK_PLANKS, Items.GLASS).isEmpty(), "Glass-material-glass is not a recipe");
    crafts(helper, pipe(PipeType.ITEM, PipeMaterial.QUARTZ), 8, Items.QUARTZ_BLOCK, Items.GLASS, Items.QUARTZ_BLOCK);
    crafts(helper, pipe(PipeType.ITEM, PipeMaterial.LAPIS), 8, Items.LAPIS_BLOCK, Items.GLASS, Items.LAPIS_BLOCK);
    crafts(helper, pipe(PipeType.ITEM, PipeMaterial.CLAY), 8, Items.CLAY, Items.GLASS, Items.CLAY);
    crafts(helper, pipe(PipeType.ITEM, PipeMaterial.VOID), 8, Items.BLACK_DYE, Items.GLASS, Items.REDSTONE);
    crafts(helper, pipe(PipeType.ITEM, PipeMaterial.DAIZULI), 8, Items.LAPIS_BLOCK, Items.GLASS, Items.DIAMOND);
    crafts(helper, pipe(PipeType.ITEM, PipeMaterial.EMZULI), 8, Items.LAPIS_BLOCK, Items.GLASS, Items.EMERALD);
    crafts(helper, pipe(PipeType.ITEM, PipeMaterial.STRIPES), 8, CoreItems.GOLD_GEAR.get(), Items.GLASS, CoreItems.GOLD_GEAR.get());
    check(PipeGlassColor.get(RecipeGameTests.craft(helper, Items.STONE, Items.GLASS, Items.STONE)) == null, "Clear glass gives a clear pipe");
    helper.succeed();
  }

  /** Original buildPipe: stained glass gives a stained pipe, and the conversions keep the colour. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void stainedGlassMakesStainedPipes(GameTestHelper helper) {
    ItemStack red = RecipeGameTests.craft(helper, Items.STONE, Items.RED_STAINED_GLASS, Items.STONE);
    check(red.is(pipe(PipeType.ITEM, PipeMaterial.STONE)) && red.getCount() == 8 && PipeGlassColor.get(red) == DyeColor.RED,
      "Red stained glass must give 8 red stone pipes, got " + red + " " + red.getTag());
    ItemStack structure = RecipeGameTests.craft(helper, Items.COBBLESTONE, Items.BLUE_STAINED_GLASS, Items.COBBLESTONE);
    check(structure.is(pipe(PipeType.STRUCTURE, PipeMaterial.COBBLESTONE)) && PipeGlassColor.get(structure) == DyeColor.BLUE,
      "Stained glass makes stained structure pipes, got " + structure);

    ItemStack redPipe = red.copyWithCount(1);
    ItemStack fluid = RecipeGameTests.craft(helper, redPipe, new ItemStack(TransportItems.PIPE_SEALANT.get()));
    check(fluid.is(pipe(PipeType.FLUID, PipeMaterial.STONE)) && PipeGlassColor.get(fluid) == DyeColor.RED,
      "Sealant keeps the glass colour, got " + fluid + " " + fluid.getTag());
    ItemStack back = RecipeGameTests.craft(helper, fluid);
    check(back.is(pipe(PipeType.ITEM, PipeMaterial.STONE)) && PipeGlassColor.get(back) == DyeColor.RED,
      "Crafting back keeps the glass colour, got " + back);
    ItemStack power = RecipeGameTests.craft(helper, redPipe, new ItemStack(Items.REDSTONE));
    check(power.is(pipe(PipeType.ENERGY, PipeMaterial.STONE)) && PipeGlassColor.get(power) == DyeColor.RED,
      "Redstone keeps the glass colour, got " + power);
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void siliconTablesNeedObsidianAndChipsets(GameTestHelper helper) {
    ItemLike o = Items.OBSIDIAN, r = Items.REDSTONE, d = Items.DIAMOND, chip = SiliconItems.REDSTONE_CHIPSET.get();
    crafts(helper, SiliconBlocks.LASER.get(), 1, o, r, r, d, d, r, o, r, r);
    crafts(helper, SiliconBlocks.LASER.get(), 1, r, r, o, r, d, d, r, r, o);
    crafts(helper, SiliconBlocks.LASER.get(), 1, r, r, r, r, d, r, o, d, o);
    crafts(helper, SiliconBlocks.LASER.get(), 1, o, d, o, r, d, r, r, r, r);
    crafts(helper, SiliconBlocks.ASSEMBLY_TABLE.get(), 1, o, d, o, o, r, o, o, CoreItems.DIAMOND_GEAR.get(), o);
    crafts(helper, SiliconBlocks.ADVANCED_CRAFTING_TABLE.get(), 1, o, Items.CRAFTING_TABLE, o, o, Items.CHEST, o, o, chip, o);
    crafts(helper, SiliconBlocks.INTEGRATION_TABLE.get(), 1, o, Items.GOLD_INGOT, o, o, chip, o, o, CoreItems.DIAMOND_GEAR.get(), o);
    crafts(helper, SiliconBlocks.CHARGING_TABLE.get(), 1, o, r, o, o, chip, o, o, CoreItems.GOLD_GEAR.get(), o);
    crafts(helper, SiliconBlocks.PROGRAMMING_TABLE.get(), 1, o, Items.EMERALD, o, o, chip, o, o, CoreItems.DIAMOND_GEAR.get(), o);
    crafts(helper, SiliconBlocks.STAMPING_TABLE.get(), 1, o, Items.CRAFTING_TABLE, o, o, chip, o, o, CoreItems.GOLD_GEAR.get(), o);
    crafts(helper, SiliconBlocks.PACKAGER.get(), 1, _0, Items.IRON_INGOT, _0, Items.IRON_INGOT, Items.CRAFTING_TABLE, Items.IRON_INGOT, _0, Items.PISTON, _0);
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void roboticsRecipesMatchTheOriginal(GameTestHelper helper) {
    ItemLike i = Items.IRON_INGOT, p = Items.PAPER, r = Items.REDSTONE;
    crafts(helper, RoboticsItems.ROBOT.get(), 1, i, i, i, i, SiliconItems.REDSTONE_CRYSTAL.get(), i,
      SiliconItems.DIAMOND_CHIPSET.get(), _0, SiliconItems.DIAMOND_CHIPSET.get());
    crafts(helper, RoboticsItems.REDSTONE_BOARDS.get("clean").get(), 1, p, p, p, p, r, p, p, p, p);
    crafts(helper, RoboticsBlocks.ZONE_PLAN.get(), 1, i, r, i, CoreItems.GOLD_GEAR.get(), Items.MAP, CoreItems.GOLD_GEAR.get(),
      i, CoreItems.DIAMOND_GEAR.get(), i);
    crafts(helper, RoboticsBlocks.REQUESTER.get(), 1, i, Items.PISTON, i, CoreItems.IRON_GEAR.get(), Items.CHEST,
      CoreItems.IRON_GEAR.get(), i, r, i);
    crafts(helper, RoboticsItems.ROBOT_STATION.get(), 1, _0, _0, _0, _0, i, _0, i, SiliconItems.GOLD_CHIPSET.get(), i);
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 20)
  public void machineRecipesMatchTheOriginal(GameTestHelper helper) {
    ItemLike dg = CoreItems.DIAMOND_GEAR.get(), gg = CoreItems.GOLD_GEAR.get(), ig = CoreItems.IRON_GEAR.get();
    ItemLike i = Items.IRON_INGOT, r = Items.REDSTONE, b = Items.BLACK_DYE, y = Items.YELLOW_DYE, m = CoreBlocks.BLUE_MARKER.get();
    crafts(helper, BuildersBlock.QUARRY.get(), 1, ig, r, ig, gg, ig, gg, dg, Items.DIAMOND_PICKAXE, dg);
    check(RecipeGameTests.craft(helper, ig, r, ig, gg, ig, gg, Items.DIAMOND, Items.DIAMOND_PICKAXE, Items.DIAMOND).isEmpty(),
      "The Quarry needs diamond gears, not diamonds");
    crafts(helper, BuildersBlock.ARCHITECT.get(), 1, b, m, b, y, Items.CRAFTING_TABLE, y, dg, BuildersItems.BLUEPRINT_STANDARD.get(), dg);
    crafts(helper, BuildersBlock.BLUEPRINT_LIBRARY.get(), 1, i, ig, i, Items.BOOKSHELF, BuildersItems.BLUEPRINT_STANDARD.get(),
      Items.BOOKSHELF, i, r, i);
    crafts(helper, CoreBlocks.WOODEN_ENGINE.get(), 1, Items.OAK_PLANKS, Items.OAK_PLANKS, Items.OAK_PLANKS, _0, Items.GLASS, _0,
      CoreItems.WOODEN_GEAR.get(), Items.PISTON, CoreItems.WOODEN_GEAR.get());
    crafts(helper, FactoryBlocks.MINING_WELL.get(), 1, i, r, i, i, ig, i, i, Items.IRON_PICKAXE, i);
    // Forge tags: the stone gear is a gear, and gears are reachable by their forge:gears/<material> tag.
    check(new ItemStack(CoreItems.STONE_GEAR.get()).is(CommonItemTags.GEAR), "The stone gear is in bcreborn:gear");
    check(new ItemStack(CoreItems.STONE_GEAR.get()).is(CommonItemTags.GEARS_STONE)
      && new ItemStack(CoreItems.DIAMOND_GEAR.get()).is(CommonItemTags.GEARS), "Gears are in the forge:gears tags");
    helper.succeed();
  }
}
