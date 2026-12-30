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
package com.peco2282.bcreborn.transport.pipe.behaviour.impl.energy;

import com.peco2282.bcreborn.api.statements.IActionInternal;
import com.peco2282.bcreborn.api.statements.StatementSlot;
import com.peco2282.bcreborn.api.IToolWrench;
import com.peco2282.bcreborn.api.transport.PowerMode;
import com.peco2282.bcreborn.common.GeneralConfig;
import com.peco2282.bcreborn.common.utils.Wrenches;
import com.peco2282.bcreborn.transport.TransportStatements;
import com.peco2282.bcreborn.transport.statements.ActionPowerLimiter;
import java.util.Collection;
import java.util.List;
import net.minecraft.world.level.block.state.BlockState;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 鉄のエネルギーパイプの振る舞い。
 * 転送量を PowerMode の段階で制限できる。レンチ右クリックで次、スニーク + レンチで前の段階へ。
 * 20RF/t ～ 1280RF/t まで対応。
 * 転送量の設定は PipeBlockEntity の ironPipeEnergyLimit フィールドで管理する。
 * エネルギー転送ロジックは EnergyTransportModule が一元管理する。
 */
public class IronEnergyPipeBehaviour extends StandardEnergyPipeBehaviour {
  public static final IronEnergyPipeBehaviour INSTANCE = new IronEnergyPipeBehaviour();

  private IronEnergyPipeBehaviour() {
  }

  /** Original {@code PipePowerIron.getActions()}: one power limiter action per {@link PowerMode}. */
  @Override
  public void addActions(PipeBlockEntity pipe, List<IActionInternal> actions) {
    for (PowerMode mode : PowerMode.VALUES) {
      actions.add(TransportStatements.ACTION_POWER_LIMITER.get(mode).get());
    }
  }

  /** Original {@code PipePowerIron.actionsActivated()}: the first active limiter sets the mode. */
  @Override
  public void onActionsActivated(PipeBlockEntity pipe, Collection<StatementSlot> actions) {
    for (StatementSlot slot : actions) {
      if (slot.statement instanceof ActionPowerLimiter limiter) {
        if (pipe.getIronPipeEnergyLimit() != limiter.limit.maxPower) {
          pipe.setIronPipeEnergyLimit(limiter.limit.maxPower);
        }
        break;
      }
    }
  }

  /**
   * Original {@code PipePowerIron.updateEntity()}: {@code transport.maxPower = getMode().maxPower} every tick, so
   * the limit also holds after a reload (the module is rebuilt with the material default).
   */
  @Override
  public void tick(PipeBlockEntity pipe, Level level, BlockPos pos, BlockState state) {
    var module = pipe.getEnergyTransportModule();
    if (module != null && module.getMaxPower() != pipe.getIronPipeEnergyLimit()) {
      module.setMaxPower(pipe.getIronPipeEnergyLimit());
    }
  }

  @Override
  protected int getMaxTransferRate(PipeMaterial material) {
    // 鉄パイプのデフォルト上限は 1280 RF/t
    return PipeMaterial.IRON.getEnergyTransferRate();
  }

  /**
   * Original {@code PipePowerIron.blockActivated()}: a wrench selects the next limit, sneak + wrench the previous one.
   * As in the original the message is made on the client, whose config decides whether it shows numbers.
   * {@code PipeBlock} sends a wrench to {@code onWrenchUse}, never to {@code onUse}.
   */
  @Override
  public InteractionResult onWrenchUse(PipeBlockEntity pipe, Level level, BlockPos pos,
                                 Player player, InteractionHand hand, BlockHitResult hit) {
    if (!(Wrenches.asWrench(player.getItemInHand(hand)) instanceof IToolWrench wrench) || !wrench.canWrench(player, pos)) {
      return InteractionResult.PASS;
    }
    PowerMode current = PowerMode.fromMaxPower(pipe.getIronPipeEnergyLimit());
    PowerMode mode = player.isShiftKeyDown() ? current.getPrevious() : current.getNext();
    if (level.isClientSide) {
      player.displayClientMessage(modeMessage(mode, GeneralConfig.isHidePowerValues()), true);
    } else {
      pipe.setIronPipeEnergyLimit(mode.maxPower);
      var module = pipe.getEnergyTransportModule();
      if (module != null) module.setMaxPower(mode.maxPower);
      wrench.wrenchUsed(player, pos);
    }
    return InteractionResult.sidedSuccess(level.isClientSide);
  }

  /** The chat line for a new limit, as a number or (with hidden power values) as a level name. */
  public static Component modeMessage(PowerMode mode, boolean hideNumbers) {
    return hideNumbers
      ? Component.translatable("chat.pipe.power.iron.mode.numberless", Component.translatable("chat.pipe.power.iron.level." + mode.maxPower))
      : Component.translatable("chat.pipe.power.iron.mode", mode.maxPower);
  }
}
