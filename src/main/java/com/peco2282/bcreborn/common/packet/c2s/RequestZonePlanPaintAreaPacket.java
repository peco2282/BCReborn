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
package com.peco2282.bcreborn.common.packet.c2s;

import com.peco2282.bcreborn.common.bean.Packet;
import com.peco2282.bcreborn.common.packet.CustomPacket;
import com.peco2282.bcreborn.robotics.RoboticsBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Adds a rectangle to the zone of one colour, or removes it. The original sent the whole zone, which is more than a
 * client may send in one packet (32767 bytes) once the zone is about 900 blocks wide.
 */
@Packet(direction = NetworkDirection.PLAY_TO_SERVER)
public record RequestZonePlanPaintAreaPacket(BlockPos pos, int index, int x1, int z1, int x2, int z2,
                                             boolean add) implements CustomPacket {
  public static RequestZonePlanPaintAreaPacket decode(FriendlyByteBuf buffer) {
    return new RequestZonePlanPaintAreaPacket(
      buffer.readBlockPos(),
      buffer.readUnsignedByte(),
      buffer.readInt(),
      buffer.readInt(),
      buffer.readInt(),
      buffer.readInt(),
      buffer.readBoolean()
    );
  }

  @Override
  public void encode(FriendlyByteBuf buffer) {
    buffer.writeBlockPos(pos);
    buffer.writeByte(index);
    buffer.writeInt(x1);
    buffer.writeInt(z1);
    buffer.writeInt(x2);
    buffer.writeInt(z2);
    buffer.writeBoolean(add);
  }

  @Override
  public void handle(Supplier<NetworkEvent.Context> supplier) {
    NetworkEvent.Context ctx = supplier.get();
    ctx.enqueueWork(() -> getMenuBlockEntity(ctx, pos, RoboticsBlockEntityTypes.ZONE_PLAN.get())
      .ifPresent(be -> be.paintArea(index, x1, z1, x2, z2, add)));
    ctx.setPacketHandled(true);
  }
}
