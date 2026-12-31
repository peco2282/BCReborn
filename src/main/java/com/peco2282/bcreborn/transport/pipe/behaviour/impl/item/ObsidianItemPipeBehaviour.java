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
package com.peco2282.bcreborn.transport.pipe.behaviour.impl.item;

import com.peco2282.bcreborn.common.item.EnergyStorage;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.behaviour.ItemPipeBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.vehicle.AbstractMinecartContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Original {@code PipeItemsObsidian}: sucks item entities (and arrows) into the pipe.
 * <ul>
 *   <li>Battery {@code RFBattery(2560, 640, 0)}, filled by engines ({@link PipeBlockEntity}).</li>
 *   <li>Only with exactly one connection: it sucks from the side opposite to it ({@code getOpenOrientation}).</li>
 *   <li>Every tick, distances 1 to 4 are tried in turn; an idle tick costs 5 RF. An item costs
 *   {@code 10 * count * distance} RF; an item touching the pipe (distance 0) is free.</li>
 *   <li>A storage minecart at distance 1 gives one stack for 10 RF.</li>
 *   <li>Items the pipe dropped itself are left alone for 200 ticks ({@code entityDropTime}).</li>
 * </ul>
 */
public class ObsidianItemPipeBehaviour implements ItemPipeBehaviour {

  public static final ObsidianItemPipeBehaviour INSTANCE = new ObsidianItemPipeBehaviour();

  /** Original {@code entityDropTime}: game time until which an item this pipe dropped is not sucked back. */
  private static final String DROP_TIME = "bcreborn:obsidian_drop_time";

  private ObsidianItemPipeBehaviour() {
  }

  @Override
  public void tick(PipeBlockEntity pipe, Level level, BlockPos pos, BlockState state) {
    if (level.isClientSide) return;
    EnergyStorage battery = pipe.getBattery();
    if (battery == null || battery.getEnergyStored() <= 0) return;
    for (int distance = 1; distance < 5; distance++) {
      if (suckItem(pipe, level, pos, state, distance)) return;
    }
    battery.useEnergy(0, 5, false);
  }

  /** Original {@code onEntityCollidedWithBlock}: an item touching the pipe is taken without energy. */
  public void onEntityInside(PipeBlockEntity pipe, Level level, BlockPos pos, BlockState state, Entity entity) {
    if (level.isClientSide || !entity.isAlive()) return;
    if (canSuck(pipe, level, entity, 0)) {
      pullItemIntoPipe(pipe, level, pos, state, entity, 0);
    }
  }

  @Override
  public void onItemDropped(PipeBlockEntity pipe, ItemEntity entity) {
    entity.getPersistentData().putLong(DROP_TIME, entity.level().getGameTime() + 200);
  }

  private boolean suckItem(PipeBlockEntity pipe, Level level, BlockPos pos, BlockState state, int distance) {
    AABB box = getSuckingBox(pos, getOpenOrientation(state), distance);
    if (box == null) return false;
    for (Entity entity : level.getEntities((Entity) null, box, e -> true)) {
      if (canSuck(pipe, level, entity, distance)) {
        pullItemIntoPipe(pipe, level, pos, state, entity, distance);
        return true;
      }
      if (distance == 1 && entity instanceof AbstractMinecartContainer cart && cart.isAlive() && pullFromCart(pipe, state, cart)) {
        return true;
      }
    }
    return false;
  }

  /** Original: one stack out of a storage minecart for 10 RF. */
  private boolean pullFromCart(PipeBlockEntity pipe, BlockState state, AbstractMinecartContainer cart) {
    for (int slot = 0; slot < cart.getContainerSize(); slot++) {
      ItemStack stack = cart.getItem(slot);
      if (stack.isEmpty()) continue;
      if (pipe.getBattery().useEnergy(10, 10, false) <= 0) return false;
      Direction open = getOpenOrientation(state);
      pipe.injectItem(cart.removeItemNoUpdate(slot), open);
      cart.setChanged();
      return true;
    }
    return false;
  }

  /** Original {@code getSuckingBox}: the slab {@code distance} blocks away on the open side, widened by the distance. */
  private static @Nullable AABB getSuckingBox(BlockPos pos, @Nullable Direction orientation, int distance) {
    if (orientation == null) return null;
    AABB box = new AABB(pos).move(orientation.getStepX() * distance, orientation.getStepY() * distance, orientation.getStepZ() * distance);
    return box.inflate(orientation.getAxis() == Direction.Axis.X ? 0 : distance,
      orientation.getAxis() == Direction.Axis.Y ? 0 : distance,
      orientation.getAxis() == Direction.Axis.Z ? 0 : distance);
  }

  private static boolean canSuck(PipeBlockEntity pipe, Level level, Entity entity, int distance) {
    if (!entity.isAlive() || pipe.getBattery() == null) return false;
    int energy = pipe.getBattery().getEnergyStored();
    if (entity instanceof ItemEntity item) {
      if (item.getItem().isEmpty()) return false;
      if (item.getPersistentData().getLong(DROP_TIME) >= level.getGameTime()) return false;
      return energy >= distance * 10;
    }
    // Original EntityArrow is only the plain arrow: a trident, spectral or tipped arrow would come out as one.
    if (entity instanceof net.minecraft.world.entity.projectile.Arrow arrow && arrow.getColor() == -1) {
      return arrow.pickup == AbstractArrow.Pickup.ALLOWED && energy >= distance * 10;
    }
    return false;
  }

  private static void pullItemIntoPipe(PipeBlockEntity pipe, Level level, BlockPos pos, BlockState state, Entity entity, int distance) {
    Direction open = getOpenOrientation(state);
    if (open == null) return;
    EnergyStorage battery = pipe.getBattery();
    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.2F,
      ((level.random.nextFloat() - level.random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
    ItemStack stack;
    double speed = 0.01;
    if (entity instanceof ItemEntity item) {
      ItemStack contained = item.getItem();
      // Original obsidianPipePickup(): nearby clients see the item fly into the pipe (sent before it is removed).
      com.peco2282.bcreborn.common.packet.BCNetworkManager.sendToNear(net.minecraft.world.phys.Vec3.atCenterOf(pos), level.dimension(),
        new com.peco2282.bcreborn.common.packet.s2c.PipePickupPacket(item.getId(), pos), 64);
      int energyUsed = Math.min(10 * contained.getCount() * distance, battery.getEnergyStored());
      if (distance == 0 || energyUsed / distance / 10 == contained.getCount()) {
        stack = contained.copy();
        item.discard();
      } else {
        stack = contained.split(energyUsed / distance / 10);
        item.setItem(contained);
      }
      battery.useEnergy(energyUsed, energyUsed, false);
      speed = Math.sqrt(item.getDeltaMovement().lengthSqr()) / 2F - 0.05;
      if (speed < 0.01) speed = 0.01;
    } else if (entity instanceof AbstractArrow && battery.useEnergy(distance * 10, distance * 10, false) > 0) {
      stack = new ItemStack(Items.ARROW);
      entity.discard();
    } else {
      return;
    }
    if (stack.isEmpty()) return;
    // The item enters through the open side and travels towards the connection.
    pipe.injectItemWithSpeed(stack, open, (float) speed);
  }

  /**
   * Original {@code Pipe.getOpenOrientation()}: the side opposite to the only connection; null (UNKNOWN) with no or
   * several connections, and then nothing is sucked.
   */
  private static @Nullable Direction getOpenOrientation(BlockState state) {
    Direction connection = null;
    for (Direction dir : Direction.values()) {
      var prop = PipeBlock.PROPERTY_MAP.get(dir);
      if (prop != null && state.getValue(prop)) {
        if (connection != null) return null;
        connection = dir;
      }
    }
    return connection == null ? null : connection.getOpposite();
  }
}
