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
package com.peco2282.bcreborn.robotics.statements;

import com.mojang.serialization.Codec;
import com.peco2282.bcreborn.BCRebornRobotics;
import com.peco2282.bcreborn.api.StackHelper;
import com.peco2282.bcreborn.api.items.IList;
import com.peco2282.bcreborn.api.robots.RobotEntityBase;
import com.peco2282.bcreborn.api.statements.*;
import com.peco2282.bcreborn.robotics.entity.RobotEntity;
import com.peco2282.bcreborn.robotics.item.RobotItem;
import com.peco2282.bcreborn.robotics.util.RobotUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class StatementParameterRobot extends StatementParameterItemStack {
  public static final StatementParameterRobot INSTANCE = new StatementParameterRobot();
  public static final Codec<StatementParameterRobot> CODEC = Codec.unit(INSTANCE);

  public StatementParameterRobot() {
    super(ItemStack.EMPTY);
  }

  public static boolean matches(IStatementParameter param, RobotEntityBase robot) {
    ItemStack stack = param.getItemStack();
    var board = robot.getBoard();
    if (!stack.isEmpty()) {
      if (stack.getItem() instanceof IList list) {
        if (board != null && list.matches(stack, RobotItem.createRobotStack(board.getNBTHandler(), robot.getEnergy()))) {
          return true;
        }
        for (ItemStack target : ((RobotEntity) robot).getWearables()) {
          if (!target.isEmpty() && list.matches(stack, target)) {
            return true;
          }
        }
      } else if (stack.getItem() instanceof RobotItem) {
        return board != null && RobotItem.getRobotNBT(stack) == board.getNBTHandler();
      } else if (robot instanceof RobotEntity) {
        for (ItemStack target : ((RobotEntity) robot).getWearables()) {
          if (!target.isEmpty() && StackHelper.isMatchingItem(stack, target, true, true)) {
            return true;
          }
        }
      }
    }
    return false;
  }

  @Override
  public void onClick(@Nullable IStatementContainer source, @Nullable IStatement stmt, ItemStack stack,
                      StatementMouseClick mouse) {
    if (stack.isEmpty() && (this.stack.isEmpty() || this.stack.getItem() instanceof RobotItem)) {
      // Original: after the last board the parameter is empty again.
      this.stack = RobotUtils.getNextBoard(this.stack, mouse.button() > 0)
        .map(nextBoard -> RobotItem.createRobotStack(nextBoard, 0)).orElse(ItemStack.EMPTY);
    } else {
      super.onClick(source, stmt, stack, mouse);
    }
  }

  @Override
  public ResourceLocation getUniqueTag() {
    return BCRebornRobotics.location("robot");
  }
}
