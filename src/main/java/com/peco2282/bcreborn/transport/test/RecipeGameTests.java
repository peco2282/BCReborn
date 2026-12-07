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
import com.peco2282.bcreborn.api.recipes.AssemblyRecipe;
import com.peco2282.bcreborn.api.recipes.BuildcraftRecipeRegistry;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.core.CoreItems;
import com.peco2282.bcreborn.silicon.SiliconBlocks;
import com.peco2282.bcreborn.silicon.SiliconItems;
import com.peco2282.bcreborn.silicon.block.entity.AssemblyTableBlockEntity;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.TransportItems;
import com.peco2282.bcreborn.transport.gates.GateDefinition;
import com.peco2282.bcreborn.transport.gates.ItemGate;
import com.peco2282.bcreborn.transport.item.FacadeItem;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import com.peco2282.bcreborn.transport.recipes.FacadeAssemblyRecipes;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The recipes that made fluid pipes, power pipes, gates and facades obtainable (ROADMAP 6-1): pipe sealant, the
 * shapeless pipe conversions and back, the gate, facade and list recipes of the Assembly Table.
 */
@GameTestHolder(BCRebornTransport.MODID)
public class RecipeGameTests {
  private static final BlockPos TABLE = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
  }

  /** The crafting grid result for the given items, or empty. */
  private static ItemStack craft(GameTestHelper helper, ItemLike... items) {
    ItemStack[] stacks = new ItemStack[items.length];
    for (int i = 0; i < items.length; i++) stacks[i] = new ItemStack(items[i]);
    return craft(helper, stacks);
  }

  private static ItemStack craft(GameTestHelper helper, ItemStack... items) {
    AbstractContainerMenu menu = new AbstractContainerMenu(null, -1) {
      @Override
      public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
      }

      @Override
      public boolean stillValid(Player player) {
        return true;
      }
    };
    TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
    for (int i = 0; i < items.length; i++) {
      grid.setItem(i, items[i]);
    }
    Optional<CraftingRecipe> recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel());
    return recipe.map(r -> r.assemble(grid, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void sealantAndPipeConversionsCraft(GameTestHelper helper) {
    ItemStack sealant = craft(helper, Items.GREEN_DYE);
    check(helper, sealant.is(TransportItems.PIPE_SEALANT.get()) && sealant.getCount() == 1,
      "Green dye must make one pipe sealant, got " + sealant);
    int fluid = 0;
    int energy = 0;
    for (PipeMaterial material : PipeMaterial.values()) {
      ItemLike itemPipe = TransportBlocks.get(PipeType.ITEM, material).get();
      if (PipeType.FLUID.supports(material)) {
        ItemStack result = craft(helper, itemPipe, TransportItems.PIPE_SEALANT.get());
        check(helper, result.is(TransportBlocks.get(PipeType.FLUID, material).get().asItem()) && result.getCount() == 1,
          material + ": item pipe + sealant must make one fluid pipe, got " + result);
        ItemStack back = craft(helper, TransportBlocks.get(PipeType.FLUID, material).get());
        check(helper, back.is(itemPipe.asItem()), material + ": a fluid pipe must craft back into its item pipe, got " + back);
        fluid++;
      }
      if (PipeType.ENERGY.supports(material)) {
        ItemStack result = craft(helper, itemPipe, Items.REDSTONE);
        check(helper, result.is(TransportBlocks.get(PipeType.ENERGY, material).get().asItem()) && result.getCount() == 1,
          material + ": item pipe + redstone must make one power pipe, got " + result);
        ItemStack back = craft(helper, TransportBlocks.get(PipeType.ENERGY, material).get());
        check(helper, back.is(itemPipe.asItem()), material + ": a power pipe must craft back into its item pipe, got " + back);
        energy++;
      }
    }
    check(helper, fluid > 0 && energy == 9, "Fluid pipes and all nine power pipes must exist, power pipes: " + energy);
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void everyGateHasAnAssemblyRecipe(GameTestHelper helper) {
    for (GateDefinition.GateMaterial material : GateDefinition.GateMaterial.VALUES) {
      ResourceLocation id = ResourceLocation.parse("bcrebornsilicon:" + material.getTag() + "_gate");
      AssemblyRecipe recipe = BuildcraftRecipeRegistry.assembly().getRecipe(id);
      check(helper, recipe != null, "Missing gate recipe " + id);
      check(helper, ItemGate.getMaterial(TestBlocks.req(recipe).result()) == material && ItemGate.getLogic(TestBlocks.req(recipe).result()) == GateDefinition.GateLogic.AND,
        id + " must make an AND gate of its material, makes " + recipe.result().getTag());
      check(helper, recipe.ingredients().size() == 1 + material.maxWireColor,
        id + " needs a chipset and " + material.maxWireColor + " wires, has " + recipe.ingredients().size() + " ingredients");
    }
    helper.succeed();
  }

  private static AssemblyTableBlockEntity table(GameTestHelper helper) {
    // The GameTest world is reused: items an earlier run dropped here are still lying around.
    dropped(helper).forEach(ItemEntity::discard);
    helper.setBlock(TABLE, SiliconBlocks.ASSEMBLY_TABLE.get().defaultBlockState());
    return TestBlocks.be(helper, TABLE, AssemblyTableBlockEntity.class);
  }

  private static void tick(GameTestHelper helper, AssemblyTableBlockEntity table) {
    BuildCraftBlockEntity.<AssemblyTableBlockEntity>ticker().tick(helper.getLevel(), table.getBlockPos(), table.getBlockState(), table);
  }

  private static List<ItemEntity> dropped(GameTestHelper helper) {
    return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TABLE)).inflate(2));
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void assemblyTableMakesIronGate(GameTestHelper helper) {
    ResourceLocation id = ResourceLocation.parse("bcrebornsilicon:iron_gate");
    AssemblyTableBlockEntity table = table(helper);
    table.setItem(0, new ItemStack(SiliconItems.IRON_CHIPSET.get()));
    table.setItem(1, new ItemStack(TransportItems.PIPE_WIRE_RED.get()));
    table.setItem(2, new ItemStack(TransportItems.PIPE_WIRE_BLUE.get()));
    check(helper, table.getPotentialOutputs().stream().anyMatch(r -> r.id().equals(id)), "An iron chipset and two wires make an iron gate");
    table.planOutput(id);
    table.receiveLaserEnergy(200000);
    tick(helper, table);
    List<ItemEntity> gates = dropped(helper).stream().filter(e -> e.getItem().is(TransportItems.GATE.get())).toList();
    check(helper, gates.size() == 1 && ItemGate.getMaterial(gates.get(0).getItem()) == GateDefinition.GateMaterial.IRON,
      "The table must make one iron gate, made " + gates.stream().map(e -> e.getItem().getTag()).toList());
    check(helper, table.getItem(0).isEmpty() && table.getItem(1).isEmpty() && table.getItem(2).isEmpty(),
      "The chipset and both wires must be used");
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void assemblyTableMakesList(GameTestHelper helper) {
    ResourceLocation id = ResourceLocation.parse("bcrebornsilicon:list");
    AssemblyTableBlockEntity table = table(helper);
    table.setItem(0, new ItemStack(Items.GREEN_DYE));
    table.setItem(1, new ItemStack(Items.REDSTONE));
    table.setItem(2, new ItemStack(Items.PAPER, 7));
    check(helper, table.getPotentialOutputs().stream().noneMatch(r -> r.id().equals(id)), "Seven paper must not make a list");
    table.setItem(2, new ItemStack(Items.PAPER, 9));
    check(helper, table.getPotentialOutputs().stream().anyMatch(r -> r.id().equals(id)), "Green dye, redstone and 8 paper make a list");
    table.planOutput(id);
    table.receiveLaserEnergy(20000);
    tick(helper, table);
    check(helper, dropped(helper).stream().anyMatch(e -> e.getItem().is(CoreItems.LIST.get())), "The table must make a list");
    check(helper, table.getItem(0).isEmpty() && table.getItem(1).isEmpty() && table.getItem(2).getCount() == 1,
      "The dye, the redstone and eight paper must be used, paper left " + table.getItem(2));
    helper.succeed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void assemblyTableMakesFacades(GameTestHelper helper) {
    ResourceLocation id = FacadeAssemblyRecipes.id(Blocks.STONE);
    check(helper, BuildcraftRecipeRegistry.assembly().getRecipe(id) != null, "A facade recipe must exist for stone");
    check(helper, BuildcraftRecipeRegistry.assembly().getRecipe(FacadeAssemblyRecipes.id(Blocks.TORCH)) == null,
      "A block that is not a full cube must have no facade recipe");
    AssemblyTableBlockEntity table = table(helper);
    table.setItem(0, new ItemStack(TransportBlocks.get(PipeType.STRUCTURE, PipeMaterial.COBBLESTONE).get(), 3));
    table.setItem(1, new ItemStack(Blocks.STONE, 2));
    check(helper, table.getPotentialOutputs().stream().anyMatch(r -> r.id().equals(id)), "Three structure pipes and stone make facades");
    table.planOutput(id);
    table.receiveLaserEnergy(FacadeAssemblyRecipes.ENERGY);
    tick(helper, table);
    int facades = 0;
    for (ItemEntity entity : dropped(helper)) {
      ItemStack stack = entity.getItem();
      if (stack.is(TransportItems.FACADE.get())) {
        check(helper, FacadeItem.getStates(stack).length == 1 && TestBlocks.req(FacadeItem.getStates(stack)[0].state()).is(Blocks.STONE),
          "The facade must show stone");
        facades += stack.getCount();
      }
    }
    check(helper, facades == FacadeAssemblyRecipes.FACADES_PER_CRAFT, "One craft must make six facades, made " + facades);
    check(helper, table.getItem(0).isEmpty() && table.getItem(1).getCount() == 1,
      "Three structure pipes and one stone must be used, left " + table.getItem(0) + " and " + table.getItem(1));
    helper.succeed();
  }

  /** Original TransportSiliconRecipes: every gate but the simple one also has an OR recipe with the same ingredients. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void gatesHaveOrRecipesExceptTheSimpleGate(GameTestHelper helper) {
    for (GateDefinition.GateMaterial material : GateDefinition.GateMaterial.VALUES) {
      ResourceLocation id = ResourceLocation.parse("bcrebornsilicon:" + material.getTag() + "_or_gate");
      AssemblyRecipe recipe = BuildcraftRecipeRegistry.assembly().getRecipe(id);
      if (material == GateDefinition.GateMaterial.REDSTONE) {
        check(helper, recipe == null, "The simple gate is AND only");
        continue;
      }
      AssemblyRecipe and = BuildcraftRecipeRegistry.assembly().getRecipe(ResourceLocation.parse("bcrebornsilicon:" + material.getTag() + "_gate"));
      check(helper, recipe != null, "Missing OR gate recipe " + id);
      check(helper, and != null, "Missing AND gate recipe for " + material);
      check(helper, ItemGate.getMaterial(recipe.result()) == material && ItemGate.getLogic(recipe.result()) == GateDefinition.GateLogic.OR,
        id + " must make an OR gate of its material, makes " + recipe.result().getTag());
      check(helper, recipe.ingredients().size() == and.ingredients().size() && recipe.energy() == and.energy(),
        id + " must cost what the AND gate costs");
    }
    helper.succeed();
  }

  /** Original crafting recipes: structure pipe -> 4 plugs, vanilla hopper + stone gear -> BC hopper; slimeball off. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void plugHopperAndSlimeballRecipes(GameTestHelper helper) {
    ItemStack plugs = craft(helper, TransportBlocks.get(PipeType.STRUCTURE, PipeMaterial.COBBLESTONE).get());
    check(helper, plugs.is(TransportItems.PIPE_PLUG.get()) && plugs.getCount() == 4, "A structure pipe must make 4 plugs, got " + plugs);
    check(helper, BuildcraftRecipeRegistry.assembly().getRecipe(ResourceLocation.parse("bcrebornsilicon:pipe_plug")) == null,
      "Plugs have no Assembly Table recipe in the original");
    ItemStack hopper = craft(helper, Items.HOPPER, CoreItems.STONE_GEAR.get());
    check(helper, hopper.is(com.peco2282.bcreborn.factory.FactoryBlocks.HOPPER.get().asItem()), "Hopper + stone gear must make the BC hopper, got " + hopper);
    ItemStack slime = craft(helper, Items.SLIME_BALL);
    check(helper, slime.isEmpty() == !com.peco2282.bcreborn.transport.TransportConfig.isSlimeballWaterproofRecipe(),
      "The slimeball sealant follows slimeballWaterproofRecipe, got " + slime);
    helper.succeed();
  }

  /** Original ItemFacade.FacadeRecipe: a facade alone turns its pillar block; a block without an axis does not turn. */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void facadeTurnsInTheCraftingGrid(GameTestHelper helper) {
    FacadeItem item = TransportItems.FACADE.get();
    ItemStack log = item.getFacadeForBlock(Blocks.OAK_LOG.defaultBlockState());
    ItemStack turned = craft(helper, log);
    check(helper, turned.is(item) && TestBlocks.req(FacadeItem.getStates(turned)[0].state()).getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS)
      == net.minecraft.core.Direction.Axis.Z, "A Y oak log facade must turn to Z, got " + turned.getTag());
    check(helper, craft(helper, item.getFacadeForBlock(Blocks.STONE.defaultBlockState())).isEmpty(), "Stone cannot turn");
    check(helper, craft(helper, log, log.copy()).isEmpty(), "Two facades do not turn");
    helper.succeed();
  }

  /** Original ItemFacade.addFacade(): hollow facades (6 for 8000 RF) and turning one hollow or back (160 RF). */
  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID)
  public void assemblyTableMakesHollowFacades(GameTestHelper helper) {
    AssemblyRecipe six = BuildcraftRecipeRegistry.assembly().getRecipe(FacadeAssemblyRecipes.suffixed(Blocks.STONE, "hollow"));
    check(helper, six != null && six.result().getCount() == 6 && FacadeItem.getStates(six.result())[0].hollow(),
      "Structure pipes and stone must also make 6 hollow facades");
    ResourceLocation id = FacadeAssemblyRecipes.suffixed(Blocks.STONE, "to_hollow");
    AssemblyTableBlockEntity table = table(helper);
    table.setItem(0, TransportItems.FACADE.get().getFacadeForBlock(Blocks.STONE.defaultBlockState()));
    check(helper, table.getPotentialOutputs().stream().anyMatch(r -> r.id().equals(id)), "A stone facade can be made hollow");
    check(helper, table.getPotentialOutputs().stream().noneMatch(r -> r.id().equals(FacadeAssemblyRecipes.suffixed(Blocks.DIRT, "to_hollow"))),
      "A stone facade is not a dirt facade");
    table.planOutput(id);
    table.receiveLaserEnergy(FacadeAssemblyRecipes.TURN_ENERGY);
    tick(helper, table);
    List<ItemEntity> made = dropped(helper).stream().filter(e -> e.getItem().is(TransportItems.FACADE.get())).toList();
    check(helper, made.size() == 1 && FacadeItem.getStates(made.get(0).getItem())[0].hollow()
      && TestBlocks.req(FacadeItem.getStates(made.get(0).getItem())[0].state()).is(Blocks.STONE), "The table must make one hollow stone facade");
    check(helper, table.getItem(0).isEmpty(), "The facade must be used");
    helper.succeed();
  }
}
