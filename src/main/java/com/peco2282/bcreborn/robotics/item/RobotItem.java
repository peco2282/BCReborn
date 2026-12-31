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
package com.peco2282.bcreborn.robotics.item;

import com.peco2282.bcreborn.api.robots.RobotEntityBase;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import com.peco2282.bcreborn.api.RegistryUtil;
import com.peco2282.bcreborn.api.boards.RedstoneBoardRobotNBT;
import com.peco2282.bcreborn.api.robots.DockingStation;
import com.peco2282.bcreborn.api.robots.IRobotRegistry;
import com.peco2282.bcreborn.api.robots.RobotManager;
import com.peco2282.bcreborn.api.transport.pluggable.PipePluggable;
import com.peco2282.bcreborn.common.item.BuildCraftItem;
import com.peco2282.bcreborn.robotics.RoboticsItems;
import com.peco2282.bcreborn.robotics.RoboticsRedstoneRobots;
import com.peco2282.bcreborn.robotics.boards.RedstoneBoardRobotEmptyNBT;
import com.peco2282.bcreborn.robotics.entity.RobotEntity;
import com.peco2282.bcreborn.robotics.render.RobotItemRenderer;
import com.peco2282.bcreborn.robotics.station.RobotStationPluggable;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.behaviour.impl.IronPipeLogic;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class RobotItem extends BuildCraftItem {

  public RobotItem() {
    super(new Properties().stacksTo(1));
  }

  public static RedstoneBoardRobotNBT getRobotNBT(ItemStack stack) {
    return getRobotNBT(getNBT(stack));
  }

  public static int getEnergy(ItemStack stack) {
    return getEnergy(getNBT(stack));
  }

  /**
   * Original {@code ItemRobot.addInformation()}: the board's description and how charged the robot is, coloured from
   * green (80% and more) to dark red.
   */
  @Override
  public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
    CompoundTag cpt = getNBT(stack);
    RedstoneBoardRobotNBT board = getRobotNBT(cpt);
    if (board instanceof RedstoneBoardRobotEmptyNBT) return;
    board.addInformation(stack, level, tooltip, flag);
    int energy = getEnergy(cpt);
    int pct = energy * 100 / RobotEntityBase.MAX_ENERGY;
    Component info;
    if (energy >= RobotEntityBase.MAX_ENERGY) {
      info = Component.translatable("tip.gate.fullcharge");
    } else if (energy <= 0) {
      info = Component.translatable("tip.gate.nocharge");
    } else {
      info = Component.literal(pct + "% ").append(Component.translatable("tip.gate.charged"));
    }
    net.minecraft.ChatFormatting colour = pct >= 80 ? net.minecraft.ChatFormatting.GREEN : pct >= 50 ? net.minecraft.ChatFormatting.YELLOW
      : pct >= 30 ? net.minecraft.ChatFormatting.GOLD : pct >= 20 ? net.minecraft.ChatFormatting.RED : net.minecraft.ChatFormatting.DARK_RED;
    tooltip.add(info.copy().withStyle(colour));
  }

  public static ItemStack createRobotStack(RedstoneBoardRobotNBT board, int energy) {
    ItemStack robot = new ItemStack(RoboticsItems.ROBOT.get());
    CompoundTag boardCpt = new CompoundTag();
    board.createBoard(boardCpt);
    CompoundTag itemData = robot.getOrCreateTag();
    itemData.put("board", boardCpt);
    itemData.putInt("energy", energy);
    return robot;
  }

  private static CompoundTag getNBT(ItemStack stack) {
    CompoundTag cpt = stack.getOrCreateTag();
    if (!cpt.contains("board")) {
      CompoundTag boardCpt = new CompoundTag();
      RoboticsRedstoneRobots.EMPTY.get().createBoard(boardCpt);
      cpt.put("board", boardCpt);
    }
    return cpt;
  }

  private static RedstoneBoardRobotNBT getRobotNBT(CompoundTag cpt) {
    CompoundTag boardCpt = cpt.getCompound("board");
    return (RedstoneBoardRobotNBT) RegistryUtil.getRedstoneBoard(boardCpt);
  }

  private static int getEnergy(CompoundTag cpt) {
    return cpt.getInt("energy");
  }

  private static void setEnergy(CompoundTag cpt, int energy) {
    cpt.putInt("energy", energy);
  }

  /**
   * Original ItemRobot implemented IEnergyContainerItem; here the same behaviour is exposed as the Forge energy
   * capability. A robot without a board holds no energy.
   */
  @Override
  public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
    return new ICapabilityProvider() {
      private final LazyOptional<IEnergyStorage> energy = LazyOptional.of(() -> new RobotEnergy(stack));

      @Override
      public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        return ForgeCapabilities.ENERGY.orEmpty(cap, energy);
      }
    };
  }

  private record RobotEnergy(ItemStack stack) implements IEnergyStorage {
    private boolean hasBoard() {
      return !(getRobotNBT(getNBT(stack)) instanceof RedstoneBoardRobotEmptyNBT);
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
      if (!hasBoard()) {
        return 0;
      }
      CompoundTag cpt = getNBT(stack);
      int currentEnergy = getEnergy(cpt);
      int energyReceived = Math.max(0, Math.min(RobotEntityBase.MAX_ENERGY - currentEnergy, maxReceive));
      if (!simulate) {
        setEnergy(cpt, currentEnergy + energyReceived);
      }
      return energyReceived;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
      if (!hasBoard()) {
        return 0;
      }
      CompoundTag cpt = getNBT(stack);
      int currentEnergy = getEnergy(cpt);
      int energyExtracted = Math.max(0, Math.min(currentEnergy, maxExtract));
      if (!simulate) {
        setEnergy(cpt, currentEnergy - energyExtracted);
      }
      return energyExtracted;
    }

    @Override
    public int getEnergyStored() {
      return hasBoard() ? getEnergy(getNBT(stack)) : 0;
    }

    @Override
    public int getMaxEnergyStored() {
      return hasBoard() ? RobotEntityBase.MAX_ENERGY : 0;
    }

    @Override
    public boolean canExtract() {
      return true;
    }

    @Override
    public boolean canReceive() {
      return true;
    }
  }

  @Override
  public int getMaxStackSize(ItemStack stack) {
    CompoundTag cpt = getNBT(stack);
    RedstoneBoardRobotNBT boardNBT = getRobotNBT(cpt);

    if (!(boardNBT instanceof RedstoneBoardRobotEmptyNBT)) {
      return 1;
    } else {
      return 16;
    }
  }

  @Override
  public InteractionResult useOn(UseOnContext context) {
    Level level = context.getLevel();
    if (level.isClientSide) {
      return InteractionResult.PASS;
    }

    BlockEntity tile = level.getBlockEntity(context.getClickedPos());
    if (!(tile instanceof PipeBlockEntity pipe)) {
      return InteractionResult.PASS;
    }

    // Original: the station that is aimed at, whichever of its faces was clicked.
    Direction arm = IronPipeLogic.resolveHitArm(context.getClickedPos(), context.getHitResult());
    Direction side = arm != null ? arm : context.getClickedFace();
    PipePluggable<?> pluggable = pipe.sideProperties.pluggables[side.ordinal()];
    if (!(pluggable instanceof RobotStationPluggable stationPluggable)) {
      return InteractionResult.PASS;
    }

    DockingStation<?> station = stationPluggable.getStation();
    if (station == null || station.isTaken()) {
      Player player = context.getPlayer();
      if (player != null) {
        player.displayClientMessage(Component.translatable("chat.bcrebornrobotics.station_taken"), true);
      }
      return InteractionResult.FAIL;
    }

    ItemStack stack = context.getItemInHand();
    CompoundTag cpt = getNBT(stack);
    RedstoneBoardRobotNBT boardNBT = getRobotNBT(cpt);

    if (boardNBT instanceof RedstoneBoardRobotEmptyNBT) {
      Player player = context.getPlayer();
      if (player != null) {
        player.displayClientMessage(Component.translatable("chat.bcrebornrobotics.robot_empty"), true);
      }
      return InteractionResult.PASS;
    }

    IRobotRegistry registry = RobotManager.serverRegistry(level);

    RobotEntity robot = new RobotEntity(level, boardNBT);
    // Original ItemRobot.onItemUse(): a protection mod may veto the placement.
    if (net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
      new com.peco2282.bcreborn.api.events.RobotEvent.Place(robot, context.getPlayer()))) {
      return InteractionResult.FAIL;
    }
    robot.setUniqueRobotId(registry.getNextRobotId());
    robot.setPos(station.x() + 0.5, station.y() + 0.5, station.z() + 0.5);
    robot.getBattery().receiveEnergy(getEnergy(cpt), false);

    if (level.addFreshEntity(robot)) {
      if (station.takeAsMain(robot)) {
        robot.dock(station);
        Player player = context.getPlayer();
        if (player == null || !player.getAbilities().instabuild) {
          stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
      } else {
        robot.discard(); // Fails to take station, remove robot
      }
    }

    return InteractionResult.PASS;
  }

  @Override
  public void initializeClient(Consumer<IClientItemExtensions> consumer) {
    consumer.accept(new IClientItemExtensions() {
      @Override
      public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        return RobotItemRenderer.INSTANCE;
      }
    });
  }
}
