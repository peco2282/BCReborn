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
package com.peco2282.bcreborn.builders.event;

import net.minecraftforge.fml.loading.FMLPaths;
import com.peco2282.bcreborn.BCReborn;
import com.peco2282.bcreborn.BCRebornBuilders;
import com.peco2282.bcreborn.builders.BuildersBlockEntityTypes;
import com.peco2282.bcreborn.builders.BuildersConfig;
import com.peco2282.bcreborn.builders.BuildersMenuTypes;
import com.peco2282.bcreborn.builders.block.render.BoxBlockEntityRenderer;
import com.peco2282.bcreborn.builders.block.render.QuarryRenderer;
import com.peco2282.bcreborn.builders.screen.ArchitectScreen;
import com.peco2282.bcreborn.builders.screen.BlueprintLibraryScreen;
import com.peco2282.bcreborn.builders.screen.BuilderScreen;
import com.peco2282.bcreborn.builders.screen.FillerScreen;
import com.peco2282.bcreborn.common.builder.patterns.FillerPattern;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.nio.file.Path;

@Mod.EventBusSubscriber(modid = BCRebornBuilders.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class BCRebornBuildersEvent {
  @SubscribeEvent
  public static void onTextureStitchPost(TextureStitchEvent.Post event) {
    if (!event.getAtlas().location().equals(InventoryMenu.BLOCK_ATLAS)) return;
    for (FillerPattern pattern : FillerPattern.patterns.values()) {
      pattern.registerIcons(loc -> event.getAtlas().getSprite(loc));
    }
    // Original: the filler pattern parameters' icons (static, so one instance of each loads them).
    java.util.function.Function<net.minecraft.resources.ResourceLocation, net.minecraft.client.renderer.texture.TextureAtlasSprite> sprites =
      loc -> event.getAtlas().getSprite(loc);
    new com.peco2282.bcreborn.common.builder.patterns.PatternParameterCenter(0).registerIcons(sprites);
    new com.peco2282.bcreborn.common.builder.patterns.PatternParameterHollow(false).registerIcons(sprites);
    new com.peco2282.bcreborn.common.builder.patterns.PatternParameterXZDir(0).registerIcons(sprites);
    new com.peco2282.bcreborn.common.builder.patterns.PatternParameterYDir(false).registerIcons(sprites);
  }

  @SubscribeEvent
  public static void onClientSetup(FMLClientSetupEvent event) {
    event.enqueueWork(() -> {
      MenuScreens.register(BuildersMenuTypes.BUILDER.get(), BuilderScreen::new);
      MenuScreens.register(BuildersMenuTypes.ARCHITECT.get(), ArchitectScreen::new);
      MenuScreens.register(BuildersMenuTypes.FILLER.get(), FillerScreen::new);
      MenuScreens.register(BuildersMenuTypes.BLUEPRINT_LIBRARY.get(), BlueprintLibraryScreen::new);
      // Original ItemBlueprint icons: clean, or used once something is recorded on the item.
      for (var item : java.util.List.of(com.peco2282.bcreborn.builders.BuildersItems.BLUEPRINT_STANDARD.get(),
        com.peco2282.bcreborn.builders.BuildersItems.BLUEPRINT_TEMPLATE.get())) {
        net.minecraft.client.renderer.item.ItemProperties.register(item, BCRebornBuilders.location("used"),
          (stack, level, entity, seed) -> stack.getTag() != null && stack.getTag().contains("name") ? 1.0F : 0.0F);
      }
    });
    // Original blueprints.clientDatabaseDirectory: the player's own library ("$MINECRAFT/blueprints" by default).
    String configured = com.peco2282.bcreborn.common.config.ConfigValues.orDefault(
      com.peco2282.bcreborn.builders.BuildersConfig::getClientDatabaseDirectory, "");
    Path library = configured.isBlank() ? FMLPaths.GAMEDIR.get().resolve("blueprints") : Path.of(configured);
    BCRebornBuilders.getClientDB().init(library, library);
  }

  @SubscribeEvent
  public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
    event.registerBlockEntityRenderer(BuildersBlockEntityTypes.QUARRY.get(), QuarryRenderer::new);
    // Original RenderBuilder: the box and the building items in flight.
    event.registerBlockEntityRenderer(BuildersBlockEntityTypes.BUILDER.get(), BoxBlockEntityRenderer::new);
    event.registerBlockEntityRenderer(BuildersBlockEntityTypes.ARCHITECT.get(), BoxBlockEntityRenderer::new);
    event.registerBlockEntityRenderer(BuildersBlockEntityTypes.FILLER.get(), BoxBlockEntityRenderer::new);
    event.registerBlockEntityRenderer(BuildersBlockEntityTypes.CONSTRUCTION_MARKER.get(), BoxBlockEntityRenderer::new);
  }

  public static void onServerSetup(ServerAboutToStartEvent event) {
    Path root = event.getServer().getWorldPath(LevelResource.ROOT);
    Path blueprintPath = root.resolve(BCReborn.MOD_ID_BASE).resolve("blueprints");
    // Original: serverDB.init({serverDatabaseDirectory, world blueprints}, world blueprints).
    BCRebornBuilders.getServerDB().init(Path.of(BuildersConfig.getServerDatabaseDirectory()), blueprintPath);
  }
}
