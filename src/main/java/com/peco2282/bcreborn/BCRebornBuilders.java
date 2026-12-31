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

import com.peco2282.bcreborn.builders.blueprints.BlueprintServerDatabase;
import com.peco2282.bcreborn.builders.blueprints.LibraryDatabase;
import com.peco2282.bcreborn.builders.event.BCRebornBuildersEvent;
import com.peco2282.bcreborn.common.BCRegistry;
import com.peco2282.bcreborn.common.bean.ContextProcessor;
import com.peco2282.bcreborn.common.config.ConfigScreenRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.peco2282.bcreborn.api.library.LibraryAPI;
import com.peco2282.bcreborn.builders.blueprints.LibraryBlueprintTypeHandler;
import com.peco2282.bcreborn.builders.blueprints.HeuristicBlockDetection;
import com.peco2282.bcreborn.builders.blueprints.LibraryBookTypeHandler;
import com.peco2282.bcreborn.common.blueprint.SchematicRegistry;
import com.peco2282.bcreborn.builders.quarry.QuarryChunkLoader;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(BCRebornBuilders.MODID)
public class BCRebornBuilders implements BCReborn {
  // Define mod id in a common place for everything to reference
  public static final String MODID = "bcrebornbuilders";
  // Directly reference a slf4j logger
  public static final Logger LOGGER = BCReborn.createLogger();

  private static final BCRegistry REGISTRY = BCRegistry.getRegistry(MODID);
  private static final ContextProcessor processor = ContextProcessor.create(MODID);

  private static final BlueprintServerDatabase serverDB = new BlueprintServerDatabase();
  private static final LibraryDatabase clientDB = new LibraryDatabase();

  public BCRebornBuilders(FMLJavaModLoadingContext context) {
    IEventBus modEventBus = context.getModEventBus();

    // Register the commonSetup method for modloading
    modEventBus.addListener(this::commonSetup);
    MinecraftForge.EVENT_BUS.addListener(BCRebornBuildersEvent::onServerSetup);

    // Register ourselves for server apply other game events we are interested in
    MinecraftForge.EVENT_BUS.register(this);

    processor.initRegister();


    REGISTRY.register(modEventBus);
    ConfigScreenRegistration.register(2);
  }

  public static BlueprintServerDatabase getServerDB() {
    return serverDB;
  }

  public static LibraryDatabase getClientDB() {
    return clientDB;
  }

  public static BCRegistry getRegistry() {
    return REGISTRY;
  }

  public static ResourceLocation location(String path) {
    return BCReborn.getLocation(Type.BUILDERS, path);
  }

  private void commonSetup(final FMLCommonSetupEvent event) {
    // Original BuildCraftBuilders: ForgeChunkManager.setForcedChunkLoadingCallback(instance, new QuarryChunkloadCallback()).
    QuarryChunkLoader.register();
    // Original BuildCraftBuilders.init(): the blueprint library file types (.tpl, .bpt and books).
    LibraryAPI.registerHandler(new LibraryBlueprintTypeHandler(false));
    LibraryAPI.registerHandler(new LibraryBlueprintTypeHandler(true));
    LibraryAPI.registerHandler(new LibraryBookTypeHandler());
    // Original BuildCraftBuilders.preInit(): the API through which other mods place blueprints.
    com.peco2282.bcreborn.api.blueprints.BlueprintDeployer.instance = new com.peco2282.bcreborn.builders.blueprints.RealBlueprintDeployer();
    // Original: the standard schematics (preInit) and HeuristicBlockDetection.start() (postInit).
    // Original BuildCraftBuilders.preInit(): the factories that save schematics in the world (flying building items).
    com.peco2282.bcreborn.api.blueprints.SchematicFactory.registerSchematicFactory(
      com.peco2282.bcreborn.api.blueprints.SchematicBlock.class, new com.peco2282.bcreborn.builders.schematics.SchematicFactoryBlock());
    com.peco2282.bcreborn.api.blueprints.SchematicFactory.registerSchematicFactory(
      com.peco2282.bcreborn.api.blueprints.SchematicMask.class, new com.peco2282.bcreborn.builders.schematics.SchematicFactoryMask());
    com.peco2282.bcreborn.api.blueprints.SchematicFactory.registerSchematicFactory(
      com.peco2282.bcreborn.api.blueprints.SchematicEntity.class, new com.peco2282.bcreborn.builders.schematics.SchematicFactoryEntity());
    event.enqueueWork(() -> {
      // Original BuildCraftBuilders.init() / BuildCraftCore: the Filler pattern actions and their parameters.
      com.peco2282.bcreborn.api.statements.StatementManager.registerParameterFactory(
        com.peco2282.bcreborn.common.builder.patterns.PatternParameterYDir::new);
      com.peco2282.bcreborn.api.statements.StatementManager.registerParameterFactory(
        com.peco2282.bcreborn.common.builder.patterns.PatternParameterXZDir::new);
      com.peco2282.bcreborn.api.statements.StatementManager.registerParameterFactory(
        com.peco2282.bcreborn.common.builder.patterns.PatternParameterCenter::new);
      com.peco2282.bcreborn.api.statements.StatementManager.registerParameterFactory(
        com.peco2282.bcreborn.common.builder.patterns.PatternParameterHollow::new);
      com.peco2282.bcreborn.api.statements.StatementManager.registerActionProvider(
        com.peco2282.bcreborn.builders.statements.BuildersActionProvider.INSTANCE);
      com.peco2282.bcreborn.builders.statements.BuildersActionProvider.INSTANCE.registerActions();
      SchematicRegistry.init();
      HeuristicBlockDetection.start();
      // Original debug.printBlueprintSchematicList.
      if (com.peco2282.bcreborn.common.config.ConfigValues.orDefault(com.peco2282.bcreborn.common.GeneralConfig::isPrintBlueprintSchematicList, false)) {
        SchematicRegistry.INSTANCE.schematicBlocks.forEach((state, factory) ->
          com.peco2282.bcreborn.api.core.BCLog.logger.info("Schematic: {} -> {}", state, factory.create().getClass().getSimpleName()));
      }
    });
  }

  // You can use SubscribeEvent apply let the Event Bus discover methods to call
  @SubscribeEvent
  public void onServerStarting(ServerStartingEvent event) {
  }
}
