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

import com.peco2282.bcreborn.energy.EnergyConfig;

import com.peco2282.bcreborn.energy.statements.EnergyStatementProvider;
import com.peco2282.bcreborn.api.statements.StatementManager;
import net.minecraft.world.level.material.Fluids;
import com.peco2282.bcreborn.api.core.StackKey;
import com.peco2282.bcreborn.api.fuels.BuildcraftFuelRegistry;
import com.peco2282.bcreborn.common.BCRegistry;
import com.peco2282.bcreborn.common.bean.ContextProcessor;
import com.peco2282.bcreborn.common.config.ConfigScreenRegistration;
import com.peco2282.bcreborn.energy.EnergyFluids;
import com.peco2282.bcreborn.energy.fuel.CoolantManager;
import com.peco2282.bcreborn.energy.fuel.FuelManager;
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
@Mod(BCRebornEnergy.MODID)
public class BCRebornEnergy implements BCReborn {

  // Define mod id in a common place for everything to reference
  public static final String MODID = "bcrebornenergy";
  // Directly reference a slf4j logger
  public static final Logger LOGGER = BCReborn.createLogger();
  private static final BCRegistry REGISTRY = BCRegistry.getRegistry(MODID);
  private static final ContextProcessor processor = ContextProcessor.create(MODID);

  public BCRebornEnergy(FMLJavaModLoadingContext context) {
    IEventBus modEventBus = context.getModEventBus();

    // Register the commonSetup method for modloading
    modEventBus.addListener(this::commonSetup);

    // Register ourselves for server apply other game events we are interested in
    MinecraftForge.EVENT_BUS.register(this);
    // Oil fields: the noise field of the world (see OilBiomes, MultiNoiseBiomeSourceMixin).
    MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerAboutToStartEvent event) ->
      com.peco2282.bcreborn.energy.worldgen.OilBiomes.onServerStarting(event.getServer()));
    MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStoppedEvent event) ->
      com.peco2282.bcreborn.energy.worldgen.OilBiomes.onServerStopped());
    processor.initRegister();

    var ignoredFluids = EnergyFluids.OIL_SOURCE;
    EnergyFluids.registerFluidTypes(modEventBus);
    REGISTRY.register(modEventBus);

    ConfigScreenRegistration.register(3);
  }

  public static BCRegistry getRegistry() {
    return REGISTRY;
  }

  public static ResourceLocation location(String path) {
    return BCReborn.getLocation(Type.ENERGY, path);
  }

  private static int burnTicksPerMb(int base, double multiplier) {
    return Math.max(1, (int) Math.round(base * multiplier));
  }

  private static void initFuel() {
    BuildcraftFuelRegistry.setFuelManager(
      FuelManager.INSTANCE
    );

    // Original BuildCraftEnergy: energy per cycle and burn time (5000 / 25000 ticks a bucket, here per mB) from the
    // fuel.*.combustion settings.
    BuildcraftFuelRegistry.getFuelManager().addFuel(EnergyFluids.OIL_SOURCE.get(),
      EnergyConfig.getFuelOilCombustionEnergyOutput(), burnTicksPerMb(5, EnergyConfig.getFuelOilCombustion()));
    BuildcraftFuelRegistry.getFuelManager().addFuel(EnergyFluids.FUEL_SOURCE.get(),
      EnergyConfig.getFuelFuelCombustionEnergyOutput(), burnTicksPerMb(25, EnergyConfig.getFuelFuelCombustion()));
  }

  private void commonSetup(final FMLCommonSetupEvent event) {
    // Some common setup code
    LOGGER.info("HELLO FROM COMMON SETUP");
    LOGGER.info("DIRT BLOCK >> {}", ForgeRegistries.BLOCKS.getKey(Blocks.DIRT));

    initFuel();
    // Original BuildCraftEnergy.init(): the engine triggers for gates.
    event.enqueueWork(() -> StatementManager.registerTriggerProvider(EnergyStatementProvider.INSTANCE));

    BuildcraftFuelRegistry.setCoolantManager(
      CoolantManager.INSTANCE
    );

    // Original BuildCraftEnergy.init(): water cools the combustion engine; ice and packed ice melt into it.
    // No coolant was registered, so iron engines could not be cooled at all.
    var coolants = BuildcraftFuelRegistry.getCoolantManager();
    coolants.addCoolant(Fluids.WATER, 0.0023f);
    coolants.addSolidCoolant(StackKey.stack(Blocks.ICE), StackKey.fluid(Fluids.WATER), 1.5f);
    coolants.addSolidCoolant(StackKey.stack(Blocks.PACKED_ICE), StackKey.fluid(Fluids.WATER), 2.0f);
  }

  // You can use SubscribeEvent apply let the Event Bus discover methods to call
  @SubscribeEvent
  public void onServerStarting(ServerStartingEvent event) {
    // Do something when the server starts
    LOGGER.info("HELLO from server starting");
  }
}
