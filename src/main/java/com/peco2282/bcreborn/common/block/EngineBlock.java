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
package com.peco2282.bcreborn.common.block;

import net.minecraft.world.level.block.SoundType;
import com.peco2282.bcreborn.api.IToolWrench;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

public abstract class EngineBlock extends BuildCraftBlock {
  public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

  /** The fuel in the slot; engines without an inventory drop nothing. */
  @Override
  protected boolean dropsContainerOnRemove() {
    return true;
  }

  // Original BlockEngineBase boxes: a half-block base and the trunk towards the output. They are the outline, what the
  // player aims at and the collision (addCollisionBoxesToList), so only the face behind the base is solid.
  public static final VoxelShape SHAPE_UP =
    Shapes.or(box(0, 0, 0, 16, 8, 16), box(4, 8, 4, 12, 16, 12));
  public static final VoxelShape SHAPE_DOWN =
    Shapes.or(box(0, 8, 0, 16, 16, 16), box(4, 0, 4, 12, 8, 12));
  public static final VoxelShape SHAPE_SOUTH =
    Shapes.or(box(0, 0, 0, 16, 16, 8), box(4, 4, 8, 12, 12, 16));
  public static final VoxelShape SHAPE_NORTH =
    Shapes.or(box(0, 0, 8, 16, 16, 16), box(4, 4, 0, 12, 12, 8));
  public static final VoxelShape SHAPE_EAST =
    Shapes.or(box(0, 0, 0, 8, 16, 16), box(8, 4, 4, 16, 12, 12));
  public static final VoxelShape SHAPE_WEST =
    Shapes.or(box(8, 0, 0, 16, 16, 16), box(0, 4, 4, 8, 12, 12));

  public EngineBlock(Properties p_49795_) {
    super(p_49795_);
    this.registerDefaultState(this.getStateDefinition().any().setValue(ACTIVE, false).setValue(FACING, Direction.UP));
  }

  public EngineBlock() {
    this(SoundType.METAL);
  }

  /** @param sound the sound of the material the engine is made of (the original uses stone for all) */
  protected EngineBlock(SoundType sound) {
    this(Properties.of().mapColor(net.minecraft.world.level.material.MapColor.METAL).sound(sound).strength(5.0F).requiresCorrectToolForDrops().noOcclusion());
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public VoxelShape getShape(BlockState p_60555_, BlockGetter p_60556_, BlockPos p_60557_, CollisionContext p_60558_) {
    Direction direction = p_60555_.getValue(FACING);
    return switch (direction) {
      case DOWN -> SHAPE_DOWN;
      case UP -> SHAPE_UP;
      case NORTH -> SHAPE_NORTH;
      case SOUTH -> SHAPE_SOUTH;
      case WEST -> SHAPE_WEST;
      case EAST -> SHAPE_EAST;
    };
  }

  @Override
  public RenderShape getRenderShape(BlockState p_49232_) {
    return RenderShape.ENTITYBLOCK_ANIMATED;
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    // Original BlockEngineBase.onPostBlockPlaced(): start facing up; the block entity then turns to a receiver
    // (pipes first) on its first tick.
    return this.defaultBlockState().setValue(FACING, Direction.UP).setValue(ACTIVE, false);
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public void neighborChanged(BlockState state, Level level, BlockPos pos, net.minecraft.world.level.block.Block block, BlockPos fromPos, boolean moving) {
    super.neighborChanged(state, level, pos, block, fromPos, moving);
    if (!level.isClientSide && level.getBlockEntity(pos) instanceof com.peco2282.bcreborn.common.block.entity.EngineBlockEntity<?> engine) {
      engine.onNeighborChanged();
    }
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    ItemStack stack = player.getItemInHand(hand);
    if (com.peco2282.bcreborn.common.utils.Wrenches.asWrench(stack) instanceof IToolWrench wrench) {
      if (wrench.canWrench(player, pos)) {
        // The engine's own wrench action (reset after overheating, the creative engine's power mode) comes first.
        if (!level.isClientSide
          && level.getBlockEntity(pos) instanceof com.peco2282.bcreborn.common.block.entity.EngineBlockEntity<?> engine
          && engine.onWrenched(player)) {
          wrench.wrenchUsed(player, pos);
          return InteractionResult.SUCCESS;
        }
        // Original BlockEngineBase.rotateBlock(): switchOrientation(false), only to a face with a receiver.
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof com.peco2282.bcreborn.common.block.entity.EngineBlockEntity<?> engine
          && engine.switchOrientation(false)) {
          wrench.wrenchUsed(player, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
      }
    }
    return super.use(state, level, pos, player, hand, hit);
  }

  /** Original {@code BlockEngineBase.randomDisplayTick()}: smoke when overheated, redstone dust while running. */
  @Override
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (!(level.getBlockEntity(pos) instanceof com.peco2282.bcreborn.common.block.entity.EngineBlockEntity<?> engine)) return;
    if (engine.isOverheated()) {
      for (int i = 0; i < 16; i++) {
        level.addParticle(ParticleTypes.SMOKE,
          pos.getX() + 0.4F + random.nextFloat() * 0.2F, pos.getY() + random.nextFloat() * 0.5F, pos.getZ() + 0.4F + random.nextFloat() * 0.2F,
          random.nextFloat() * 0.04F - 0.02F, random.nextFloat() * 0.05F + 0.02F, random.nextFloat() * 0.04F - 0.02F);
      }
    } else if (engine.isActive()) {
      double x = pos.getX() + 0.5;
      double y = pos.getY() + random.nextFloat() * 6.0F / 16.0F;
      double z = pos.getZ() + 0.5;
      double out = 0.52;
      double along = random.nextFloat() * 0.6F - 0.3F;
      level.addParticle(DustParticleOptions.REDSTONE, x - out, y, z + along, 0, 0, 0);
      level.addParticle(DustParticleOptions.REDSTONE, x + out, y, z + along, 0, 0, 0);
      level.addParticle(DustParticleOptions.REDSTONE, x + along, y, z - out, 0, 0, 0);
      level.addParticle(DustParticleOptions.REDSTONE, x + along, y, z + out, 0, 0, 0);
    }
  }

  /** Turns a sideways engine with the structure (blueprints, structure blocks); an upright one stays upright. */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public BlockState mirror(BlockState state, Mirror mirror) {
    return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
  }

  @Override
  public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> p_49915_) {
    p_49915_.add(ACTIVE, FACING);
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
    return Shapes.block();
  }
}
