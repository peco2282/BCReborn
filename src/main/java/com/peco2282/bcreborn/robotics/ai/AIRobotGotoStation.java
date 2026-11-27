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
package com.peco2282.bcreborn.robotics.ai;


import com.peco2282.bcreborn.api.robots.AIRobot;
import com.peco2282.bcreborn.api.robots.DockingStation;
import com.peco2282.bcreborn.api.robots.RobotEntityBase;
import com.peco2282.bcreborn.robotics.RoboticsAIType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public class AIRobotGotoStation extends AIRobot<AIRobotGotoStation> {

  private BlockPos stationIndex;
  private Direction stationSide;

  public AIRobotGotoStation(RobotEntityBase iRobot) {
    super(RoboticsAIType.GOTO_STATION, iRobot);
  }

  public AIRobotGotoStation(RobotEntityBase iRobot, DockingStation<?> station) {
    this(iRobot);

    stationIndex = station.pos();
    stationSide = station.side();
    setSuccess(false);
  }

  @Override
  public void start() {
    DockingStation<?> station = robot.getRegistry().getStation(stationIndex, stationSide);

    if (station == null) {
      terminate();
    } else if (station == robot.getDockingStation()) {
      setSuccess(true);
      terminate();
    } else {
      // Original: the robot takes the station itself; undock() releases it when the robot leaves again. (A block
      // reservation here was never released, so a robot could reach each station only once.)
      if (station.take(robot)) {
        startDelegateAI(new AIRobotGotoBlock(robot,
          station.x() + station.side().getStepX(),
          station.y() + station.side().getStepY(),
          station.z() + station.side().getStepZ()));
      } else {
        terminate();
      }
    }
  }

  @Override
  public void delegateAIEnded(AIRobot<?> ai) {
    DockingStation<?> station = robot.getRegistry().getStation(stationIndex, stationSide);

    if (station == null) {
      terminate();
    } else if (ai instanceof AIRobotGotoBlock) {
      if (ai.success()) {
        startDelegateAI(new AIRobotStraightMoveTo(robot,
          stationIndex.getX() + 0.5F + stationSide.getStepX() * 0.5F,
          stationIndex.getY() + 0.5F + stationSide.getStepY() * 0.5F,
          stationIndex.getZ() + 0.5F + stationSide.getStepZ() * 0.5F));
      } else {
        terminate();
      }
    } else {
      setSuccess(true);
      if (stationSide.getStepY() == 0) {
        robot.aimItemAt(stationIndex.getX() + 2 * stationSide.getStepX(), stationIndex.getY(),
          stationIndex.getZ() + 2 * stationSide.getStepZ());
      } else {
        robot.aimItemAt(Mth.floor(robot.getAimYaw() / 90f) * 90f + 180f, robot.getAimPitch());
      }
      robot.dock(station);
      terminate();
    }
  }

  @Override
  public boolean canLoadFromNBT() {
    return true;
  }

  @Override
  public void writeSelfToNBT(CompoundTag nbt) {
    nbt.putLong("stationIndex", stationIndex.asLong());
    nbt.putByte("stationSide", (byte) stationSide.ordinal());
  }

  @Override
  public void loadSelfFromNBT(CompoundTag nbt) {
    stationIndex = BlockPos.of(nbt.getLong("stationIndex"));
    stationSide = Direction.values()[nbt.getByte("stationSide")];
  }
}
