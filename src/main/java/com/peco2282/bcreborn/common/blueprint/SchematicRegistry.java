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
package com.peco2282.bcreborn.common.blueprint;

import com.peco2282.bcreborn.api.blueprints.*;
import com.peco2282.bcreborn.api.core.BCLog;
import com.peco2282.bcreborn.builders.BuildersBlock;
import com.peco2282.bcreborn.builders.schematics.*;
import com.peco2282.bcreborn.common.builder.schematics.SchematicBlockCreative;
import com.peco2282.bcreborn.common.builder.schematics.SchematicBlockEntityCreative;
import com.peco2282.bcreborn.common.builder.schematics.SchematicFree;
import com.peco2282.bcreborn.common.builder.schematics.SchematicRotateMeta;
import com.peco2282.bcreborn.common.builder.schematics.SchematicIgnore;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;

public final class SchematicRegistry implements ISchematicRegistry {

  public static final SchematicRegistry INSTANCE;

  static {
    INSTANCE = new SchematicRegistry();
  }

  public final HashMap<BlockState, SchematicFactory<? extends SchematicBlock>> schematicBlocks = new HashMap<>();
  public final HashMap<EntityType<? extends Entity>, SchematicFactory<? extends SchematicEntity>> schematicEntities = new HashMap<>();

  private SchematicRegistry() {
  }

  public static void init() {
    ISchematicRegistry schemes = INSTANCE;
    schemes.registerSchematicBlock(Blocks.AIR, SchematicAir::new);

    // 1.7.10 Blocks.snow is the full block; the layers (now Blocks.SNOW) are built.
    schemes.registerSchematicBlock(Blocks.SNOW_BLOCK, SchematicIgnore::new);
    schemes.registerSchematicBlock(Blocks.SNOW, SchematicSnowLayer::new);
    schemes.registerSchematicBlock(Blocks.TALL_GRASS, SchematicIgnore::new);
    schemes.registerSchematicBlock(Blocks.ICE, SchematicIgnore::new);
    schemes.registerSchematicBlock(Blocks.PISTON_HEAD, SchematicIgnore::new);

    schemes.registerSchematicBlock(Blocks.DIRT, SchematicDirt::new);
    // 1.7 "grass" is the grass block; the 1.20 Blocks.GRASS is the plant (1.7 tallgrass, ignored like ferns).
    schemes.registerSchematicBlock(Blocks.GRASS_BLOCK, SchematicDirt::new);
    schemes.registerSchematicBlock(Blocks.GRASS, SchematicIgnore::new);
    schemes.registerSchematicBlock(Blocks.FERN, SchematicIgnore::new);
    schemes.registerSchematicBlock(Blocks.LARGE_FERN, SchematicIgnore::new);

    schemes.registerSchematicBlock(Blocks.CACTUS, SchematicCactus::new);

    schemes.registerSchematicBlock(Blocks.FARMLAND, SchematicFarmland::new);
    schemes.registerSchematicBlock(Blocks.WHEAT, () -> new SchematicSeeds(Items.WHEAT_SEEDS));
    schemes.registerSchematicBlock(Blocks.PUMPKIN_STEM, () -> new SchematicSeeds(Items.PUMPKIN_SEEDS));
    schemes.registerSchematicBlock(Blocks.MELON_STEM, () -> new SchematicSeeds(Items.MELON_SEEDS));
    schemes.registerSchematicBlock(Blocks.NETHER_WART, () -> new SchematicSeeds(Items.NETHER_WART));

    schemes.registerSchematicBlock(Blocks.FLOWER_POT, SchematicBlockEntity::new);

    schemes.registerSchematicBlock(Blocks.TRIPWIRE, SchematicTripwire::new);
    schemes.registerSchematicBlock(Blocks.TRIPWIRE_HOOK, SchematicTripWireHook::new);


    schemes.registerSchematicBlock(Blocks.ENDER_CHEST, SchematicEnderChest::new);

    schemes.registerSchematicBlock(Blocks.STONE, SchematicStone::new);
    schemes.registerSchematicBlock(Blocks.COAL_ORE, SchematicStone::new);
    schemes.registerSchematicBlock(Blocks.LAPIS_ORE, SchematicStone::new);
    schemes.registerSchematicBlock(Blocks.DIAMOND_ORE, SchematicStone::new);
    schemes.registerSchematicBlock(Blocks.REDSTONE_ORE, SchematicStone::new);
    schemes.registerSchematicBlock(Blocks.EMERALD_ORE, SchematicStone::new);
    for (Block ore : java.util.List.of(Blocks.DEEPSLATE_COAL_ORE, Blocks.DEEPSLATE_LAPIS_ORE, Blocks.DEEPSLATE_DIAMOND_ORE,
      Blocks.DEEPSLATE_REDSTONE_ORE, Blocks.DEEPSLATE_EMERALD_ORE)) {
      schemes.registerSchematicBlock(ore, () -> new SchematicStone(Blocks.DEEPSLATE));
    }
    // These ores dropped themselves in 1.7.10. They cost the ore, not the raw metal (which would multiply it).
    for (Block ore : java.util.List.of(Blocks.IRON_ORE, Blocks.GOLD_ORE, Blocks.COPPER_ORE, Blocks.DEEPSLATE_IRON_ORE,
      Blocks.DEEPSLATE_GOLD_ORE, Blocks.DEEPSLATE_COPPER_ORE)) {
      schemes.registerSchematicBlock(ore, () -> new SchematicCustomStack(new ItemStack(ore)));
    }

    schemes.registerSchematicBlock(Blocks.GRAVEL, SchematicGravel::new);

    schemes.registerSchematicBlock(Blocks.REDSTONE_WIRE, () -> new SchematicRedstoneWire(new ItemStack(Items.REDSTONE)));
    schemes.registerSchematicBlock(Blocks.CAKE, () -> new SchematicCustomStack(new ItemStack(Items.CAKE)));
    schemes.registerSchematicBlock(Blocks.GLOWSTONE, () -> new SchematicCustomStack(new ItemStack(Blocks.GLOWSTONE)));

    schemes.registerSchematicBlock(Blocks.REPEATER, () -> new SchematicRedstoneDiode(Items.REPEATER));
    schemes.registerSchematicBlock(Blocks.COMPARATOR, () -> new SchematicRedstoneDiode(Items.COMPARATOR));

    schemes.registerSchematicBlock(Blocks.DAYLIGHT_DETECTOR, SchematicBlockEntity::new);
    schemes.registerSchematicBlock(Blocks.JUKEBOX, SchematicJukebox::new);
    schemes.registerSchematicBlock(Blocks.NOTE_BLOCK, SchematicBlockEntity::new);

    schemes.registerSchematicBlock(Blocks.REDSTONE_LAMP, SchematicRedstoneLamp::new);

    schemes.registerSchematicBlock(Blocks.GLASS_PANE, SchematicGlassPane::new);

    schemes.registerSchematicBlock(Blocks.PISTON, SchematicPiston::new);
    schemes.registerSchematicBlock(Blocks.STICKY_PISTON, SchematicPiston::new);

    schemes.registerSchematicBlock(Blocks.IRON_DOOR, () -> new SchematicDoor(new ItemStack(Items.IRON_DOOR)));

    schemes.registerSchematicBlock(Blocks.NETHER_PORTAL, SchematicPortal::new);
    // Only the nether portal is a SchematicPortal in the original (it places nether portal blocks).

    schemes.registerSchematicBlock(Blocks.RAIL, SchematicRail::new);
    schemes.registerSchematicBlock(Blocks.ACTIVATOR_RAIL, SchematicRail::new);
    schemes.registerSchematicBlock(Blocks.DETECTOR_RAIL, SchematicRail::new);
    schemes.registerSchematicBlock(Blocks.POWERED_RAIL, SchematicRail::new);

    schemes.registerSchematicBlock(Blocks.BEACON, SchematicBlockEntity::new);
    schemes.registerSchematicBlock(Blocks.BREWING_STAND, SchematicBrewingStand::new);
    schemes.registerSchematicBlock(Blocks.ENCHANTING_TABLE, SchematicBlockEntity::new);

    schemes.registerSchematicBlock(Blocks.FIRE, SchematicFire::new);

    schemes.registerSchematicBlock(Blocks.BEDROCK, SchematicBlockCreative::new);

    schemes.registerSchematicBlock(Blocks.COMMAND_BLOCK, SchematicBlockEntityCreative::new);
    schemes.registerSchematicBlock(Blocks.SPAWNER, SchematicBlockEntityCreative::new);
    registerVanillaFamilies(schemes);

    // Standard entities

    schemes.registerSchematicEntity(EntityType.MINECART, () -> new SchematicMinecart(Items.MINECART));
    schemes.registerSchematicEntity(EntityType.FURNACE_MINECART, () -> new SchematicMinecart(Items.FURNACE_MINECART));
    schemes.registerSchematicEntity(EntityType.TNT_MINECART, () -> new SchematicMinecart(Items.TNT_MINECART));
    schemes.registerSchematicEntity(EntityType.CHEST_MINECART, () -> new SchematicMinecart(Items.CHEST_MINECART));
    schemes.registerSchematicEntity(EntityType.HOPPER_MINECART, () -> new SchematicMinecart(Items.HOPPER_MINECART));

    schemes.registerSchematicEntity(EntityType.PAINTING, () -> new SchematicHanging(Items.PAINTING));
    schemes.registerSchematicEntity(EntityType.ITEM_FRAME, () -> new SchematicHanging(Items.ITEM_FRAME));

    // BuildCraft blocks
    schemes.registerSchematicBlock(BuildersBlock.BUILDER.get(), SchematicBuilderLike::new);
    schemes.registerSchematicBlock(BuildersBlock.FILLER.get(), SchematicBuilderLike::new);
    schemes.registerSchematicBlock(BuildersBlock.QUARRY.get(), SchematicBuilderLike::new);
    schemes.registerSchematicBlock(BuildersBlock.CONSTRUCTION_MARKER.get(), SchematicIgnore::new);
    schemes.registerSchematicBlock(BuildersBlock.FRAME.get(), SchematicFree::new);
    // Original SchematicEngine (the creative engine only for creative builders).
    schemes.registerSchematicBlock(com.peco2282.bcreborn.core.CoreBlocks.WOODEN_ENGINE.get(), SchematicEngine::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.energy.EnergyBlocks.STONE_ENGINE.get(), SchematicEngine::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.energy.EnergyBlocks.IRON_ENGINE.get(), SchematicEngine::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.energy.EnergyBlocks.CREATIVE_ENGINE.get(), () -> new SchematicEngine(true));
    registerBuildCraftBlocks(schemes);
  }

  /**
   * The original BuildCraft schematics of the other modules (BuildCraftTransport / Factory / Silicon / Robotics /
   * Builders / Core). Without them a block with a block entity would fall back to a creative-only schematic.
   */
  private static void registerBuildCraftBlocks(ISchematicRegistry schemes) {
    com.peco2282.bcreborn.transport.TransportBlocks.pipesForEach((type, material, block) ->
      schemes.registerSchematicBlock(block.get(), com.peco2282.bcreborn.transport.schematics.SchematicPipe::new));
    schemes.registerSchematicBlock(com.peco2282.bcreborn.transport.TransportBlocks.FILTERED_BUFFER.get(), SchematicBlockEntity::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.robotics.RoboticsBlocks.REQUESTER.get(), SchematicBlockEntity::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.silicon.SiliconBlocks.LASER.get(), SchematicRotateMeta::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.factory.FactoryBlocks.REFINERY.get(), com.peco2282.bcreborn.factory.schematics.SchematicRefinery::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.factory.FactoryBlocks.TANK.get(), com.peco2282.bcreborn.factory.schematics.SchematicBlockEntityIgnoreState::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.factory.FactoryBlocks.PUMP.get(), com.peco2282.bcreborn.factory.schematics.SchematicPump::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.factory.FactoryBlocks.MINING_WELL.get(), SchematicRotateMeta::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.factory.FactoryBlocks.FLOOD_GATE.get(), com.peco2282.bcreborn.factory.schematics.SchematicBlockEntityIgnoreState::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.factory.FactoryBlocks.AUTO_WORKBENCH.get(), com.peco2282.bcreborn.factory.schematics.SchematicAutoWorkbench::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.factory.FactoryBlocks.HOPPER.get(), SchematicBlockEntity::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.factory.FactoryBlocks.PLAIN_PIPE.get(), SchematicFree::new);
    schemes.registerSchematicBlock(BuildersBlock.ARCHITECT.get(), SchematicRotateMeta::new);
    schemes.registerSchematicBlock(BuildersBlock.BLUEPRINT_LIBRARY.get(), SchematicRotateMeta::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.core.CoreBlocks.BLUE_MARKER.get(), SchematicIgnore::new);
    schemes.registerSchematicBlock(com.peco2282.bcreborn.core.CoreBlocks.PATH_MARKER.get(), SchematicIgnore::new);
  }

  /**
   * The original vanilla schematics whose 1.7 block became a family of blocks in 1.20 (beds by colour, signs and
   * doors by wood, skulls by mob, ...). Rotating blocks without an inventory (logs, ladders, fence gates, vines, ...)
   * need nothing: the generic schematics turn the block state.
   */
  private static void registerVanillaFamilies(ISchematicRegistry schemes) {
    for (Block block : net.minecraftforge.registries.ForgeRegistries.BLOCKS) {
      if (!"minecraft".equals(com.peco2282.bcreborn.common.utils.RegistryKeys.of(block).getNamespace())) continue;
      if (block instanceof net.minecraft.world.level.block.BedBlock) {
        schemes.registerSchematicBlock(block, com.peco2282.bcreborn.builders.schematics.SchematicBed::new);
      } else if (block instanceof net.minecraft.world.level.block.WallSignBlock || block instanceof net.minecraft.world.level.block.WallHangingSignBlock) {
        schemes.registerSchematicBlock(block, () -> new com.peco2282.bcreborn.builders.schematics.SchematicSign(true));
      } else if (block instanceof net.minecraft.world.level.block.SignBlock) {
        schemes.registerSchematicBlock(block, () -> new com.peco2282.bcreborn.builders.schematics.SchematicSign(false));
      } else if (block instanceof net.minecraft.world.level.block.AbstractSkullBlock) {
        schemes.registerSchematicBlock(block, com.peco2282.bcreborn.builders.schematics.SchematicSkull::new);
      } else if (block instanceof net.minecraft.world.level.block.InfestedBlock) {
        schemes.registerSchematicBlock(block, com.peco2282.bcreborn.builders.schematics.SchematicSilverfish::new);
      } else if (block instanceof net.minecraft.world.level.block.DoorBlock && block != Blocks.IRON_DOOR) {
        schemes.registerSchematicBlock(block, () -> new com.peco2282.bcreborn.builders.schematics.SchematicDoor(new ItemStack(block.asItem())));
      } else if (block instanceof net.minecraft.world.level.block.DoublePlantBlock) {
        // Original: Blocks.double_plant is ignored.
        schemes.registerSchematicBlock(block, SchematicIgnore::new);
      } else if (block instanceof net.minecraft.world.level.block.StainedGlassPaneBlock) {
        schemes.registerSchematicBlock(block, com.peco2282.bcreborn.builders.schematics.SchematicGlassPane::new);
      } else if (block instanceof net.minecraft.world.level.block.LeavesBlock || block instanceof net.minecraft.world.level.block.SaplingBlock) {
        // Original SchematicMetadataMask: the type is kept, the decay / growth state is not compared.
        schemes.registerSchematicBlock(block, () -> new com.peco2282.bcreborn.builders.schematics.SchematicMetadataMask(3));
      } else if (block instanceof net.minecraft.world.level.block.ChestBlock || block instanceof net.minecraft.world.level.block.AbstractFurnaceBlock
        || block instanceof net.minecraft.world.level.block.DispenserBlock || block instanceof net.minecraft.world.level.block.HopperBlock
        || block instanceof net.minecraft.world.level.block.FenceGateBlock || block instanceof net.minecraft.world.level.block.TrapDoorBlock
        || block instanceof net.minecraft.world.level.block.AnvilBlock || block instanceof net.minecraft.world.level.block.VineBlock) {
        // Original SchematicRotateMeta (a SchematicTile): turned, with the contents as requirements.
        schemes.registerSchematicBlock(block, SchematicRotateMeta::new);
      }
    }
    schemes.registerSchematicBlock(Blocks.LADDER, com.peco2282.bcreborn.common.builder.schematics.SchematicRotateMetaSupported::new);
    schemes.registerSchematicBlock(Blocks.JACK_O_LANTERN, com.peco2282.bcreborn.builders.schematics.SchematicPumpkin::new);
  }

  @Override
  public void registerSchematicBlock(@Nullable Block block, @Nullable BlockState state, SchematicFactory<? extends SchematicBlock> factory) {
    if (block == null && state == null) {
      BCLog.logger.warn("Builder: Mod tried to register a null block schematic! Ignoring.");
      return;
    }
    if (block != null && state == null) {
      state = block.defaultBlockState();
    }
    if (schematicBlocks.containsKey(state)) {
      BCLog.logger.warn("Builder: BlockState {} is already associated with a schematic. Skipping.", state);
      return;
    }
    try {
      schematicBlocks.put(state, factory);
    } catch (IllegalArgumentException e) {
      BCLog.logger.warn("Builder: Could not register schematic for blockstate {}: {}", state, e.getMessage());
    }
  }

  @Override
  public void registerSchematicEntity(
    EntityType<? extends Entity> type,
    SchematicFactory<? extends SchematicEntity> factory) {
    if (schematicEntities.containsKey(type)) {
      BCLog.logger.warn("Builder: Entity {} is already associated with a schematic. Skipping.", EntityType.getKey(type));
      return;
    }
    try {
      schematicEntities.put(type, factory);
    } catch (IllegalArgumentException e) {
      BCLog.logger.warn("Builder: Could not register schematic for entity {}: {}", EntityType.getKey(type), e.getMessage());
    }
  }

  /**
   * Original {@code isAllowedForBuilding()}: supported, and neither the block nor its mod is in the builders'
   * excludedBlocks / excludedMods.
   */
  public boolean isAllowedForBuilding(BlockState state) {
    if (!isSupported(state)) return false;
    var key = com.peco2282.bcreborn.common.utils.RegistryKeys.of(state.getBlock());
    for (String id : com.peco2282.bcreborn.common.config.ConfigValues.orDefault(com.peco2282.bcreborn.builders.BuildersConfig::getExcludedBlocks, java.util.List.<String>of())) {
      if (key.toString().equals(id.trim().replace("\"", ""))) return false;
    }
    for (String mod : com.peco2282.bcreborn.common.config.ConfigValues.orDefault(com.peco2282.bcreborn.builders.BuildersConfig::getExcludedMods, java.util.List.<String>of())) {
      if (key.getNamespace().equals(mod.trim().replace("\"", ""))) return false;
    }
    return true;
  }

  public SchematicBlock createSchematicBlock(Block block) {
    return createSchematicBlock(block.defaultBlockState());
  }

  public SchematicBlock createSchematicBlock(BlockState state) {
    SchematicFactory<? extends SchematicBlock> factory = schematicBlocks.get(state);
    if (factory == null) {
      // The original keyed schematics by block + metadata; here a state falls back to its block's default state.
      factory = schematicBlocks.get(state.getBlock().defaultBlockState());
    }
    if (factory == null) return new SchematicRotatableBlock(state);

    SchematicBlock s = factory.create();
    s.state = state;
    return s;
  }

  @Nullable
  public SchematicEntity createSchematicEntity(EntityType<? extends Entity> type) {
    if (!schematicEntities.containsKey(type)) return null;

    SchematicFactory<? extends SchematicEntity> c = schematicEntities.get(type);
    SchematicEntity s = c.create();
    s.entity = type;
    return s;
  }

  /**
   * Whether this state, or its block's default state, has a schematic.
   */
  @Override
  public boolean isSupported(BlockState state) {
    return schematicBlocks.containsKey(state) || schematicBlocks.containsKey(state.getBlock().defaultBlockState());
  }
}
