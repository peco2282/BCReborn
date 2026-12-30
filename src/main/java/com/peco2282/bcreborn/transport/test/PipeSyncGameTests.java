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
package com.peco2282.bcreborn.transport.test;

import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.common.packet.s2c.BlockEntityUpdaterPacket;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.entity.PipeBlockEntity;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import com.peco2282.bcreborn.transport.pipe.TravelingItem;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What a pipe sends to the clients: like the original's small packets, only when something moved that a client cannot
 * work out by itself, and not the whole block entity tag every tick. A mock player beside the pipe collects the packets.
 */
@GameTestHolder(BCRebornTransport.MODID)
public class PipeSyncGameTests {
  private static final BlockPos PIPE = new BlockPos(1, 1, 1);

  @org.jetbrains.annotations.Contract("_, false, _ -> fail")
  private static void check(GameTestHelper helper, boolean condition, String message) {
    if (!condition) throw new GameTestAssertException(message);
  }

  private static PipeBlockEntity placePipe(GameTestHelper helper, BlockPos pos, PipeType type, PipeMaterial material) {
    BlockState state = TransportBlocks.get(type, material).get().defaultBlockState();
    helper.setBlock(pos, Block.updateFromNeighbourShapes(state, helper.getLevel(), helper.absolutePos(pos)));
    return TestBlocks.be(helper, pos, PipeBlockEntity.class);
  }

  /** A player who tracks the chunk of the test and records what the server sends about one pipe. */
  private static final class Watcher {
    private final GameTestHelper helper;
    private final BlockPos pos;
    private final ServerPlayer player;
    private final EmbeddedChannel channel;
    int fullTags;
    final List<byte[]> updates = new ArrayList<>();

    Watcher(GameTestHelper helper, BlockPos relative) {
      this.helper = helper;
      this.pos = helper.absolutePos(relative);
      // Not makeMockServerPlayerInLevel(): its connection has no channel, which Forge's login hooks need.
      var level = helper.getLevel();
      Connection connection = new Connection(PacketFlow.SERVERBOUND);
      this.channel = new EmbeddedChannel(connection);
      this.player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "bc-sync-watcher"));
      level.getServer().getPlayerList().placeNewPlayer(connection, player);
      player.setGameMode(GameType.CREATIVE);
      player.setPos(pos.getX() + 0.5, pos.getY() + 2, pos.getZ() + 0.5);
      helper.getLevel().getChunkSource().move(player);
      read();
      reset();
    }

    void reset() {
      fullTags = 0;
      updates.clear();
    }

    void read() {
      for (Object message; (message = channel.readOutbound()) != null; ) {
        if (message instanceof ClientboundBlockEntityDataPacket packet && packet.getPos().equals(pos)) fullTags++;
        if (message instanceof ClientboundCustomPayloadPacket packet
          && packet.getIdentifier().equals(updaterChannel())) {
          FriendlyByteBuf data = new FriendlyByteBuf(packet.getData().copy());
          if (data.readUnsignedByte() != updaterId()) continue;
          BlockEntityUpdaterPacket update = BlockEntityUpdaterPacket.decode(data);
          if (update.pos().equals(pos)) updates.add(update.data());
        }
      }
    }

    void leave() {
      helper.getLevel().getServer().getPlayerList().remove(player);
    }

    /** The channel name and the packet's id in it, read from a packet the channel itself builds. */
    private static net.minecraft.network.protocol.Packet<?> sample() {
      return com.peco2282.bcreborn.BCRebornCore.CHANNEL.toVanillaPacket(new BlockEntityUpdaterPacket(BlockPos.ZERO, new byte[0]),
        net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT);
    }

    private static net.minecraft.resources.ResourceLocation updaterChannel() {
      return ((ClientboundCustomPayloadPacket) sample()).getIdentifier();
    }

    private static int updaterId() {
      return ((ClientboundCustomPayloadPacket) sample()).getData().readUnsignedByte();
    }
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void movingItemIsSentOnlyWhenItsPathChanges(GameTestHelper helper) {
    helper.setBlock(PIPE.east(), Blocks.CHEST.defaultBlockState());
    PipeBlockEntity pipe = placePipe(helper, PIPE, PipeType.ITEM, PipeMaterial.COBBLESTONE);
    PipeBlockEntity copy = placePipe(helper, new BlockPos(1, 1, 2).above(), PipeType.ITEM, PipeMaterial.STONE);
    Watcher watcher = new Watcher(helper, PIPE);
    helper.startSequence()
      .thenIdle(5)
      .thenExecute(() -> {
        watcher.read();
        watcher.reset();
        pipe.getRuntime().injectItem(new ItemStack(Items.FLINT, 3), Direction.WEST, 0.02f, DyeColor.RED);
        watcher.read();
        check(helper, watcher.updates.size() == 1, "An injected item must be sent at once, got " + watcher.updates.size());
        copy.readData(new FriendlyByteBuf(Unpooled.wrappedBuffer(watcher.updates.get(0))));
        check(helper, copy.getTravelingItems().size() == 1, "The packet must carry the item");
        TravelingItem item = copy.getTravelingItems().get(0);
        TravelingItem original = pipe.getTravelingItems().get(0);
        check(helper, item.getStack().is(Items.FLINT) && item.getStack().getCount() == 3 && item.getColor() == DyeColor.RED
            && item.getEntryDirection() == Direction.WEST && item.getNextDirection() == Direction.EAST
            && item.getSpeed() == original.getSpeed() && item.getProgress() == original.getProgress(),
          "The packet must carry stack, paint, path, speed and progress");
        copy.getRuntime().readTransport(emptyItems());
        watcher.reset();
      })
      .thenIdle(20)
      .thenExecute(() -> {
        watcher.read();
        check(helper, !pipe.getTravelingItems().isEmpty(), "The item must still be on its way");
        check(helper, watcher.fullTags == 0 && watcher.updates.isEmpty(),
          "An item that only moves on must not be sent, got " + watcher.fullTags + " full tags and " + watcher.updates.size() + " updates");
      })
      .thenWaitUntil(() -> check(helper, pipe.getTravelingItems().isEmpty(), "The item must arrive"))
      .thenExecuteAfter(2, () -> {
        watcher.read();
        check(helper, watcher.fullTags == 0 && !watcher.updates.isEmpty(), "The empty pipe must be sent as an update");
        copy.readData(new FriendlyByteBuf(Unpooled.wrappedBuffer(watcher.updates.get(watcher.updates.size() - 1))));
        check(helper, copy.getTravelingItems().isEmpty(), "The last update must say that the pipe is empty");
        watcher.leave();
      })
      .thenSucceed();
  }

  private static FriendlyByteBuf emptyItems() {
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    buffer.writeEnum(PipeType.ITEM);
    buffer.writeVarInt(0);
    return buffer;
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void flowingFluidIsSentAtTheUpdateRate(GameTestHelper helper) {
    PipeBlockEntity pipe = placePipe(helper, PIPE, PipeType.FLUID, PipeMaterial.STONE);
    PipeBlockEntity copy = placePipe(helper, new BlockPos(1, 2, 2), PipeType.FLUID, PipeMaterial.COBBLESTONE);
    Watcher watcher = new Watcher(helper, PIPE);
    int[] ticks = {0};
    helper.onEachTick(() -> {
      if (ticks[0]++ < 45) {
        pipe.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).orElseThrow(IllegalStateException::new)
          .fill(new FluidStack(Fluids.WATER, 5), FluidAction.EXECUTE);
      }
    });
    helper.startSequence()
      .thenIdle(5)
      .thenExecute(() -> {
        watcher.read();
        watcher.reset();
      })
      .thenIdle(35)
      .thenExecute(watcher::read)
      .thenExecute(() -> check(helper, watcher.fullTags == 0 && watcher.updates.size() >= 5 && watcher.updates.size() <= 9,
        "35 ticks of filling need about 7 updates and no full tags, got " + watcher.updates.size() + " and " + watcher.fullTags))
      .thenIdle(20)
      .thenExecute(() -> {
        watcher.read();
        copy.readData(new FriendlyByteBuf(Unpooled.wrappedBuffer(watcher.updates.get(watcher.updates.size() - 1))));
        check(helper, TestBlocks.req(copy.getFluidTank()).getFluid().isFluidStackIdentical(TestBlocks.req(pipe.getFluidTank()).getFluid()),
          "The last update must match the pipe");
        check(helper, copy.getFluidTransportModule().getTransferState(Direction.WEST) == pipe.getFluidTransportModule().getTransferState(Direction.WEST),
          "The side the fluid came from must be sent");
        watcher.leave();
      })
      .thenSucceed();
  }

  @PrefixGameTestTemplate(false)
  @GameTest(template = "empty_3x3", templateNamespace = BCRebornTransport.MODID, timeoutTicks = 200)
  public void idlePowerPipeSendsNothing(GameTestHelper helper) {
    PipeBlockEntity pipe = placePipe(helper, PIPE, PipeType.ENERGY, PipeMaterial.GOLD);
    Watcher watcher = new Watcher(helper, PIPE);
    helper.startSequence()
      .thenIdle(25)
      .thenExecute(() -> {
        watcher.read();
        watcher.reset();
      })
      .thenIdle(50)
      .thenExecute(() -> {
        watcher.read();
        check(helper, watcher.fullTags == 0 && watcher.updates.isEmpty(),
          "An idle power pipe must not send anything, got " + watcher.fullTags + " full tags and " + watcher.updates.size() + " updates");
        TestBlocks.req(pipe.getEnergyTransportModule()).displayPower[0] = 120;
        PipeBlockEntity copy = placePipe(helper, new BlockPos(1, 2, 2), PipeType.ENERGY, PipeMaterial.STONE);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        pipe.getRuntime().writeTransport(buffer);
        copy.readData(buffer);
        check(helper, TestBlocks.req(copy.getEnergyTransportModule()).displayPower[0] == 120, "The shown power must be sent");
        watcher.leave();
      })
      .thenSucceed();
  }
}
