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
package com.peco2282.bcreborn.common.gui;

import com.peco2282.bcreborn.api.statements.IStatementParameter;
import com.peco2282.bcreborn.api.statements.StatementParameterItemStack;
import com.peco2282.bcreborn.common.screen.AdvancedInterfaceScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Created by asie on 1/24/15.
 */
public abstract class StatementParameterSlot extends AdvancedSlot {
  public int slot;
  public StatementSlot statementSlot;

  public StatementParameterSlot(AdvancedInterfaceScreen<?> gui, int x, int y, int slot, StatementSlot iStatementSlot) {
    super(gui, x, y);

    this.slot = slot;
    this.statementSlot = iStatementSlot;
    statementSlot.parameters.add(this);
  }

  @Override
  public boolean isDefined() {
    return getParameter() != null;
  }

  @org.jetbrains.annotations.Nullable
  @Override
  public String getDescription() {
    IStatementParameter parameter = getParameter();

    // HACK: We're explicitly returning null so that the item stack description is used.
    if (parameter != null && !(parameter instanceof StatementParameterItemStack)) {
      // The filler patterns give keys (their own screen translates them); a text that is no key stays as it is.
      String description = parameter.getDescription();
      return description != null ? com.peco2282.bcreborn.common.utils.StringUtils.localize(description) : "";
    } else {
      return null;
    }
  }

  @Override
  public ItemStack getItemStack() {
    IStatementParameter parameter = getParameter();
    if (parameter != null) {
      return parameter.getItemStack();
    } else {
      return ItemStack.EMPTY;
    }
  }

  @Nullable
  @Override
  public TextureAtlasSprite getIcon() {
    IStatementParameter parameter = getParameter();
    return parameter != null ? parameter.getIcon() : null;
  }

  @Nullable
  public abstract IStatementParameter getParameter();

  public boolean isAllowed() {
    return statementSlot.getStatement() != null && slot < statementSlot.getStatement().maxParameters();
  }

  public boolean isRequired() {
    return statementSlot.getStatement() != null && slot < statementSlot.getStatement().minParameters();
  }

  public abstract void setParameter(IStatementParameter param, boolean notifyServer);
}
