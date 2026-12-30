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
package com.peco2282.bcreborn.silicon.menu;

import com.peco2282.bcreborn.common.gui.slots.SlotOutput;
import com.peco2282.bcreborn.common.menu.BuildCraftMenu;
import com.peco2282.bcreborn.silicon.block.entity.ProgrammingTableBlockEntity;
import com.peco2282.bcreborn.silicon.SiliconMenuTypes;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ProgrammingTableMenu extends BuildCraftMenu<ProgrammingTableMenu> {
  /** Menu slot of the first option. */
  public static final int FIRST_OPTION = 2;
  private static final int OPTIONS = ProgrammingTableBlockEntity.OPTION_COLUMNS * ProgrammingTableBlockEntity.OPTION_ROWS;

  private final ProgrammingTableBlockEntity table;
  /** The options shown in the grid. The recipes are on the server only, so the client gets them as slot contents. */
  private final SimpleContainer options = new SimpleContainer(OPTIONS);
  private final DataSlot selectedOption = DataSlot.standalone();

  public ProgrammingTableMenu(int windowId, Inventory playerInventory, FriendlyByteBuf data) {
    this(windowId, playerInventory, getBlockEntity(playerInventory, data));
  }

  public ProgrammingTableMenu(int windowId, Inventory playerInventory, ProgrammingTableBlockEntity table) {
    super(SiliconMenuTypes.PROGRAMMING_TABLE.get(), windowId, playerInventory);
    this.table = table;
    addDataSlots(new LaserTableData(table));

    addSlot(new Slot(table, 0, 8, 36));
    addSlot(new SlotOutput(table, 1, 8, 90));
    for (int y = 0; y < ProgrammingTableBlockEntity.OPTION_ROWS; y++) {
      for (int x = 0; x < ProgrammingTableBlockEntity.OPTION_COLUMNS; x++) {
        addSlot(new Slot(options, x + y * ProgrammingTableBlockEntity.OPTION_COLUMNS, 43 + x * 18, 36 + y * 18) {
          @Override public boolean mayPlace(ItemStack stack) { return false; }
          @Override public boolean mayPickup(Player player) { return false; }
        });
      }
    }
    addDataSlot(selectedOption);
    updateOptions();

    for (int l = 0; l < 3; l++) {
      for (int k1 = 0; k1 < 9; k1++) {
        addSlot(new Slot(playerInventory, k1 + l * 9 + 9, 8 + k1 * 18, 123 + l * 18));
      }
    }

    for (int i1 = 0; i1 < 9; i1++) {
      addSlot(new Slot(playerInventory, i1, 8 + i1 * 18, 181));
    }
  }

  /** Place of the selected option in the grid, or -1. */
  public int getSelectedOption() {
    return selectedOption.get();
  }

  private void updateOptions() {
    if (table.getLevel() == null || table.getLevel().isClientSide) return;
    List<ItemStack> stacks = table.getOptions();
    for (int i = 0; i < OPTIONS; i++) {
      options.setItem(i, i < stacks.size() ? stacks.get(i) : ItemStack.EMPTY);
    }
    selectedOption.set(table.getSelectedOption());
  }

  @Override
  public void broadcastChanges() {
    updateOptions();
    super.broadcastChanges();
  }

  /** A click on an option selects or deselects it on the server; the option itself never moves. */
  @Override
  public void clicked(int slot, int button, ClickType type, Player player) {
    if (slot < FIRST_OPTION || slot >= FIRST_OPTION + OPTIONS) {
      super.clicked(slot, button, type, player);
    } else if ((type == ClickType.PICKUP || type == ClickType.QUICK_MOVE) && !player.level().isClientSide) {
      table.toggleOption(slot - FIRST_OPTION);
    }
  }

  @Override
  public boolean stillValid(Player entityplayer) {
    return table.stillValid(entityplayer);
  }
}
