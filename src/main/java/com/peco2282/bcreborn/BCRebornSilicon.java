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

import com.peco2282.bcreborn.common.BCRegistry;
import com.peco2282.bcreborn.common.bean.ContextProcessor;
import com.peco2282.bcreborn.common.config.ConfigScreenRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.peco2282.bcreborn.silicon.SiliconItems;
import com.peco2282.bcreborn.silicon.item.PackageItem;
import com.peco2282.bcreborn.transport.stripes.StripesHandlerDispenser;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(BCRebornSilicon.MODID)
public class BCRebornSilicon implements BCReborn {
  // Define mod id in a common place for everything to reference
  public static final String MODID = "bcrebornsilicon";
  // Directly reference a slf4j logger
  public static final Logger LOGGER = BCReborn.createLogger();
  private static final BCRegistry REGISTRY = BCRegistry.getRegistry(MODID);
  private static final ContextProcessor processor = ContextProcessor.create(MODID);

  public BCRebornSilicon(FMLJavaModLoadingContext context) {
    IEventBus modEventBus = context.getModEventBus();

    // Register the commonSetup method for modloading
    modEventBus.addListener(this::commonSetup);

    // Register ourselves for server apply other game events we are interested in
    MinecraftForge.EVENT_BUS.register(this);
    processor.initRegister();
    REGISTRY.register(modEventBus);

    ConfigScreenRegistration.register(6);
  }

  public static BCRegistry getRegistry() {
    return REGISTRY;
  }

  public static ResourceLocation location(String path) {
    return BCReborn.getLocation(Type.SILICON, path);
  }

  private void commonSetup(final FMLCommonSetupEvent event) {
    // Original BuildCraftSilicon: dispensers and stripes pipes throw packages.
    event.enqueueWork(() -> {
      DispenserBlock.registerBehavior(SiliconItems.PACKAGE_ITEM.get(), new PackageItem.DispenseBehaviour());
      StripesHandlerDispenser.items.add(SiliconItems.PACKAGE_ITEM.get());
    });
  }

  // You can use SubscribeEvent apply let the Event Bus discover methods to call
  @SubscribeEvent
  public void onServerStarting(ServerStartingEvent event) {
  }
}
