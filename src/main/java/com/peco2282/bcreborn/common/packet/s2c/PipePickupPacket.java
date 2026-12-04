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
package com.peco2282.bcreborn.common.packet.s2c;

import com.peco2282.bcreborn.common.bean.Packet;
import com.peco2282.bcreborn.common.packet.CustomPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Original TransportProxy.obsidianPipePickup(): shows an item flying into an Obsidian pipe. */
@Packet(direction = NetworkDirection.PLAY_TO_CLIENT)
public record PipePickupPacket(int entityId, BlockPos pipe) implements CustomPacket {
  public static PipePickupPacket decode(FriendlyByteBuf buffer) {
    return new PipePickupPacket(buffer.readVarInt(), buffer.readBlockPos());
  }

  @Override
  public void encode(FriendlyByteBuf buffer) {
    buffer.writeVarInt(entityId);
    buffer.writeBlockPos(pipe);
  }

  @Override
  public void handle(Supplier<NetworkEvent.Context> supplier) {
    NetworkEvent.Context ctx = supplier.get();
    ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
      com.peco2282.bcreborn.transport.block.render.PipePickupParticle.spawn(entityId, pipe)));
    ctx.setPacketHandled(true);
  }
}
