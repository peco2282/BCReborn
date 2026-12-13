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
package com.peco2282.bcreborn.core.item;


import com.google.common.collect.ImmutableMap;
import com.peco2282.bcreborn.api.blocks.IColorRemovable;
import com.peco2282.bcreborn.api.blocks.IColoredBlock;
import com.peco2282.bcreborn.common.item.BuildCraftItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public class PaintbrushItem extends BuildCraftItem {
  public static final Map<DyeColor, Item> COLORED = ImmutableMap.<DyeColor, Item>builder()
    .put(DyeColor.WHITE, Items.WHITE_DYE)
    .put(DyeColor.ORANGE, Items.ORANGE_DYE)
    .put(DyeColor.MAGENTA, Items.MAGENTA_DYE)
    .put(DyeColor.LIGHT_BLUE, Items.LIGHT_BLUE_DYE)
    .put(DyeColor.YELLOW, Items.YELLOW_DYE)
    .put(DyeColor.LIME, Items.LIME_DYE)
    .put(DyeColor.PINK, Items.PINK_DYE)
    .put(DyeColor.GRAY, Items.GRAY_DYE)
    .put(DyeColor.LIGHT_GRAY, Items.LIGHT_GRAY_DYE)
    .put(DyeColor.CYAN, Items.CYAN_DYE)
    .put(DyeColor.PURPLE, Items.PURPLE_DYE)
    .put(DyeColor.BLUE, Items.BLUE_DYE)
    .put(DyeColor.BROWN, Items.BROWN_DYE)
    .put(DyeColor.GREEN, Items.GREEN_DYE)
    .put(DyeColor.RED, Items.RED_DYE)
    .put(DyeColor.BLACK, Items.BLACK_DYE)
    .build();
  private @Nullable
  final DyeColor color;

  public PaintbrushItem(@Nullable DyeColor color) {
    // Original: "Clean paintbrushes never damage"; a coloured one wears out after 63 uses.
    super(color == null ? new Properties().stacksTo(1) : new Properties().stacksTo(1).durability(63));
    this.color = color;
  }

  public @Nullable DyeColor getColor() {
    return color;
  }

  public @Nullable Item getColoredItem() {
    return color == null ? null : COLORED.get(color);
  }

  @Override
  public Component getName(ItemStack stack) {
    if (color == null) return super.getName(stack);
    return ((MutableComponent) super.getName(stack)).append(" (").append(Component.translatable("item.bcreborncore.paintbrush." + color.getSerializedName())).append(")");
  }

  @Override
  public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
    if (color == null) {
      tooltip.add(Component.translatable("item.bcreborncore.paintbrush.no_color"));
      return;
    }
    tooltip.add(Component.translatable("item.bcreborncore.paintbrush." + color.getSerializedName()));
  }

  @Override
  public InteractionResult useOn(UseOnContext context) {
    ItemStack stack = context.getItemInHand();
    Level level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    Direction side = context.getClickedFace();

    BlockState state = level.getBlockState(pos);
    Block block = state.getBlock();

    // A clean brush washes the colour off (original IColorRemovable).
    boolean changed;
    if (color == null) {
      if (!(block instanceof IColorRemovable removable)) return InteractionResult.PASS;
      changed = !level.isClientSide && removable.removeColorFromBlock(level, pos, side);
    } else if (block instanceof IColoredBlock colored) {
      changed = !level.isClientSide && colored.recolorBlock(state, level, pos, side, color);
    } else {
      // Original Block.recolourBlock(): vanilla wool, carpet, stained terracotta and stained glass (and panes).
      BlockState recoloured = recolourVanilla(state, color);
      if (recoloured == null) return InteractionResult.PASS;
      changed = !level.isClientSide && recoloured != state && level.setBlock(pos, recoloured, 3);
    }
    if (changed && color != null) {
      // Original ItemPaintbrush.setDamage(): a worn-out brush loses its colour and becomes a clean brush.
      stack.setDamageValue(stack.getDamageValue() + 1);
      if (stack.getDamageValue() > stack.getMaxDamage() && context.getPlayer() != null) {
        context.getPlayer().setItemInHand(context.getHand(), new ItemStack(com.peco2282.bcreborn.core.CoreItems.PAINTBRUSH.get()));
      }
    }
    return changed || level.isClientSide ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
  }

  private static final String[] VANILLA_COLOURED = {"_wool", "_carpet", "_terracotta", "_stained_glass", "_stained_glass_pane"};

  /** The same vanilla block in {@code color}, or null if the block has no colour variants. */
  static @Nullable BlockState recolourVanilla(BlockState state, DyeColor color) {
    var key = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(state.getBlock());
    if (key == null || !key.getNamespace().equals("minecraft")) return null;
    for (DyeColor current : DyeColor.values()) {
      for (String suffix : VANILLA_COLOURED) {
        if (key.getPath().equals(current.getName() + suffix)) {
          Block target = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("minecraft", color.getName() + suffix));
          return target == null ? null : target.withPropertiesOf(state);
        }
      }
    }
    return null;
  }

  @Override
  public boolean doesSneakBypassUse(ItemStack stack, LevelReader world, BlockPos pos, Player player) {
    return true;
  }
}