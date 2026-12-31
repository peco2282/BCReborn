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

import net.minecraftforge.event.server.ServerStoppingEvent;
import com.peco2282.bcreborn.robotics.map.MapManager;
import com.peco2282.bcreborn.core.recipes.IntegrationRecipeManager;
import com.peco2282.bcreborn.robotics.recipe.RobotIntegrationRecipe;
import com.peco2282.bcreborn.api.boards.RedstoneBoardNBT;
import com.peco2282.bcreborn.api.registry.BCRebornAPIRegistry;
import com.peco2282.bcreborn.api.robots.RobotManager;
import com.peco2282.bcreborn.common.BCRegistry;
import com.peco2282.bcreborn.common.bean.ContextProcessor;
import com.peco2282.bcreborn.common.blueprint.SchematicRegistry;
import com.peco2282.bcreborn.common.config.ConfigScreenRegistration;
import com.peco2282.bcreborn.core.recipes.ProgrammingRecipeManager;
import com.peco2282.bcreborn.robotics.event.BCRebornRoboticsEvent;
import com.peco2282.bcreborn.robotics.recipe.BoardProgrammingRecipe;
import com.peco2282.bcreborn.robotics.registry.RobotRegistryProvider;
import com.peco2282.bcreborn.robotics.RoboticsAIType;
import com.peco2282.bcreborn.robotics.RoboticsRedstoneRobots;
import com.peco2282.bcreborn.robotics.statements.RoboticsStatements;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(BCRebornRobotics.MODID)
public class BCRebornRobotics implements BCReborn {
  // Define mod id in a common place for everything to reference
  public static final String MODID = "bcrebornrobotics";
  // Directly reference a slf4j logger
  public static final Logger LOGGER = BCReborn.createLogger();
  private static final BCRegistry REGISTRY = BCRegistry.getRegistry(MODID);
  private static final ContextProcessor processor = ContextProcessor.create(MODID);

  public BCRebornRobotics(FMLJavaModLoadingContext context) {
    IEventBus modEventBus = context.getModEventBus();

    // Register the commonSetup method for modloading
    modEventBus.addListener(this::commonSetup);

    // Register ourselves for server apply other game events we are interested in
    MinecraftForge.EVENT_BUS.register(this);
    MinecraftForge.EVENT_BUS.addListener(BCRebornRoboticsEvent::onRegisterCommand);
    processor.initRegister();
    REGISTRY.register(modEventBus);

    ConfigScreenRegistration.register(5);
  }

  public static BCRegistry getRegistry() {
    return REGISTRY;
  }

  public static ResourceLocation location(String path) {
    return BCReborn.getLocation(Type.ROBOTICS, path);
  }

  private void commonSetup(final FMLCommonSetupEvent event) {

    RedstoneBoardNBT.setEmpty(RoboticsRedstoneRobots.EMPTY);
    RoboticsStatements.init();

    BCRebornAPIRegistry.schematic(SchematicRegistry.INSTANCE);
    RobotManager.registry(RobotRegistryProvider.INSTANCE);
    RobotManager.setEmpty(RoboticsAIType.EMPTY);
    // Registers the resource id types: the first world loaded reads them before anything else has used the class.
    java.util.Objects.requireNonNull(com.peco2282.bcreborn.api.robots.ResourceIdType.BLOCK);
    event.enqueueWork(() -> {
      // Original BuildCraftRobotics.init(): robots with any board are one List "type".
      com.peco2282.bcreborn.api.lists.ListRegistry.itemClassAsType.add(com.peco2282.bcreborn.robotics.item.RobotItem.class);
      ProgrammingRecipeManager.INSTANCE.register(new BoardProgrammingRecipe());
      // Original BuildCraftRobotics: robots take their board on the Integration Table.
      IntegrationRecipeManager.INSTANCE.addRecipe(new RobotIntegrationRecipe());
    });
  }

  // You can use SubscribeEvent apply let the Event Bus discover methods to call
  @SubscribeEvent
  public void onServerStarting(ServerStartingEvent event) {
    com.peco2282.bcreborn.robotics.boards.BoardRobotPicker.onServerStart();
    // Original BuildCraftRobotics.serverLoad(): the map for the Zone Planner.
    MapManager.start(event.getServer());
  }

  @SubscribeEvent
  public void onServerStopping(ServerStoppingEvent event) {
    MapManager.stop();
  }
}
