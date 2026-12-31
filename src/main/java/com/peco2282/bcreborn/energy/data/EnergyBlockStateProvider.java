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
package com.peco2282.bcreborn.energy.data;

import com.peco2282.bcreborn.BCRebornEnergy;
import com.peco2282.bcreborn.common.data.BCBlockStateHelper;
import com.peco2282.bcreborn.energy.EnergyBlocks;
import com.peco2282.bcreborn.energy.EnergyFluids;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.common.data.ExistingFileHelper;

public class EnergyBlockStateProvider extends BCBlockStateHelper {
  public EnergyBlockStateProvider(PackOutput output, ExistingFileHelper exFileHelper) {
    super(output, BCRebornEnergy.MODID, exFileHelper);
  }

  private static String getName(Block block) {
    return com.peco2282.bcreborn.common.utils.RegistryKeys.of(block).getPath();
  }

  @Override
  protected void registerStatesAndModels() {

    // creative_engine / stone_engine / iron_engine（エネルギー）
    simpleEngine(EnergyBlocks.CREATIVE_ENGINE.get());
    simpleEngine(EnergyBlocks.STONE_ENGINE.get());
    simpleEngine(EnergyBlocks.IRON_ENGINE.get());


    liquidBlock(EnergyFluids.OIL_BLOCK.get(), modLoc("block/fluids/oil_still"));
    liquidBlock(EnergyFluids.FUEL_BLOCK.get(), modLoc("block/fluids/fuel_still"));

    basicItem(EnergyFluids.OIL_BUCKET.get());
    basicItem(EnergyFluids.FUEL_BUCKET.get());

    getItemBuilder("creative_engine").parent(new ModelFile.UncheckedModelFile(mcLoc("builtin/entity")));
    getItemBuilder("iron_engine").parent(new ModelFile.UncheckedModelFile(mcLoc("builtin/entity")));
    getItemBuilder("stone_engine").parent(new ModelFile.UncheckedModelFile(mcLoc("builtin/entity")));
  }

  private void liquidBlock(Block block, ResourceLocation model) {
    // 液体は液体モデルで描画する
    simpleBlock(block, models().getBuilder(model.getPath()).texture("particle", model));
  }

  private void simpleEngine(Block block) {
    // BERで描画するため builtin/entity モデルを使用
    ModelFile model = new ModelFile.UncheckedModelFile(mcLoc("builtin/entity"));
    // The original breaks into pieces of the engine's icon.
    simpleBlock(block, models().getBuilder(getName(block)).parent(model)
      .texture("particle", modLoc("block/" + getName(block) + "/icon")));

    itemModels()
      .getBuilder(getName(block))
      .parent(model)
      .transforms()
      .transform(ItemDisplayContext.GROUND).translation(0, 3, 0).scale(0.25F).end()
      .transform(ItemDisplayContext.FIXED).scale(0.5F).end()
      .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(30, 160, 0).translation(0, 3, -2).scale(0.23F, 0.23F, 0.23F).end()
      .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(30, 160, 0).translation(0, 3, 0).scale(0.375F, 0.375F, 0.375F).end()
      .transform(ItemDisplayContext.GUI).rotation(30, 160, 0).translation(2, 3, 0).scale(0.5325F, 0.5325F, 0.5325F).end()
      .end();
  }
}
