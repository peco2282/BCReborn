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
package com.peco2282.bcreborn.factory.data;

import com.peco2282.bcreborn.BCRebornFactory;
import com.peco2282.bcreborn.common.data.BCBlockStateHelper;
import com.peco2282.bcreborn.factory.FactoryBlocks;
import com.peco2282.bcreborn.factory.block.FloodGateBlock;
import com.peco2282.bcreborn.factory.block.TankBlock;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.model.generators.ConfiguredModel;
import net.minecraftforge.client.model.generators.ModelBuilder.FaceRotation;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.common.data.ExistingFileHelper;

public class FactoryBlockStateProvider extends BCBlockStateHelper {
  public FactoryBlockStateProvider(PackOutput output, ExistingFileHelper exFileHelper) {
    super(output, BCRebornFactory.MODID, exFileHelper);
  }

  /** Original: an open side shows the valve, a side the wrench closed the plain texture; the top never changes. */
  private void floodGate() {
    ResourceLocation side = modLoc("block/flood_gate_block/side");
    ResourceLocation valve = modLoc("block/flood_gate_block/valve");
    ResourceLocation bottom = modLoc("block/flood_gate_block/bottom");
    ResourceLocation top = modLoc("block/flood_gate_block/top");

    var builder = getMultipartBuilder(FactoryBlocks.FLOOD_GATE.get());
    builder.part().modelFile(floodGateFace("flood_gate_top", Direction.UP, top)).addModel().end();
    FloodGateBlock.CLOSED.forEach((direction, closed) -> {
      for (boolean isClosed : new boolean[]{false, true}) {
        ResourceLocation texture = !isClosed ? valve : direction == Direction.DOWN ? bottom : side;
        Direction face = direction == Direction.DOWN ? Direction.DOWN : Direction.NORTH;
        String name = "flood_gate_" + face.getSerializedName() + "_" + (isClosed ? "closed" : "open");
        builder.part()
          .modelFile(floodGateFace(name, face, texture))
          .rotationY(direction == Direction.DOWN ? 0 : ((int) direction.toYRot() + 180) % 360)
          .addModel()
          .condition(closed, isClosed)
          .end();
      }
    });

    simpleBlockItem(FactoryBlocks.FLOOD_GATE.get(),
      models().cube("flood_gate_block", valve, top, valve, valve, valve, valve).texture("particle", side));
  }

  private ModelFile floodGateFace(String name, Direction face, ResourceLocation texture) {
    return models().getBuilder(name)
      .parent(new ModelFile.UncheckedModelFile(mcLoc("block/block")))
      .texture("face", texture)
      .texture("particle", texture)
      .element()
      .from(0, 0, 0).to(16, 16, 16)
      .face(face).texture("#face").cullface(face).end()
      .end();
  }

  @Override
  protected void registerStatesAndModels() {
    simpleBlockWithItem(
      FactoryBlocks.AUTO_WORKBENCH.get(),
      models().cubeBottomTop(
        "auto_workbench_block",
        modLoc("block/auto_workbench_block/side"),
        modLoc("block/auto_workbench_block/bottom"),
        modLoc("block/auto_workbench_block/top")
      )
    );

    floodGate();

    ModelFile miningWell = models().getBuilder("mining_well")
      .parent(models().getExistingFile(mcLoc("block/block")))
      .texture("particle", modLoc("block/mining_well_block/side"))
      .texture("back", modLoc("block/mining_well_block/back"))
      .texture("front", modLoc("block/mining_well_block/front"))
      .texture("side", modLoc("block/mining_well_block/side"))
      .texture("top", modLoc("block/mining_well_block/top"))
      .texture("bottom", modLoc("block/mining_well_block/bottom"))
      .element()
      .from(0, 0, 0).to(16, 16, 16)
      .face(Direction.NORTH).uvs(0, 0, 16, 16).texture("#front").end()
      .face(Direction.EAST).uvs(0, 0, 16, 16).texture("#side").end()
      .face(Direction.SOUTH).uvs(0, 0, 16, 16).texture("#back").end()
      .face(Direction.WEST).uvs(0, 0, 16, 16).texture("#side").end()
      .face(Direction.UP).uvs(0, 0, 16, 16).texture("#top").end()
      .face(Direction.DOWN).uvs(0, 0, 16, 16).texture("#bottom").end()
      .end()
      .transforms()
      .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).scale(.3F, .3F, .3F).end()
      .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).scale(.3F, .3F, .3F).end()
      .transform(ItemDisplayContext.GUI).rotation(22.5F, 135, 0).scale(.6F, .6F, .6F).end()
      .end();
    horizontalBlock(FactoryBlocks.MINING_WELL.get(), miningWell);
    itemModels().getBuilder("mining_well").parent(miningWell)
      .texture("hatch", modLoc("block/mining_well_block/item_hatch"))
      .renderType("cutout")
      .element()
      .from(0, 0, 0).to(16, 16, 16)
      .face(Direction.NORTH).uvs(0, 0, 16, 16).texture("#front").end()
      .face(Direction.EAST).uvs(0, 0, 16, 16).texture("#side").end()
      .face(Direction.SOUTH).uvs(0, 0, 16, 16).texture("#back").end()
      .face(Direction.WEST).uvs(0, 0, 16, 16).texture("#side").end()
      .face(Direction.UP).uvs(0, 0, 16, 16).texture("#top").end()
      .face(Direction.DOWN).uvs(0, 0, 16, 16).texture("#bottom").end()
      .end()
      // Original BlockHatched.getIconAbsolute(): the item shows the hatch on its top.
      .element()
      .from(0, 16.01F, 0).to(16, 16.01F, 16)
      .face(Direction.UP).uvs(0, 0, 16, 16).texture("#hatch").end()
      .end();

    simpleBlockWithItem(
      FactoryBlocks.PUMP.get(),
      models().cubeBottomTop(
        "pump",
        modLoc("block/pump_block/side"),
        modLoc("block/pump_block/bottom"),
        modLoc("block/pump_block/top")
      )
    );

    var tank = models().getBuilder("tank")
      .parent(models().getExistingFile(mcLoc("block/block")))
      .texture("particle", modLoc("block/tank_block/side"))
      .texture("side", modLoc("block/tank_block/side"))
      .texture("topbottom", modLoc("block/tank_block/topbottom"))
      .renderType("cutout")
      .element()
      .from(2, 0, 2).to(14, 16, 14)
      .face(Direction.NORTH).uvs(2, 0, 14, 16).texture("#side").end()
      .face(Direction.EAST).uvs(2, 0, 14, 16).texture("#side").end()
      .face(Direction.SOUTH).uvs(2, 0, 14, 16).texture("#side").end()
      .face(Direction.WEST).uvs(2, 0, 14, 16).texture("#side").end()
      .face(Direction.UP).uvs(2, 2, 14, 14).texture("#topbottom").cullface(Direction.UP).end()
      .face(Direction.DOWN).uvs(2, 2, 14, 14).texture("#topbottom").cullface(Direction.DOWN).end()
      .end()
      .transforms()
      .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).scale(.3F, .3F, .3F).end()
      .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).scale(.3F, .3F, .3F).end()
      .transform(ItemDisplayContext.GUI).rotation(22.5F, 45, 0).scale(.6F, .6F, .6F).end()
      .end();

    var tankStacked = models().getBuilder("tank_stacked")
      .parent(models().getExistingFile(mcLoc("block/block")))
      .texture("particle", modLoc("block/tank_block/side_stacked"))
      .texture("side", modLoc("block/tank_block/side_stacked"))
      .texture("topbottom", modLoc("block/tank_block/topbottom"))
      .renderType("cutout")
      .element()
      .from(2, 0, 2).to(14, 16, 14)
      .face(Direction.NORTH).uvs(2, 0, 14, 16).texture("#side").end()
      .face(Direction.EAST).uvs(2, 0, 14, 16).texture("#side").end()
      .face(Direction.SOUTH).uvs(2, 0, 14, 16).texture("#side").end()
      .face(Direction.WEST).uvs(2, 0, 14, 16).texture("#side").end()
      .face(Direction.UP).uvs(2, 2, 14, 14).texture("#topbottom").cullface(Direction.UP).end()
      .face(Direction.DOWN).uvs(2, 2, 14, 14).texture("#topbottom").cullface(Direction.DOWN).end()
      .end()
      .transforms()
      .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).scale(.3F, .3F, .3F).end()
      .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).scale(.3F, .3F, .3F).end()
      .transform(ItemDisplayContext.GUI).rotation(22.5F, 45, 0).scale(.6F, .6F, .6F).end()
      .end();

    getVariantBuilder(FactoryBlocks.TANK.get())
      .partialState()
      .with(TankBlock.IS_STACKED, false)
      .modelForState()
      .modelFile(tank)
      .addModel()

      .partialState()
      .with(TankBlock.IS_STACKED, true)
      .modelForState()
      .modelFile(tankStacked)
      .addModel();

    simpleBlockItem(FactoryBlocks.TANK.get(), tank);

    var hopperModel = models().getBuilder("hopper")
      .texture("particle", modLoc("block/hopper_block/bottom"))
      .parent(new ModelFile.UncheckedModelFile(mcLoc("builtin/entity")))
      .transforms()
      .transform(ItemDisplayContext.GROUND).translation(0, 3, 0).scale(0.25F).end()
      .transform(ItemDisplayContext.FIXED).scale(0.5F).end()
      .transform(ItemDisplayContext.GUI)
      .rotation(30, 160, 0)
      .translation(2, 3, 0)
      .scale(0.65F)
      .end()
      .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
      .rotation(30, 160, 0)
      .translation(0, 3, -2)
      .scale(0.25F)
      .end()
      .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)
      .rotation(30, 160, 0)
      .translation(0, 3, 0)
      .scale(0.35F)
      .end()
      .end();

    getVariantBuilder(FactoryBlocks.HOPPER.get())
      .partialState()
      .setModels(new ConfiguredModel(hopperModel));
    simpleBlockItem(FactoryBlocks.HOPPER.get(), hopperModel);

    // The refinery is drawn by its block entity renderer (ENTITYBLOCK_ANIMATED); the block model only gives the
    // break particles. Without a blockstate file the game logged a missing definition at every start.
    getVariantBuilder(FactoryBlocks.REFINERY.get())
      .partialState()
      .setModels(new ConfiguredModel(models().getBuilder("refinery")
        .texture("particle", modLoc("block/refinery_block/refinery"))));

    simpleBlockItem(FactoryBlocks.REFINERY.get(), models().getBuilder("refinery_inventory")
      .parent(models().getExistingFile(mcLoc("block/block")))
      .texture("refinery", modLoc("block/refinery_block/refinery"))

      .element()
      .from(0, 0, 0).to(8, 16, 8)
      .face(Direction.NORTH).uvs(0, 4, 2, 12).texture("#refinery").end()
      .face(Direction.EAST).uvs(2, 4, 4, 12).texture("#refinery").end()
      .face(Direction.SOUTH).uvs(4, 4, 6, 12).texture("#refinery").end()
      .face(Direction.WEST).uvs(6, 4, 8, 12).texture("#refinery").end()
      .face(Direction.UP).uvs(2, 0, 4, 4).texture("#refinery").end()
      .face(Direction.DOWN).uvs(4, 0, 6, 3.75F).texture("#refinery").end()
      .end()

      .element()
      .from(8, 0, 0).to(16, 16, 8)
      .face(Direction.NORTH).uvs(0, 4, 2, 12).texture("#refinery").end()
      .face(Direction.EAST).uvs(2, 4, 4, 12).texture("#refinery").end()
      .face(Direction.SOUTH).uvs(4, 4, 6, 12).texture("#refinery").end()
      .face(Direction.WEST).uvs(6, 4, 8, 12).texture("#refinery").end()
      .face(Direction.UP).uvs(2, 0, 4, 4).texture("#refinery").end()
      .face(Direction.DOWN).uvs(4, 0, 6, 3.75F).texture("#refinery").end()
      .end()

      .element()
      .from(4, 0, 8).to(12, 16, 16)
      .face(Direction.NORTH).uvs(0, 4, 2, 12).texture("#refinery").end()
      .face(Direction.EAST).uvs(2, 4, 4, 12).texture("#refinery").end()
      .face(Direction.SOUTH).uvs(4, 4, 6, 12).texture("#refinery").end()
      .face(Direction.WEST).uvs(6, 4, 8, 12).texture("#refinery").end()
      .face(Direction.UP).uvs(2, 0, 4, 4).texture("#refinery").end()
      .face(Direction.DOWN).uvs(4, 0, 6, 3.75F).texture("#refinery").end()
      .end()

      .element()
      .from(0, 0, 8).to(4, 4, 16)
      .face(Direction.NORTH).uvs(8, 14, 9, 16).texture("#refinery").end()
      .face(Direction.EAST).uvs(9, 14, 11, 16).texture("#refinery").end()
      .face(Direction.SOUTH).uvs(11, 14, 12, 16).texture("#refinery").end()
      .face(Direction.WEST).uvs(12, 14, 14, 16).texture("#refinery").end()
      .face(Direction.UP).uvs(9, 12, 11, 14).rotation(FaceRotation.CLOCKWISE_90).texture("#refinery").end()
      .face(Direction.DOWN).uvs(11, 12, 13, 14).rotation(FaceRotation.CLOCKWISE_90).texture("#refinery").end()
      .end()

      .element()
      .from(12, 0, 8).to(16, 4, 16)
      .face(Direction.NORTH).uvs(8, 14, 9, 16).texture("#refinery").end()
      .face(Direction.EAST).uvs(9, 14, 11, 16).texture("#refinery").end()
      .face(Direction.SOUTH).uvs(11, 14, 12, 16).texture("#refinery").end()
      .face(Direction.WEST).uvs(12, 14, 14, 16).texture("#refinery").end()
      .face(Direction.UP).uvs(9, 12, 11, 14).rotation(FaceRotation.CLOCKWISE_90).texture("#refinery").end()
      .face(Direction.DOWN).uvs(11, 12, 13, 14).rotation(FaceRotation.CLOCKWISE_90).texture("#refinery").end()
      .end()

      .transforms()
      .transform(ItemDisplayContext.GUI)
      .rotation(22.5F, 45F, 0F)
      .translation(0.25F, 0F, 0F)
      .scale(0.6F)
      .end()
      .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
      .scale(0.3F)
      .end()
      .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
      .scale(0.3F)
      .end()
      .end()
    );

    simpleBlockWithItem(FactoryBlocks.PLAIN_PIPE.get(), models().getBuilder("block/plain_pipe")
      .parent(models().getExistingFile(mcLoc("block/block")))
      .texture("particle", modLoc("block/plain_pipe_block/default"))
      .element()
      .from(4, 0, 4)
      .to(12, 16, 12)
      .face(Direction.NORTH).texture("#texture").uvs(4, 0, 12, 16).end()
      .face(Direction.SOUTH).texture("#texture").uvs(4, 0, 12, 16).end()
      .face(Direction.EAST).texture("#texture").uvs(4, 0, 12, 16).end()
      .face(Direction.WEST).texture("#texture").uvs(4, 0, 12, 16).end()
      .face(Direction.UP).texture("#texture").uvs(4, 4, 12, 12).end()
      .face(Direction.DOWN).texture("#texture").uvs(4, 4, 12, 12).end()
      .end()
      .renderType("cutout")
      .texture("texture", modLoc("block/plain_pipe_block/default")));
  }
}
