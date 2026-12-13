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
package com.peco2282.bcreborn.transport.statements;

import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.api.statements.IStatementContainer;
import com.peco2282.bcreborn.api.statements.IStatementParameter;
import com.peco2282.bcreborn.api.statements.ITriggerInternal;
import com.peco2282.bcreborn.api.statements.StatementParameterItemStack;
import com.peco2282.bcreborn.api.transport.IPipe;
import com.peco2282.bcreborn.common.utils.StringUtils;
import com.peco2282.bcreborn.core.statements.BCStatement;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.gates.Gate;
import com.peco2282.bcreborn.transport.pipe.TravelingItem;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Function;

public class TriggerPipeContents extends BCStatement implements ITriggerInternal {

  private final PipeContents kind;

  public TriggerPipeContents(PipeContents kind) {
    super(BCRebornTransport.location("pipe.contents." + kind.name().toLowerCase(Locale.ENGLISH)));
    this.kind = kind;
    kind.trigger = this;
  }

  @Override
  public int maxParameters() {
    return switch (kind) {
      case containsItems, containsFluids -> 1;
      default -> 0;
    };
  }

  @Override
  public String getDescription() {
    return StringUtils.localize("gate.trigger.pipe." + kind.name());
  }

  @Override
  public boolean isTriggerActive(@Nullable IStatementContainer container, IStatementParameter[] parameters) {
    if (!(container instanceof Gate gate)) {
      return false;
    }

    IPipe apiPipe = gate.getPipe();

    PipeBlockEntity pipe;
    if (apiPipe instanceof PipeBlockEntity) {
      pipe = (PipeBlockEntity) apiPipe;
    } else if (apiPipe.getBlockEntity() instanceof PipeBlockEntity) {
      pipe = (PipeBlockEntity) apiPipe.getBlockEntity();
    } else {
      return false;
    }

    IStatementParameter parameter = parameters.length > 0 ? parameters[0] : null;
    ItemStack paramStack = parameter == null ? ItemStack.EMPTY : parameter.getItemStack();

    switch (pipe.getTransportType()) {
      case ITEM -> {
        if (kind == PipeContents.empty) {
          return pipe.getTravelingItems().isEmpty();
        } else if (kind == PipeContents.containsItems) {
          if (!paramStack.isEmpty()) {
            // Original StackHelper.isMatchingItemOrList: a List parameter matches what it lists.
            for (TravelingItem item : pipe.getTravelingItems()) {
              if (com.peco2282.bcreborn.api.StackHelper.isMatchingItemOrList(paramStack, item.getStack())) {
                return true;
              }
            }
          } else {
            return !pipe.getTravelingItems().isEmpty();
          }
        }
      }
      case FLUID -> {
        // Original fluidType: the fluid in the pipe (or the one that just passed through).
        var module = pipe.getFluidTransportModule();
        var tank = pipe.getFluidTank();
        net.minecraftforge.fluids.FluidStack fluid = tank != null && !tank.getFluid().isEmpty() ? tank.getFluid()
          : module != null ? module.getFlowFluid() : net.minecraftforge.fluids.FluidStack.EMPTY;
        if (kind == PipeContents.empty) {
          return fluid.isEmpty();
        } else if (!paramStack.isEmpty()) {
          var searched = net.minecraftforge.fluids.FluidUtil.getFluidContained(paramStack);
          if (searched.isPresent()) {
            return !fluid.isEmpty() && searched.get().isFluidEqual(fluid);
          }
        } else {
          return !fluid.isEmpty();
        }
      }
      case ENERGY -> {
        var module = pipe.getEnergyTransportModule();
        if (module == null) return false;
        boolean flowing = false;
        for (short s : module.displayPower) {
          if (s > 0) flowing = true;
        }
        return switch (kind) {
          case empty -> !flowing;
          case containsEnergy -> flowing;
          case requestsEnergy -> module.isQueryingPower();
          default -> module.isOverloaded();
        };
      }
      default -> {
      }
    }

    return false;
  }

  @Override
  public IStatementParameter createParameter(int index) {
    return new StatementParameterItemStack(ItemStack.EMPTY);
  }

  @Override
  @OnlyIn(Dist.CLIENT)
  public void registerIcons(Function<ResourceLocation, TextureAtlasSprite> textureGetter) {
    icon = textureGetter.apply(BCRebornTransport.location("triggers/trigger_pipecontents_" + kind.name().toLowerCase(Locale.ENGLISH)));
  }

  public enum PipeContents implements StringRepresentable {
    empty,
    containsItems,
    containsFluids,
    containsEnergy,
    requestsEnergy,
    tooMuchEnergy;
    public ITriggerInternal trigger;

    @Override
    public String getSerializedName() {
      return name().toLowerCase(Locale.ENGLISH);
    }
  }
}
