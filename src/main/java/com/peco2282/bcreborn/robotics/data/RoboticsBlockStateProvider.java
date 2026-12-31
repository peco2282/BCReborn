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
package com.peco2282.bcreborn.robotics.data;

import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.BCRebornRobotics;
import com.peco2282.bcreborn.common.data.BCBlockStateHelper;
import com.peco2282.bcreborn.robotics.RoboticsBlocks;
import com.peco2282.bcreborn.robotics.RoboticsItems;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.model.generators.ModelBuilder;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.common.data.ExistingFileHelper;

public class RoboticsBlockStateProvider extends BCBlockStateHelper {
  public RoboticsBlockStateProvider(PackOutput output, ExistingFileHelper exFileHelper) {
    super(output, BCRebornRobotics.MODID, exFileHelper);
  }

  @Override
  protected void registerStatesAndModels() {
    simpleBlockWithItem(RoboticsBlocks.REQUESTER.get(), models()
      .getBuilder("requester")
      .parent(models().getExistingFile(mcLoc("block/block")))
      .texture("particle", modLoc("block/requester/side"))
      .texture("back", modLoc("block/requester/back"))
      .texture("bottom", modLoc("block/requester/bottom"))
      .texture("front", modLoc("block/requester/front"))
      .texture("side", modLoc("block/requester/side"))
      .texture("top", modLoc("block/requester/top"))
      .element()
      .from(0, 0, 0)
      .to(16, 16, 16)
      .face(Direction.NORTH).uvs(0, 0, 16, 16).texture("#front").end()
      .face(Direction.EAST).uvs(0, 0, 16, 16).texture("#side").end()
      .face(Direction.SOUTH).uvs(0, 0, 16, 16).texture("#back").end()
      .face(Direction.WEST).uvs(0, 0, 16, 16).texture("#side").end()
      .face(Direction.UP).uvs(0, 0, 16, 16).texture("#top").end()
      .face(Direction.DOWN).uvs(0, 0, 16, 16).texture("#bottom").end()
      .end()
      .transforms()
      .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).scale(0.3F).end()
      .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).scale(0.3F).end()
      .transform(ItemDisplayContext.GUI).rotation(22.5F, 135, 0).scale(0.6F).end()
      .end()
    );

    // The planner has a facing (its front shows the map preview), so the model turns with it.
    zonePlanModel(models()
      .getBuilder("zone_plan")
      .parent(models().getExistingFile(mcLoc("block/block")))
      .texture("particle", modLoc("block/zone_plan/default"))
      .texture("back", modLoc("block/zone_plan/back"))
      .texture("default", modLoc("block/zone_plan/default"))
      .texture("front", modLoc("block/zone_plan/front"))
      .texture("left", modLoc("block/zone_plan/left"))
      .texture("right", modLoc("block/zone_plan/right"))
      .texture("top", modLoc("block/zone_plan/top"))
      .element()
      .from(0, 0, 0)
      .to(16, 16, 16)
      .face(Direction.NORTH).uvs(0, 0, 16, 16).texture("#front").end()
      .face(Direction.EAST).uvs(0, 0, 16, 16).texture("#left").end()
      .face(Direction.SOUTH).uvs(0, 0, 16, 16).texture("#back").end()
      .face(Direction.WEST).uvs(0, 0, 16, 16).texture("#right").end()
      .face(Direction.UP).uvs(0, 0, 16, 16).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90).texture("#top").end()
      .face(Direction.DOWN).uvs(0, 0, 16, 16).texture("#default").end()
      .end()
      .transforms()
      .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).scale(0.3F).end()
      .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).scale(0.3F).end()
      .transform(ItemDisplayContext.GUI).rotation(22.5F, 135, 0).scale(0.6F).end()
      .end());

    RoboticsItems.REDSTONE_BOARDS.getMap().forEach((k, v) -> {
      itemModels()
        .getBuilder(com.peco2282.bcreborn.common.utils.RegistryKeys.of(v).getPath())
        .parent(getExistingFile(mcLoc("item/generated")))
        .texture("layer0", modLoc("item/board/" + k));
    });

    itemModels().getBuilder("robot")
      .parent(new ModelFile.UncheckedModelFile(mcLoc("builtin/entity")));

    // Original RobotStationItemRenderer: the plate with the stem on top, a little right of and below the middle.
    itemModels().withExistingParent("robot_station", mcLoc("block/block"))
      .texture("texture", BCRebornTransport.location("block/pipes/pipe_robot_station"))
      .element().from(4, 3, 4).to(12, 4, 12).allFaces((side, face) -> face.texture("#texture")).end()
      .element().from(6.92F, 4, 6.92F).to(9.08F, 7, 9.08F).allFaces((side, face) -> face.texture("#texture")).end()
      .transforms()
      .transform(ItemDisplayContext.GUI).rotation(30, 225, 0).translation(1.2F, 0.4F, 0).scale(0.6875F).end()
      .end();
  }

  /** Original: the planner turns to face the player who placed it; the model's north face is its front. */
  private void zonePlanModel(ModelFile model) {
    horizontalBlock(RoboticsBlocks.ZONE_PLAN.get(), model);
    simpleBlockItem(RoboticsBlocks.ZONE_PLAN.get(), model);
  }
}
