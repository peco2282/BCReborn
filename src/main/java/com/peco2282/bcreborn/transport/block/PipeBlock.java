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
package com.peco2282.bcreborn.transport.block;

import com.peco2282.bcreborn.api.transport.IPipeConnection;
import com.peco2282.bcreborn.transport.pipe.behaviour.impl.WoodPipeLogic;
import com.peco2282.bcreborn.transport.pipe.pluggable.FacadePluggable;
import com.peco2282.bcreborn.transport.pipe.pluggable.PowerAdapterPluggable;
import com.peco2282.bcreborn.api.transport.PipeWire;
import com.peco2282.bcreborn.common.utils.Utils;
import com.peco2282.bcreborn.transport.pipe.behaviour.impl.IronPipeLogic;
import com.peco2282.bcreborn.api.IToolWrench;
import com.peco2282.bcreborn.api.blocks.IColorRemovable;
import com.peco2282.bcreborn.api.blocks.IColoredBlock;
import com.peco2282.bcreborn.api.transport.pluggable.IPipePluggableItem;
import com.peco2282.bcreborn.api.transport.pluggable.PipePluggable;
import com.peco2282.bcreborn.common.block.BuildCraftBlock;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.peco2282.bcreborn.transport.pipe.PipeGlassColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import com.peco2282.bcreborn.transport.menu.GateInterfaceMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkHooks;

public class PipeBlock extends BuildCraftBlock implements SimpleWaterloggedBlock, IColoredBlock, IColorRemovable {
  public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
  public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
  public static final BooleanProperty EAST = BlockStateProperties.EAST;
  public static final BooleanProperty WEST = BlockStateProperties.WEST;
  public static final BooleanProperty UP = BlockStateProperties.UP;
  public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  // 搬入口方向: 0-5 = Direction.ordinal(), 6 = なし
  public static final IntegerProperty EXTRACTION_SIDE = IntegerProperty.create("extraction_side", 0, 6);
  public static final int EXTRACTION_SIDE_NONE = 6;

  public static final Map<Direction, BooleanProperty> PROPERTY_MAP = new EnumMap<>(Direction.class);
  private static final VoxelShape CORE_SHAPE = box(4.0D, 4.0D, 4.0D, 12.0D, 12.0D, 12.0D);
  private static final Map<Direction, VoxelShape> SIDE_SHAPES = new EnumMap<>(Direction.class);

  static {
    PROPERTY_MAP.put(Direction.NORTH, NORTH);
    PROPERTY_MAP.put(Direction.SOUTH, SOUTH);
    PROPERTY_MAP.put(Direction.EAST, EAST);
    PROPERTY_MAP.put(Direction.WEST, WEST);
    PROPERTY_MAP.put(Direction.UP, UP);
    PROPERTY_MAP.put(Direction.DOWN, DOWN);
  }

  static {
    SIDE_SHAPES.put(Direction.NORTH, box(4.0D, 4.0D, 0.0D, 12.0D, 12.0D, 4.0D));
    SIDE_SHAPES.put(Direction.SOUTH, box(4.0D, 4.0D, 12.0D, 12.0D, 12.0D, 16.0D));
    SIDE_SHAPES.put(Direction.WEST, box(0.0D, 4.0D, 4.0D, 4.0D, 12.0D, 12.0D));
    SIDE_SHAPES.put(Direction.EAST, box(12.0D, 4.0D, 4.0D, 16.0D, 12.0D, 12.0D));
    SIDE_SHAPES.put(Direction.DOWN, box(4.0D, 0.0D, 4.0D, 12.0D, 4.0D, 12.0D));
    SIDE_SHAPES.put(Direction.UP, box(4.0D, 12.0D, 4.0D, 12.0D, 16.0D, 12.0D));
  }

  private final PipeType transportType;
  private final PipeMaterial material;

  /**
   * Original {@code BlockGenericPipe.getBlockHardness()}: pipes.hardness (0.25 by default). The 1.20 hardness is
   * fixed when the block is registered, before the config is read, so the mining speed is worked out here with the
   * vanilla formula.
   */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public float getDestroyProgress(BlockState state, net.minecraft.world.entity.player.Player player,
                                  net.minecraft.world.level.BlockGetter level, BlockPos pos) {
    float hardness = (float) (double) com.peco2282.bcreborn.common.config.ConfigValues.orDefault(com.peco2282.bcreborn.transport.TransportConfig::getPipeHardness, 0.25);
    if (hardness <= 0.0F) return 1.0F;
    int divisor = net.minecraftforge.common.ForgeHooks.isCorrectToolForDrops(state, player) ? 30 : 100;
    return player.getDigSpeed(state, pos) / hardness / divisor;
  }

  public PipeBlock(PipeType transportType, PipeMaterial material, Properties properties) {
    super(properties);
    this.transportType = transportType;
    this.material = material;
    this.registerDefaultState(this.stateDefinition.any()
      .setValue(NORTH, false)
      .setValue(SOUTH, false)
      .setValue(EAST, false)
      .setValue(WEST, false)
      .setValue(UP, false)
      .setValue(DOWN, false)
      .setValue(WATERLOGGED, false)
      .setValue(EXTRACTION_SIDE, EXTRACTION_SIDE_NONE));
  }

  @Nullable
  public static PipeBlockEntity getPipe(Level level, BlockPos pos) {
    BlockEntity tile = level.getBlockEntity(pos);
    if (tile instanceof PipeBlockEntity) {
      return (PipeBlockEntity) tile;
    }
    return null;
  }

  /**
   * Original {@code doRayTrace()} with {@code Part.Pluggable}: the side of the pluggable whose box was hit, or null.
   * A facade reaches the edges of the block, so the hit position alone would name the wrong side there.
   */
  @Nullable
  public static Direction hitPluggable(PipeBlockEntity pipe, BlockPos pos, Vec3 location) {
    Vec3 local = location.subtract(pos.getX(), pos.getY(), pos.getZ());
    Direction found = null;
    double nearest = Double.POSITIVE_INFINITY;
    for (Direction side : Direction.values()) {
      PipePluggable<?> pluggable = pipe.getPipePluggable(side);
      if (pluggable == null || !pluggable.getBoundingBox(side).inflate(1.0E-4).contains(local)) continue;
      // Where two facades meet at an edge, the one whose outer face is hit is in front.
      double depth = side.getAxisDirection() == Direction.AxisDirection.POSITIVE
        ? 1.0 - local.get(side.getAxis()) : local.get(side.getAxis());
      if (depth < nearest) {
        nearest = depth;
        found = side;
      }
    }
    return found;
  }

  /**
   * The side the player aimed at: the connection arm (or pluggable) that was hit, otherwise the clicked face.
   */
  private static Direction clickedSide(PipeBlockEntity pipe, BlockPos pos, BlockHitResult hit) {
    Direction pluggable = hitPluggable(pipe, pos, hit.getLocation());
    if (pluggable != null) return pluggable;
    Direction arm = IronPipeLogic.resolveHitArm(pos, hit);
    return arm != null ? arm : hit.getDirection();
  }

  private static boolean hasAnyWire(PipeBlockEntity pipe) {
    for (PipeWire wire : PipeWire.VALUES) {
      if (pipe.isWired(wire)) return true;
    }
    return false;
  }

  /**
   * Original {@code BlockGenericPipe.stripEquipment()}: removes the pluggable on {@code side} if there is one,
   * otherwise one installed wire, and gives the item to the player.
   */
  private static void stripEquipment(Level level, BlockPos pos, PipeBlockEntity pipe, Player player, Direction side) {
    PipePluggable<?> pluggable = pipe.getPipePluggable(side);
    if (pluggable != null) {
      ItemStack[] drops = pluggable.getDropItems(pipe);
      pipe.setPipePluggable(side, null);
      for (ItemStack drop : drops) {
        if (drop != null && !drop.isEmpty()) Utils.dropTryIntoPlayerInventory(level, pos, drop, player);
      }
      return;
    }
    for (PipeWire wire : PipeWire.VALUES) {
      if (pipe.removeWire(wire)) {
        Utils.dropTryIntoPlayerInventory(level, pos, wire.getStack(), player);
        return;
      }
    }
  }

  public static boolean isValid(@Nullable PipeBlockEntity pipe) {
    return pipe != null && !pipe.isRemoved();
  }

  public static boolean isConnected(BlockState state, Direction dir) {
    return switch (dir) {
      case DOWN -> state.getValue(DOWN);
      case UP -> state.getValue(UP);
      case NORTH -> state.getValue(NORTH);
      case SOUTH -> state.getValue(SOUTH);
      case WEST -> state.getValue(WEST);
      case EAST -> state.getValue(EAST);
    };
  }

  @Override
  public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(NORTH, SOUTH, EAST, WEST, UP, DOWN, WATERLOGGED, EXTRACTION_SIDE);
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
    BlockEntity be = level.getBlockEntity(pos);
    if (be instanceof PipeBlockEntity pipeBE) {
      ItemStack stack = player.getItemInHand(hand);

      // Original: sneak + empty hand strips the pluggable on the clicked side first, then a wire.
      if (player.isShiftKeyDown() && stack.isEmpty()) {
        Direction side = clickedSide(pipeBE, pos, hit);
        if (pipeBE.hasPipePluggable(side) || hasAnyWire(pipeBE)) {
          if (!level.isClientSide) {
            stripEquipment(level, pos, pipeBE, player, side);
          }
          return InteractionResult.sidedSuccess(level.isClientSide);
        }
      }

      // Original onBlockActivated(): these items do their own work on the pipe, whatever screen it would open.
      if (stack.getItem() instanceof net.minecraft.world.item.SignItem || Block.byItem(stack.getItem()) instanceof PipeBlock
        || stack.getItem() instanceof com.peco2282.bcreborn.transport.item.GateCopierItem
        || stack.getItem() instanceof com.peco2282.bcreborn.api.items.IMapLocation) {
        return InteractionResult.PASS;
      }

      // Original: a water bucket washes the stained glass off and stays full.
      if (stack.is(net.minecraft.world.item.Items.WATER_BUCKET)) {
        if (!level.isClientSide) pipeBE.setGlassColor(null);
        return InteractionResult.sidedSuccess(level.isClientSide);
      }

      // Original addOrStripWire(): a wire item installs its colour, or strips it while sneaking.
      PipeWire wire = PipeWire.fromStack(stack);
      if (wire != null) {
        if (!pipeBE.isWired(wire)) {
          if (!level.isClientSide) {
            pipeBE.addWire(wire);
            if (!player.getAbilities().instabuild) {
              stack.shrink(1);
            }
          }
          return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player.isShiftKeyDown()) {
          if (!level.isClientSide && pipeBE.removeWire(wire)) {
            Utils.dropTryIntoPlayerInventory(level, pos, wire.getStack(), player);
          }
          return InteractionResult.sidedSuccess(level.isClientSide);
        }
      }

      if (!stack.isEmpty() && stack.getItem() instanceof IPipePluggableItem pluggableItem) {
        // Original addOrStripPipePluggable(): the arm that was hit, otherwise the clicked face. Sneaking with an item of
        // the same kind takes the pluggable off.
        Direction side = clickedSide(pipeBE, pos, hit);
        PipePluggable<?> pluggable = pluggableItem.createPipePluggable(pipeBE.getPipe(), side, stack);
        PipePluggable<?> installed = pipeBE.getPipePluggable(side);
        if (pluggable != null && installed != null && player.isShiftKeyDown() && pluggable.getClass().isInstance(installed)) {
          if (!level.isClientSide) {
            stripEquipment(level, pos, pipeBE, player, side);
          }
          return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (pluggable != null && installed == null) {
          if (!level.isClientSide) {
            pipeBE.setPipePluggable(side, pluggable);
            if (!player.getAbilities().instabuild) {
              stack.shrink(1);
            }
          }
          return InteractionResult.sidedSuccess(level.isClientSide);
        }
      }

      // The wrench goes to the pipe, not to the gate; everything else opens the screen of the gate that was hit.
      Direction gateSide = clickedSide(pipeBE, pos, hit);
      if (com.peco2282.bcreborn.common.utils.Wrenches.asWrench(stack) == null && pipeBE.getPipe().hasGate(gateSide)) {
        if (player instanceof ServerPlayer serverPlayer) {
          Direction side = gateSide;
          NetworkHooks.openScreen(serverPlayer,
            new SimpleMenuProvider((id, inventory, user) ->
              new GateInterfaceMenu(id, inventory, pipeBE, side),
              Component.translatable("item.bcreborntransport.gate")),
            buf -> GateInterfaceMenu.writeOpenData(buf, pipeBE, side));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
      }
      // The wrench reaches the pipe while sneaking too (original ItemWrench.doesSneakBypassUse), so pipes such as
      // Lapis and Daizuli can use sneak + wrench.
      if (com.peco2282.bcreborn.common.utils.Wrenches.asWrench(stack) != null) {
        return pipeBE.getBehaviour().onWrenchUse(pipeBE, level, pos, player, hand, hit);
      }
      return pipeBE.getBehaviour().onUse(pipeBE, level, pos, player, hand, hit);
    }
    return InteractionResult.sidedSuccess(level.isClientSide);
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    VoxelShape shape = CORE_SHAPE;
    for (Direction direction : Direction.values()) {
      if (state.getValue(PROPERTY_MAP.get(direction))) {
        shape = Shapes.or(shape, SIDE_SHAPES.get(direction));
      }
    }
    // Original doRayTrace(): facades, gates, plugs and lenses are click targets, a hollow facade as a whole panel.
    if (level.getBlockEntity(pos) instanceof PipeBlockEntity pipe) {
      for (Direction direction : Direction.values()) {
        var pluggable = pipe.getPipePluggable(direction);
        if (pluggable != null) shape = Shapes.or(shape, Shapes.create(pluggable.getBoundingBox(direction)));
      }
    }
    return shape;
  }

  /** Original {@code addCollisionBoxesToList()}: the pipe and its facades, except those in the transparent state. */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    VoxelShape shape = CORE_SHAPE;
    PipeBlockEntity pipe = level.getBlockEntity(pos) instanceof PipeBlockEntity entity ? entity : null;
    for (Direction direction : Direction.values()) {
      if (state.getValue(PROPERTY_MAP.get(direction))) shape = Shapes.or(shape, SIDE_SHAPES.get(direction));
      if (pipe != null && pipe.getPipePluggable(direction) instanceof FacadePluggable facade && !facade.isTransparent()) {
        shape = Shapes.or(shape, Shapes.create(facade.getBoundingBox(direction)));
      }
    }
    return shape;
  }

  /** Original {@code isSideSolid()}: only a pluggable that is solid on its side holds torches and the like. */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
    VoxelShape shape = Shapes.empty();
    if (level.getBlockEntity(pos) instanceof PipeBlockEntity pipe) {
      for (Direction direction : Direction.values()) {
        PipePluggable<?> pluggable = pipe.getPipePluggable(direction);
        if (pluggable != null && pluggable.isSolidOnSide(pipe, direction)) {
          shape = Shapes.or(shape, Shapes.create(pluggable.getBoundingBox(direction)));
        }
      }
    }
    return shape;
  }

  /** The box of a connection arm in block space, or of the centre for null (original {@code getPipeBoundingBox()}). */
  public static VoxelShape partShape(@Nullable Direction side) {
    return side == null ? CORE_SHAPE : SIDE_SHAPES.get(side);
  }

  /**
   * The shape depends on the pluggables in the block entity, so the state's cached shapes (made without a block
   * entity) must not be used: a solid facade makes its face sturdy (original TileGenericPipe.isSolidOnSide).
   */
  @Override
  public boolean hasDynamicShape() {
    return true;
  }

  @Nullable
  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState fluidstate = context.getLevel().getFluidState(context.getClickedPos());
    BlockState state = this.defaultBlockState().setValue(WATERLOGGED, fluidstate.getType() == Fluids.WATER);
    for (Direction direction : Direction.values()) {
      state = state.setValue(PROPERTY_MAP.get(direction), canConnectTo(context.getLevel(), context.getClickedPos(), direction));
    }
    state = state.setValue(EXTRACTION_SIDE, EXTRACTION_SIDE_NONE);
    return state;
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos currentPos, BlockPos neighborPos) {
    if (state.getValue(WATERLOGGED)) {
      level.scheduleTick(currentPos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
    }
    var bet = PipeBlockEntity.getBlockEntityType(transportType);

    // Wooden-family pipes may move their extraction side when a neighbour changes.
    PipeBlockEntity pipe = level.getBlockEntity(currentPos, bet).orElse(null);
    if (pipe != null) {
      pipe.getBehaviour().updateShape(pipe, direction, neighborState, level, neighborPos);
      // Connections may change, which changes the wire network.
      pipe.scheduleWireUpdate();
    }

    BlockState newState = state;
    for (Direction dir : Direction.values()) {
      newState = newState.setValue(PROPERTY_MAP.get(dir), canConnectTo(level, currentPos, dir));
    }
    if (pipe != null && WoodPipeLogic.isWoodFamily(material) && (transportType == PipeType.ITEM || transportType == PipeType.FLUID)) {
      newState = newState.setValue(EXTRACTION_SIDE, WoodPipeLogic.shownSide(pipe));
    }
    return newState;
  }

  public boolean canConnectTo(LevelAccessor level, BlockPos pos, Direction direction) {
    BlockPos neighborPos = pos.relative(direction);
    BlockState neighborState = level.getBlockState(neighborPos);
    Block neighborBlock = neighborState.getBlock();
    BlockEntity thisBE = level.getBlockEntity(pos);

    if (thisBE instanceof PipeBlockEntity pipeBE) {
      // Original TileGenericPipe.canPipeConnect(): a blocking pluggable (plug, gate, solid facade) on either side
      // of the joint closes it.
      if (pipeBE.hasBlockingPluggable(direction)) return false;
      if (transportType == PipeType.ENERGY && !pipeBE.canTransferEnergy(direction)) return false;
      var behaviour = pipeBE.getBehaviour();
      // Original TileGenericPipe.canPipeConnect_internal(): the neighbour's IPipeConnection override decides
      // first (engines refuse item / fluid pipes on their output face, the Quarry and Mining Well take item pipes).
      if (!behaviour.ignoresConnectionOverrides()
        && level.getBlockEntity(neighborPos) instanceof IPipeConnection connection) {
        IPipeConnection.ConnectOverride override = connection.overridePipeConnection(transportType, direction.getOpposite());
        if (override != IPipeConnection.ConnectOverride.DEFAULT) {
          return override == IPipeConnection.ConnectOverride.CONNECT;
        }
      }
      if (!behaviour.canConnectTo(pipeBE, direction, neighborState)) {
        return false;
      }
    }

    // 他のパイプとの接続
    if (neighborBlock instanceof PipeBlock otherPipe) {
      PipeBlockEntity other = level.getBlockEntity(neighborPos) instanceof PipeBlockEntity p ? p : null;
      // A power pipe joins a power adapter on another kind of pipe (original PowerAdapterPluggable), although the
      // adapter closes that side for the pipe it sits on.
      if (transportType == PipeType.ENERGY && otherPipe.getTransportType() != PipeType.ENERGY) {
        return other != null && other.getPipePluggable(direction.getOpposite()) instanceof PowerAdapterPluggable;
      }
      if (other != null && other.hasBlockingPluggable(direction.getOpposite())) {
        return false;
      }
      // Original TileGenericPipe.canPipeConnect(): pipes stained in two different colours stay apart.
      if (other != null && thisBE instanceof PipeBlockEntity self
        && !PipeGlassColor.canConnect(self.getGlassColor(), other.getGlassColor())) {
        return false;
      }
      // Original PipeConnectionBans, checked here so that both pipes agree.
      if (otherPipe.getTransportType() == this.transportType
        && !com.peco2282.bcreborn.transport.pipe.PipeConnectionBans.canConnect(transportType, material, otherPipe.getPipeMaterial())) {
        return false;
      }
      return otherPipe.getTransportType() == this.transportType;
    }

    // Capabilityを持つブロックとの接続判定
    BlockEntity be = level.getBlockEntity(neighborPos);
    if (be != null) {
      Direction opposite = direction.getOpposite();
      if (transportType == PipeType.ITEM && be.getCapability(ForgeCapabilities.ITEM_HANDLER, opposite).isPresent()) {
        return true;
      }
      if (transportType == PipeType.FLUID && be.getCapability(ForgeCapabilities.FLUID_HANDLER, opposite).isPresent()) {
        return true;
      }
      return transportType == PipeType.ENERGY && be.getCapability(ForgeCapabilities.ENERGY, opposite).isPresent();
    }

    return false;
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
    super.onPlace(state, level, pos, oldState, isMoving);
    if (level.isClientSide) return;
    // Every behaviour gets the placement hook (default no-op); Wood, Emzuli, Iron and Daizuli use it.
    BlockEntity thisBE = level.getBlockEntity(pos);
    if (!(thisBE instanceof PipeBlockEntity pipeBE)) return;

    pipeBE.getBehaviour().onPlace(pipeBE, level, oldState, isMoving);
    // getStateForPlacement() ran before the block entity existed, so the behaviour rules and the neighbours'
    // IPipeConnection overrides were not applied yet.
    // A scheduled tick, not a nested setBlock: the chunk would hand the block entity the old state afterwards.
    if (!oldState.is(this)) {
      level.scheduleTick(pos, this, 1);
    }
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
    BlockState updated = state;
    for (Direction dir : Direction.values()) {
      updated = updated.setValue(PROPERTY_MAP.get(dir), canConnectTo(level, pos, dir));
    }
    if (updated != state) {
      level.setBlock(pos, updated, Block.UPDATE_ALL);
    }
  }

  /** Original {@code BlockGenericPipe.onEntityCollidedWithBlock}: the Obsidian pipe takes items touching it. */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public void entityInside(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
    super.entityInside(state, level, pos, entity);
    if (level.getBlockEntity(pos) instanceof PipeBlockEntity pipe
      && pipe.getBehaviour() instanceof com.peco2282.bcreborn.transport.pipe.behaviour.impl.item.ObsidianItemPipeBehaviour obsidian) {
      obsidian.onEntityInside(pipe, level, pos, state, entity);
    }
  }

  /**
   * Original {@code BlockGenericPipe.canProvidePower()}: gates can emit redstone.
   */
  @Override
  @SuppressWarnings("deprecation")
  public boolean isSignalSource(BlockState state) {
    return true;
  }

  /**
   * Original {@code BlockGenericPipe.isProvidingWeakPower()} -> {@code Pipe.isPoweringTo()}.
   * {@code direction} points from the receiving block to this pipe, so the output goes the opposite way.
   */
  @Override
  @SuppressWarnings("deprecation")
  public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    return level.getBlockEntity(pos) instanceof PipeBlockEntity pipe ? pipe.getGateRedstoneOutput(direction.getOpposite()) : 0;
  }

  /** Original {@code isProvidingStrongPower} = {@code isProvidingWeakPower}: a gate strongly powers the block beside it. */
  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    return getSignal(state, level, pos, direction);
  }

  /** Original {@code Pipe.canConnectRedstone()}: dust connects to a pipe with a gate, and always to Iron (not kinesis) and Daizuli pipes. */
  @Override
  public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
    if (material == PipeMaterial.IRON && transportType != PipeType.ENERGY || material == PipeMaterial.DAIZULI) return true;
    if (!(level.getBlockEntity(pos) instanceof PipeBlockEntity pipe)) return false;
    for (Direction side : Direction.values()) {
      if (pipe.getPipePluggable(side) instanceof com.peco2282.bcreborn.transport.gates.GatePluggable) return true;
    }
    return false;
  }

  @Override
  @SuppressWarnings("deprecation")
  public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos fromPos, boolean isMoving) {
    super.neighborChanged(state, level, pos, neighborBlock, fromPos, isMoving);
    if (level.isClientSide) return;
    if (level.getBlockEntity(pos) instanceof PipeBlockEntity pipeBE) {
      pipeBE.getBehaviour().onNeighborChanged(pipeBE, level, fromPos);
    }
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
    if (!state.is(newState.getBlock())) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof PipeBlockEntity pipeBE && !pipeBE.isMoving()) {
        // Neighbouring wire networks lose this pipe; let them recompute.
        for (Direction dir : Direction.values()) {
          BlockPos neighborPos = pos.relative(dir);
          if (level.isLoaded(neighborPos) && level.getBlockEntity(neighborPos) instanceof PipeBlockEntity neighbor) {
            neighbor.scheduleWireUpdate();
          }
        }
      }
      if (blockEntity instanceof PipeBlockEntity pipeBE && !pipeBE.isMoving() && !pipeBE.isBrokenInCreative()) {
        pipeBE.dropItems();
        // Original Pipe.computeItemDrop(): installed wires drop with the pipe.
        for (PipeWire wire : PipeWire.VALUES) {
          if (pipeBE.isWired(wire)) {
            popResource(level, pos, wire.getStack());
          }
        }
        for (PipePluggable pluggable : pipeBE.sideProperties.pluggables) {
          if (pluggable != null) {
            for (ItemStack stack : pluggable.getDropItems(pipeBE)) {
              popResource(level, pos, stack);
            }
          }
        }
      }
      super.onRemove(state, level, pos, newState, isMoving);
      // Original TileGenericPipe.invalidate(): the robot stations of this pipe leave the registry at once.
      if (blockEntity instanceof PipeBlockEntity pipeBE) {
        for (PipePluggable<?> pluggable : pipeBE.sideProperties.pluggables) {
          if (pluggable != null) pluggable.invalidate();
        }
      }
    }
  }

  @SuppressWarnings("deprecation") // overrides a vanilla method deprecated only for callers
  @Override
  public FluidState getFluidState(BlockState state) {
    return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
  }

  @Nullable
  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
    return createTickerHelper(type, PipeBlockEntity.getBlockEntityType(transportType), (level1, pos, state1, be) -> be.tick(level1, pos, state1));
  }

  @Nullable
  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new PipeBlockEntity(pos, state, transportType, material);
  }

  @Override
  public boolean isRotatable() {
    return false;
  }

  public PipeType getTransportType() {
    return transportType;
  }

  public PipeMaterial getPipeMaterial() {
    return material;
  }

  /**
   * Original {@code BlockGenericPipe.recolourBlock}: the paintbrush stains the pipe's glass, unless the clicked
   * side is covered by a blocking pluggable (a facade or a plug).
   */
  @Override
  public boolean recolorBlock(BlockState state, Level level, BlockPos pos, Direction side, DyeColor color) {
    if (!(level.getBlockEntity(pos) instanceof PipeBlockEntity pipe) || pipe.hasBlockingPluggable(side)) return false;
    return pipe.setGlassColor(color);
  }

  /** Original {@code BlockGenericPipe.removeColorFromBlock}: washes the glass colour off. */
  @Override
  public boolean removeColorFromBlock(Level world, BlockPos pos, Direction side) {
    if (!(world.getBlockEntity(pos) instanceof PipeBlockEntity pipe) || pipe.hasBlockingPluggable(side)) return false;
    return pipe.setGlassColor(null);
  }

  /**
   * A stained pipe item loads its colour (vanilla {@code BlockItem.updateCustomBlockEntityTag}) after the block state
   * was computed without it, so the connections are computed again.
   */
  @Override
  public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
    super.setPlacedBy(level, pos, state, placer, stack);
    if (!level.isClientSide && level.getBlockEntity(pos) instanceof PipeBlockEntity pipe && pipe.getGlassColor() != null) {
      pipe.refreshAllConnections();
    }
  }

  /** Original: contents, wires and pluggables come from the drops, and nothing drops in creative mode. */
  @Override
  public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    if (player.isCreative() && level.getBlockEntity(pos) instanceof PipeBlockEntity pipe) pipe.setBrokenInCreative();
    super.playerWillDestroy(level, pos, state, player);
  }

  /** Original {@code getPickBlock()}: the pluggable that was aimed at, otherwise the pipe with its glass colour. */
  @Override
  public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
    if (level.getBlockEntity(pos) instanceof PipeBlockEntity aimed) {
      Direction side = target == null ? null : hitPluggable(aimed, pos, target.getLocation());
      PipePluggable<?> pluggable = side == null ? null : aimed.getPipePluggable(side);
      ItemStack[] drops = pluggable == null ? new ItemStack[0] : pluggable.getDropItems(aimed);
      if (drops.length > 0 && !drops[0].isEmpty()) return drops[0].copy();
    }
    ItemStack stack = super.getCloneItemStack(state, target, level, pos, player);
    return level.getBlockEntity(pos) instanceof PipeBlockEntity pipe && pipe.getGlassColor() != null
      ? PipeGlassColor.with(stack, pipe.getGlassColor()) : stack;
  }
}
