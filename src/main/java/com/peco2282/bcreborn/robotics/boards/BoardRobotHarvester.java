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
package com.peco2282.bcreborn.robotics.boards;

import com.peco2282.bcreborn.api.boards.RedstoneBoardRobotNBT;
import com.peco2282.bcreborn.api.core.BuildCraftAPI;
import com.peco2282.bcreborn.api.robots.AIRobot;
import com.peco2282.bcreborn.api.robots.RobotEntityBase;
import com.peco2282.bcreborn.robotics.RoboticsAIType;
import com.peco2282.bcreborn.robotics.RoboticsRedstoneRobots;
import com.peco2282.bcreborn.robotics.ai.AIRobotHarvest;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

public class BoardRobotHarvester extends BoardRobotGenericSearchBlock<BoardRobotHarvester> {

  public BoardRobotHarvester(RobotEntityBase iRobot) {
    super(RoboticsAIType.HARVESTER, iRobot);
  }

  public BoardRobotHarvester(RobotEntityBase iRobot, CompoundTag nbt) {
    super(RoboticsAIType.HARVESTER, iRobot);
  }

  @Override
  public RedstoneBoardRobotNBT getNBTHandler() {
    return RoboticsRedstoneRobots.ROBOT_HARVESTER.get();
  }

  @Override
  public boolean isExpectedBlock(Level world, int x, int y, int z) {
    return BuildCraftAPI.getWorldProperty("harvestable").get(world, new BlockPos(x, y, z));
  }

  @Override
  public void update() {
    BlockPos found = blockFound();
    if (found != null) {
      startDelegateAI(new AIRobotHarvest(robot, found));
    } else {
      super.update();
    }
  }

  @Override
  public void delegateAIEnded(AIRobot<?> ai) {
    if (ai instanceof AIRobotHarvest) {
      releaseBlockFound(ai.success());
    }
    super.delegateAIEnded(ai);
  }
}
