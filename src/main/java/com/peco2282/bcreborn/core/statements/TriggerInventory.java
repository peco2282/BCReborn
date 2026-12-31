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
package com.peco2282.bcreborn.core.statements;

import com.peco2282.bcreborn.BCRebornCore;
import com.peco2282.bcreborn.api.StackHelper;
import com.peco2282.bcreborn.api.items.IList;
import com.peco2282.bcreborn.api.statements.IStatementContainer;
import com.peco2282.bcreborn.api.statements.IStatementParameter;
import com.peco2282.bcreborn.api.statements.ITriggerExternal;
import com.peco2282.bcreborn.api.statements.StatementParameterItemStack;
import com.peco2282.bcreborn.common.utils.StringUtils;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

import java.util.Locale;
import java.util.function.Function;

public class TriggerInventory extends BCStatement implements ITriggerExternal {

  public State state;

  public TriggerInventory(State state) {
    super(BCRebornCore.location("inventory." + state.name().toLowerCase(Locale.ENGLISH)));

    this.state = state;
  }

  @Override
  public int maxParameters() {
    return state == State.Contains || state == State.Space ? 1 : 0;
  }

  @Override
  public String getDescription() {
    return StringUtils.localize("gate.trigger.inventory." + state.name().toLowerCase(Locale.ENGLISH));
  }

  @Override
  public boolean isTriggerActive(BlockEntity tile, Direction side, IStatementContainer container, IStatementParameter[] parameters) {
    // Original: pipes are no inventories or tanks for gate triggers (a gate is OR-ed over every neighbour).
    if (tile instanceof com.peco2282.bcreborn.api.transport.IPipeBlockEntity) return false;
    return tile.getCapability(ForgeCapabilities.ITEM_HANDLER, side.getOpposite()).map(handler -> {
      ItemStack searchedStack = ItemStack.EMPTY;

      if (parameters.length >= 1 && parameters[0] != null) {
        searchedStack = parameters[0].getItemStack();
      }

      boolean foundItems = false;
      boolean foundSpace = false;
      boolean hasSlots = handler.getSlots() > 0;

      for (int i = 0; i < handler.getSlots(); i++) {
        ItemStack stack = handler.getStackInSlot(i);
        boolean matches = StackHelper.canStacksOrListsMerge(stack, searchedStack);
        foundItems |= !stack.isEmpty() && (searchedStack.isEmpty() || matches);
        // Original: without a parameter only an empty slot is space; a searched item must also be allowed there.
        foundSpace |= (stack.isEmpty() || matches && stack.getCount() < stack.getMaxStackSize())
          && (searchedStack.isEmpty() || searchedStack.getItem() instanceof IList || canPutInSlot(tile, side.getOpposite(), handler, i, searchedStack));
      }

      if (!hasSlots) {
        return false;
      }

      return switch (state) {
        case Empty -> !foundItems;
        case Contains -> foundItems;
        case Space -> foundSpace;
        default -> !foundSpace;
      };
    }).orElse(false);
  }

  /**
   * Original {@code IInvSlot.canPutStackInSlot()}: the slot takes the item, and takes it through this side. The Forge
   * wrapper of a sided container asks for the side only when it inserts, so {@code isItemValid} is not enough.
   */
  static boolean canPutInSlot(BlockEntity tile, Direction face, IItemHandler handler, int slot, ItemStack stack) {
    if (!handler.isItemValid(slot, stack)) return false;
    if (tile instanceof WorldlyContainer sided && handler instanceof SidedInvWrapper) {
      int[] slots = sided.getSlotsForFace(face);
      return slot < slots.length && sided.canPlaceItemThroughFace(slots[slot], stack, face);
    }
    return true;
  }

  @Override
  @OnlyIn(Dist.CLIENT)
  public void registerIcons(Function<ResourceLocation, TextureAtlasSprite> textureGetter) {
    icon = textureGetter.apply(BCRebornCore.location("triggers/trigger_inventory_" + state.name().toLowerCase(Locale.ENGLISH)));
  }

  @Override
  public IStatementParameter createParameter(int index) {
    return new StatementParameterItemStack(ItemStack.EMPTY);
  }

  public enum State {

    Empty, Contains, Space, Full
  }
}
