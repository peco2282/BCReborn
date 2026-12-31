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
package com.peco2282.bcreborn.transport.item;

import com.peco2282.bcreborn.transport.pipe.pluggable.FacadePluggable;
import com.peco2282.bcreborn.api.transport.pluggable.PipePluggable;
import com.peco2282.bcreborn.api.transport.pluggable.IPipePluggableItem;
import com.peco2282.bcreborn.api.transport.IPipe;
import com.peco2282.bcreborn.api.facades.FacadeType;
import com.peco2282.bcreborn.api.facades.IFacadeItem;
import com.peco2282.bcreborn.api.transport.PipeWire;
import com.peco2282.bcreborn.common.item.BuildCraftItem;
import com.peco2282.bcreborn.core.block.SpringBlock;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.item.render.FacadeItemRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class FacadeItem extends BuildCraftItem implements IFacadeItem, IPipePluggableItem {

  public FacadeItem() {
    super(new Properties());
  }

  public static FacadeState[] getStates(ItemStack stack) {
    if (stack.getItem() instanceof FacadeItem facade) {
      return facade.getFacadeStates(stack);
    }
    return new FacadeState[0];
  }

  public static FacadeType getType(ItemStack stack) {
    if (stack.getItem() instanceof FacadeItem facade) {
      return facade.getFacadeType(stack);
    }
    return FacadeType.Basic;
  }

  public static boolean isValidBlockForFacade(BlockState state) {
    if (!Block.isShapeFullBlock(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO))) {
      return false;
    }

    Block block = state.getBlock();
    return !(block instanceof SpringBlock) && !(block instanceof PipeBlock) && !isBlockBlacklisted(block);
  }

  /**
   * Original {@code isBlockBlacklisted()}: the facade blacklist (or, with facadeBlacklistAsWhitelist, the only
   * blocks allowed).
   */
  public static boolean isBlockBlacklisted(Block block) {
    String name = com.peco2282.bcreborn.common.utils.RegistryKeys.of(block).toString();
    boolean whitelist = com.peco2282.bcreborn.common.config.ConfigValues.orDefault(com.peco2282.bcreborn.transport.TransportConfig::isFacadeBlacklistAsWhitelist, false);
    for (String listed : com.peco2282.bcreborn.common.config.ConfigValues.orDefault(com.peco2282.bcreborn.transport.TransportConfig::getFacadeBlacklist, java.util.List.<String>of())) {
      String entry = listed.trim().replace("\"", "");
      if (entry.startsWith("#")) {
        net.minecraft.resources.ResourceLocation tag = net.minecraft.resources.ResourceLocation.tryParse(entry.substring(1));
        if (tag != null && block.defaultBlockState().is(net.minecraft.tags.BlockTags.create(tag))) return !whitelist;
      } else if (name.equals(entry)) {
        return !whitelist;
      }
    }
    return whitelist;
  }

  // BlockState.isSolid() is the 1.7 material "solid", which has no non-deprecated equivalent in 1.20.1.
  @SuppressWarnings("deprecation")
  public static boolean isBlockValidForCreativeTab(BlockState state) {
    if (!isValidBlockForFacade(state)) return false;
    // オリジナルのBuildCraftの挙動に合わせ、モデルを持つフルブロックを基本とする
    if (state.getRenderShape() != RenderShape.MODEL) return false;
    Block block = state.getBlock();

    // 技術的に問題がある可能性のあるブロック（TileEntityを持つものなど）を除外
    // Original ItemFacade.registerValidFacades(): no block with a tile entity.
    if (block instanceof net.minecraft.world.level.block.EntityBlock) return false;
    if (block.asItem() instanceof IFacadeItem) return false;
    if (block == Blocks.AIR) return false;


    // 不透明なブロックか、ガラスのような一部の透過ブロックを許可
    // 簡易的な判定として、solid かつ impermeable (ガラス等) をチェック
    return state.isSolid() || state.is(BlockTags.IMPERMEABLE);
  }

  @Override
  public void initializeClient(Consumer<IClientItemExtensions> consumer) {
    consumer.accept(new IClientItemExtensions() {
      @Override
      public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        return FacadeItemRenderer.INSTANCE;
      }
    });
  }

  /** All states go onto the pipe: a phased facade switches between them with the pipe wires. */
  @Override
  public @Nullable PipePluggable<?> createPipePluggable(IPipe pipe, Direction side, ItemStack stack) {
    FacadeState[] states = getFacadeStates(stack);
    return states.length > 0 && states[0] != null && states[0].state != null ? new FacadePluggable(states) : null;
  }

  @Override
  public Component getName(ItemStack stack) {
    FacadeType type = getFacadeType(stack);
    if (type == FacadeType.Basic) {
      FacadeState[] states = getFacadeStates(stack);
      if (states.length > 0) {
        return Component.translatable("item.bcreborntransport.facade.facade_basic_format", states[0].getDisplayName());
      }
    } else if (type == FacadeType.Phased) {
      return Component.translatable("item.bcreborntransport.facade.name");
    }
    return super.getName(stack);
  }

  @Override
  public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
    FacadeType type = getFacadeType(stack);
    FacadeState[] states = getFacadeStates(stack);

    // Original: the lines of the shown blocks come first.
    for (FacadeState state : states) {
      if (state.state() != null && state.state().getBlock().asItem() != net.minecraft.world.item.Items.AIR) {
        ItemStack shown = new ItemStack(state.state().getBlock());
        shown.getItem().appendHoverText(shown, level, tooltip, flag);
      }
    }

    if (type == FacadeType.Phased) {
      FacadeState defaultState = null;
      for (FacadeState state : states) {
        if (state.wire == null) {
          defaultState = state;
          continue;
        }
        tooltip.add(Component.translatable("item.FacadePhased.state", state.wire.getColor(), state.getDisplayName()));
      }
      if (defaultState != null) {
        // Original: right below the name.
        tooltip.add(Math.min(1, tooltip.size()), Component.translatable("item.FacadePhased.state_default", defaultState.getDisplayName()));
      }
    }
  }

  @Override
  public FacadeType getFacadeType(ItemStack stack) {
    if (stack.isEmpty() || !stack.hasTag()) {
      return FacadeType.Basic;
    }
    CompoundTag tag = stack.getTag();
    if (tag == null) return FacadeType.Basic;

    if (tag.contains("facade", Tag.TAG_COMPOUND)) {
      return FacadeType.Basic;
    }

    return FacadeType.fromOrdinal(tag.getByte("type"));
  }

  public FacadeState[] getFacadeStates(ItemStack stack) {
    if (stack.isEmpty() || !stack.hasTag()) {
      return new FacadeState[0];
    }
    CompoundTag tag = stack.getTag();
    if (tag == null) return new FacadeState[0];

    // 新しい形式 (FacadePluggable.getDropItems が生成するもの)
    if (tag.contains("facade", Tag.TAG_COMPOUND)) {
      CompoundTag facadeTag = tag.getCompound("facade");
      return new FacadeState[]{FacadeState.fromNbt(facadeTag)};
    }

    if (tag.contains("states", Tag.TAG_LIST)) {
      ListTag list = tag.getList("states", Tag.TAG_COMPOUND);
      FacadeState[] states = new FacadeState[list.size()];
      for (int i = 0; i < list.size(); i++) {
        states[i] = FacadeState.fromNbt(list.getCompound(i));
      }
      return states;
    } else if (tag.contains("block")) {
      return new FacadeState[]{FacadeState.fromNbt(tag)};
    }
    return new FacadeState[0];
  }

  @Override
  public ItemStack getFacadeForBlock(BlockState state) {
    ItemStack stack = new ItemStack(this);
    setFacadeStates(stack, new FacadeState[]{new FacadeState(state, null, false)});
    return stack;
  }

  @Override
  public List<BlockState> getBlockStatesForFacade(ItemStack stack) {
    return Arrays.stream(getFacadeStates(stack))
      .map(FacadeState::state)
      .filter(Objects::nonNull)
      .collect(Collectors.toList());
  }

  public void setFacadeStates(ItemStack stack, FacadeState[] states) {
    CompoundTag tag = stack.getOrCreateTag();
    if (states.length == 1 && states[0].wire == null) {
      states[0].writeToNbt(tag);
      tag.putByte("type", (byte) FacadeType.Basic.ordinal());
    } else {
      ListTag list = new ListTag();
      for (FacadeState state : states) {
        CompoundTag stateTag = new CompoundTag();
        state.writeToNbt(stateTag);
        list.add(stateTag);
      }
      tag.put("states", list);
      tag.putByte("type", (byte) FacadeType.Phased.ordinal());
    }
  }

  public record FacadeState(
    @Nullable BlockState state,
    @Nullable PipeWire wire,
    boolean hollow
  ) {
    // NbtUtils / BlockStateParser need a HolderLookup; the built-in block registry is the only one without a level.
    @SuppressWarnings("deprecation")
    public static FacadeState fromNbt(CompoundTag nbt) {
      BlockState state = null;
      if (nbt.contains("state", Tag.TAG_COMPOUND)) {
        state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), nbt.getCompound("state"));
      } else if (nbt.contains("block", Tag.TAG_STRING)) {
        try {
          String stateStr = nbt.getString("block");
          var result = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), stateStr, true);
          state = result.blockState();
        } catch (Exception ignored) {
        }
      }
      PipeWire wire = nbt.contains("wire") ? PipeWire.fromOrdinal(nbt.getByte("wire")) : null;
      boolean hollow = nbt.getBoolean("hollow");
      return new FacadeState(state, wire, hollow);
    }

    public void writeToNbt(CompoundTag nbt) {
      if (state != null) {
        nbt.putString("block", BlockStateParser.serialize(state));
      }
      if (wire != null) {
        nbt.putByte("wire", (byte) wire.ordinal());
      }
      if (hollow) {
        nbt.putBoolean("hollow", true);
      }
    }

    public Component getDisplayName() {
      if (state == null) {
        return Component.translatable("item.bcreborntransport.facade.state_transparent");
      }
      Component name = state.getBlock().getName();
      if (hollow) {
        return Component.translatable("item.bcreborntransport.facade.state_hollow_format", name);
      }
      return name;
    }
  }

  /** Original {@code doesSneakBypassUse()}: sneaking with the item still reaches the pipe, which then gives it back. */
  @Override
  public boolean doesSneakBypassUse(ItemStack stack, net.minecraft.world.level.LevelReader level, net.minecraft.core.BlockPos pos,
                                    net.minecraft.world.entity.player.Player player) {
    return true;
  }
}
