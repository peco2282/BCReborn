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
package com.peco2282.bcreborn.energy.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.phys.Vec3;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Original {@code BlockBuildCraftFluid}: a fluid block that can burn (and be a fire source), drag entities down
 * ("dense") and, if it burns, explodes in the Nether.
 * <p>
 * The switches are suppliers because oil reads them from the config ({@code oilCanBurn}, {@code oilIsDense}), which
 * the original applied after loading and which can change without a restart.
 */
public class BuildCraftFluidBlock extends LiquidBlock {
  /** Original {@code getFireSpreadSpeed()} of a flammable fluid. */
  public static final int FIRE_SPREAD_SPEED = 300;
  /** Original {@code newExplosion(..., 4F, true, true)}. */
  public static final float NETHER_EXPLOSION_POWER = 4.0F;

  private final BooleanSupplier flammable;
  private final int flammability;
  private final BooleanSupplier dense;
  private final int lightOpacity;
  /** Original setParticleColor(): the colour of the drops under the fluid (oil kept the default black). */
  private float particleRed, particleGreen, particleBlue;

  public BuildCraftFluidBlock setParticleColor(float red, float green, float blue) {
    this.particleRed = red;
    this.particleGreen = green;
    this.particleBlue = blue;
    return this;
  }

  /**
   * Original {@code randomDisplayTick()}: now and then a drop falls from under the block below the fluid, when that
   * block has a solid top and the one under it is open.
   */
  // blocksMotion() is the 1.7 Material.blocksMovement() the original checked; 1.20.1 has no replacement.
  @SuppressWarnings("deprecation")
  @Override
  @net.minecraftforge.api.distmarker.OnlyIn(net.minecraftforge.api.distmarker.Dist.CLIENT)
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    super.animateTick(state, level, pos, random);
    if (random.nextInt(10) == 0
      && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
      && !level.getBlockState(pos.below(2)).blocksMotion()) {
      net.minecraft.client.Minecraft.getInstance().particleEngine.add(new FluidDripParticle(
        (net.minecraft.client.multiplayer.ClientLevel) level, pos.getX() + random.nextFloat(), pos.getY() - 1.05D,
        pos.getZ() + random.nextFloat(), particleRed, particleGreen, particleBlue));
    }
  }

  public BuildCraftFluidBlock(Supplier<? extends FlowingFluid> fluid, Properties properties,
                              BooleanSupplier flammable, int flammability, BooleanSupplier dense, int lightOpacity) {
    super(fluid, properties);
    this.flammable = flammable;
    this.flammability = flammability;
    this.dense = dense;
    this.lightOpacity = lightOpacity;
  }

  /** Original {@code setLightOpacity()}: how much light each block of the fluid takes. */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
    return lightOpacity;
  }

  public boolean isFlammableFluid() {
    return flammable.getAsBoolean();
  }

  public boolean isDense() {
    return dense.getAsBoolean();
  }

  /** Original {@code isFluidExplosive()}: only in the Nether (here: an ultra warm dimension, like water evaporating). */
  public static boolean isFluidExplosive(Level level) {
    return level.dimensionType().ultraWarm();
  }

  // ---------------------------------------------------------------- fire

  @Override
  public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    return isFlammableFluid();
  }

  @Override
  public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    return flammability;
  }

  @Override
  public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    return isFlammableFluid() ? FIRE_SPREAD_SPEED : 0;
  }

  /** Original: a flammable fluid that does not burn away (oil, flammability 0) keeps a fire on top of it alight. */
  @Override
  public boolean isFireSource(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos, Direction direction) {
    return isFlammableFluid() && flammability == 0;
  }

  // ---------------------------------------------------------------- Nether explosion

  /**
   * Original {@code updateTick()}: the 1.7 fluid ticked when placed or when a neighbour changed. A 1.20 fluid ticks
   * as a fluid, so the block schedules a block tick of its own at the same moments.
   */
  @Override
  public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
    super.onPlace(state, level, pos, oldState, moving);
    scheduleExplosionCheck(level, pos, 1);
  }

  @Override
  public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
    super.neighborChanged(state, level, pos, block, fromPos, moving);
    scheduleExplosionCheck(level, pos, 1);
  }

  private void scheduleExplosionCheck(Level level, BlockPos pos, int delay) {
    if (!level.isClientSide && isFlammableFluid() && isFluidExplosive(level) && !level.getBlockTicks().hasScheduledTick(pos, this)) {
      level.scheduleTick(pos, this, delay);
    }
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (isFlammableFluid() && isFluidExplosive(level)) {
      // Original: removed without block updates, then a burning explosion.
      level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
      level.explode(null, pos.getX(), pos.getY(), pos.getZ(), NETHER_EXPLOSION_POWER, true, Level.ExplosionInteraction.BLOCK);
    }
  }

  /** Original {@code onBlockExploded()}: neighbouring BuildCraft fluid is woken up, so the explosion chains. */
  @Override
  public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
    for (Direction side : Direction.values()) {
      BlockPos other = pos.relative(side);
      BlockState neighbour = level.getBlockState(other);
      if (neighbour.getBlock() instanceof BuildCraftFluidBlock fluid) {
        fluid.scheduleExplosionCheck(level, other, 2);
      } else {
        level.neighborChanged(other, this, pos);
      }
    }
    wasExploded(level, pos, explosion);
  }

  @Override
  public boolean canDropFromExplosion(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
    return false;
  }

  // ---------------------------------------------------------------- density

  /** Original {@code onEntityCollidedWithBlock()}: a dense fluid holds entities and pulls them down. */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
    super.entityInside(state, level, pos, entity);
    if (!isDense()) return;
    Vec3 motion = entity.getDeltaMovement();
    double y = Math.min(0.0, motion.y);
    if (y < -0.05) y *= 0.05;
    double x = Math.max(-0.05, Math.min(0.05, motion.x * 0.05));
    double z = Math.max(-0.05, Math.min(0.05, motion.z * 0.05));
    entity.setDeltaMovement(x, y - 0.05, z);
  }
}
