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
package com.peco2282.bcreborn;

import com.peco2282.bcreborn.api.core.BuildCraftAPI;
import com.peco2282.bcreborn.api.crops.CropManager;
import com.peco2282.bcreborn.api.lists.ListRegistry;
import com.peco2282.bcreborn.core.list.ListMatchHandlerArmor;
import com.peco2282.bcreborn.core.list.ListMatchHandlerClass;
import com.peco2282.bcreborn.core.list.ListMatchHandlerFluid;
import com.peco2282.bcreborn.core.list.ListMatchHandlerOreDictionary;
import com.peco2282.bcreborn.core.list.ListMatchHandlerTools;
import com.peco2282.bcreborn.api.recipes.BuildcraftRecipeRegistry;
import com.peco2282.bcreborn.common.BCRegistry;
import com.peco2282.bcreborn.common.bean.ContextProcessor;
import com.peco2282.bcreborn.common.config.ConfigScreenRegistration;
import com.peco2282.bcreborn.common.data.DataGatherEvent;
import com.peco2282.bcreborn.common.event.BCRegistryEvent;
import com.peco2282.bcreborn.common.event.internal.BCRebornEventBus;
import com.peco2282.bcreborn.core.CoreItems;
import com.peco2282.bcreborn.core.crops.CropHandlerPlantable;
import com.peco2282.bcreborn.core.crops.CropHandlerReeds;
import com.peco2282.bcreborn.core.recipes.AssemblyRecipeManager;
import com.peco2282.bcreborn.core.recipes.IntegrationRecipeManager;
import com.peco2282.bcreborn.core.recipes.ProgrammingRecipeManager;
import com.peco2282.bcreborn.core.recipes.RefineryRecipeManager;
import com.peco2282.bcreborn.core.worldgen.BCFeatures;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import com.peco2282.bcreborn.core.properties.WorldPropertyIsDirt;
import com.peco2282.bcreborn.core.properties.WorldPropertyIsFarmland;
import com.peco2282.bcreborn.core.properties.WorldPropertyIsFluidSource;
import com.peco2282.bcreborn.core.properties.WorldPropertyIsHarvestable;
import com.peco2282.bcreborn.core.properties.WorldPropertyIsLeaf;
import com.peco2282.bcreborn.core.properties.WorldPropertyIsOre;
import com.peco2282.bcreborn.core.properties.WorldPropertyIsReplaceable;
import com.peco2282.bcreborn.core.properties.WorldPropertyIsShoveled;
import com.peco2282.bcreborn.core.properties.WorldPropertyIsSoft;
import com.peco2282.bcreborn.core.properties.WorldPropertyIsWood;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.Locale;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(BCRebornCore.MODID)
public class BCRebornCore implements BCReborn {
  // Define mod id in a common place for everything to reference
  public static final String MODID = "bcreborncore";
  // Directly reference a slf4j logger
  public static final Logger LOGGER = BCReborn.createLogger();

  private static final String PROTOCOL_VERSION = "1.0";

  public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
    BCReborn.getLocation("main"),
    () -> PROTOCOL_VERSION,
    PROTOCOL_VERSION::equals,
    PROTOCOL_VERSION::equals
  );

  private static final BCRegistry REGISTRY = BCRegistry.getRegistry(MODID);
  private static final ContextProcessor processor = ContextProcessor.create(MODID);

  public BCRebornCore(FMLJavaModLoadingContext context) {
    IEventBus modEventBus = context.getModEventBus();

    // Register the commonSetup method for modloading
    modEventBus.addListener(this::commonSetup);
    modEventBus.register(BCRegistryEvent.class);

    // Register ourselves for server apply other game events we are interested in
    MinecraftForge.EVENT_BUS.register(this);
    // Original /buildcraft (alias /bc).
    MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.RegisterCommandsEvent event) ->
      com.peco2282.bcreborn.core.command.BuildCraftCommand.register(event.getDispatcher()));
    processor.initRegister();
    processor.packetRegister(CHANNEL);
//    REGISTRY
//        .addRunner(BlocksCore::init)
//        .addRunner(CoreBlockEntityTypes::init)
//    ;
    // Touch CoreItems to trigger static field initialization
    var ignored = CoreItems.WRENCH;
    REGISTRY.register(modEventBus);
    BCFeatures.register(modEventBus);
    // Original AchievementManager: achievements are earned by crafting their item.
    net.minecraft.advancements.CriteriaTriggers.register(com.peco2282.bcreborn.core.advancement.CraftedItemTrigger.INSTANCE);
    MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent event) -> {
      if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
        com.peco2282.bcreborn.core.advancement.CraftedItemTrigger.INSTANCE.trigger(player, event.getCrafting());
      }
    });
    modEventBus.register(DataGatherEvent.class);

    String fileName = String.format(Locale.ROOT, "%s-%s.toml", MOD_ID_BASE, ModConfig.Type.COMMON.extension());
    // Register our mod's ForgeConfigSpec so that Forge can create apply load the config file for us
    context.registerConfig(ModConfig.Type.COMMON, Config.SPEC, fileName);
    BuildCraftAPI.bus(BCRebornEventBus.getEventBus());

    ConfigScreenRegistration.register(0);
  }

  public static BCRegistry getRegistry() {
    return REGISTRY;
  }

  public static ResourceLocation location(String path) {
    return BCReborn.getLocation(Type.CORE, path);
  }

  private void commonSetup(final FMLCommonSetupEvent event) {

    BuildcraftRecipeRegistry.assembly(AssemblyRecipeManager.INSTANCE);
    BuildcraftRecipeRegistry.integration(IntegrationRecipeManager.INSTANCE);
    BuildcraftRecipeRegistry.refinery(RefineryRecipeManager.INSTANCE);
    BuildcraftRecipeRegistry.programming(ProgrammingRecipeManager.INSTANCE);

    CropManager.register(CropHandlerReeds.INSTANCE);
    CropManager.register(CropHandlerPlantable.INSTANCE);

    registerWorldProperties();
    registerListHandlers();
  }

  /**
   * Original {@code BuildCraftCore.init()}: the handlers the List uses to match "same type" and "same material".
   * They were never registered, so the List's type / material modes matched nothing and showed no examples.
   */
  private static void registerListHandlers() {
    ListRegistry.registerHandler(new ListMatchHandlerClass());
    ListRegistry.registerHandler(new ListMatchHandlerFluid());
    ListRegistry.registerHandler(new ListMatchHandlerTools());
    ListRegistry.registerHandler(new ListMatchHandlerArmor());
    ListRegistry.registerHandler(new ListMatchHandlerOreDictionary());
  }

  /**
   * Original {@code BuildCraftCore.init()}: world properties used by builders, fillers, quarries and robots.
   * They were never registered, so e.g. {@code BuildCraftAPI.isSoftBlock()} was always false and the filler
   * dropped every position it had to build.
   */
  private static void registerWorldProperties() {
    // Original postInit(): fluids and plants are soft (robots fly through them, fillers and quarries replace them).
    for (net.minecraft.world.level.block.Block block : net.minecraftforge.registries.ForgeRegistries.BLOCKS) {
      if (block instanceof net.minecraft.world.level.block.LiquidBlock || block instanceof net.minecraftforge.fluids.IFluidBlock
        || block instanceof net.minecraftforge.common.IPlantable) {
        BuildCraftAPI.softBlocks.add(block);
      }
    }
    BuildCraftAPI.softBlocks.add(net.minecraft.world.level.block.Blocks.SNOW_BLOCK); // 1.7.10 Blocks.snow
    BuildCraftAPI.softBlocks.add(net.minecraft.world.level.block.Blocks.VINE);
    BuildCraftAPI.softBlocks.add(net.minecraft.world.level.block.Blocks.FIRE);
    BuildCraftAPI.registerWorldProperty("replaceable", new WorldPropertyIsReplaceable());
    BuildCraftAPI.registerWorldProperty("soft", new WorldPropertyIsSoft());
    BuildCraftAPI.registerWorldProperty("wood", new WorldPropertyIsWood());
    BuildCraftAPI.registerWorldProperty("leaves", new WorldPropertyIsLeaf());
    for (int i = 0; i < 4; i++) {
      BuildCraftAPI.registerWorldProperty("ore@hardness=" + i, new WorldPropertyIsOre(i));
    }
    BuildCraftAPI.registerWorldProperty("harvestable", new WorldPropertyIsHarvestable());
    BuildCraftAPI.registerWorldProperty("farmland", new WorldPropertyIsFarmland());
    BuildCraftAPI.registerWorldProperty("shoveled", new WorldPropertyIsShoveled());
    BuildCraftAPI.registerWorldProperty("dirt", new WorldPropertyIsDirt());
    BuildCraftAPI.registerWorldProperty("fluidSource", new WorldPropertyIsFluidSource());
  }

  // You can use SubscribeEvent apply let the Event Bus discover methods to call
  @SubscribeEvent
  public void onServerStarting(ServerStartingEvent event) {
  }

  /** Original {@code BuildCraftCore.cleanRegistries()}: nothing of a closed world may be left for the next one. */
  @SubscribeEvent
  public void onLevelUnload(net.minecraftforge.event.level.LevelEvent.Unload event) {
    if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
      com.peco2282.bcreborn.core.block.entity.PathMarkerBlockEntity.clearAvailableMarkers(level);
      com.peco2282.bcreborn.common.utils.PathFindingSearch.clearReservations(level);
    }
  }

  public enum RenderMode {
    Full, NoDynamic
  }
}
