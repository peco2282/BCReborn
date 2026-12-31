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
package com.peco2282.bcreborn.builders.block.entity;

import com.peco2282.bcreborn.BCRebornCore;
import com.peco2282.bcreborn.api.core.IAreaProvider;
import com.peco2282.bcreborn.common.utils.Utils;
import com.peco2282.bcreborn.api.core.Position;
import com.peco2282.bcreborn.builders.BuildersBlockEntityTypes;
import com.peco2282.bcreborn.builders.blueprints.RecursiveBlueprintReader;
import com.peco2282.bcreborn.builders.menu.ArchitectMenu;
import com.peco2282.bcreborn.common.Box;
import com.peco2282.bcreborn.common.IBlockEntityContainer;
import com.peco2282.bcreborn.common.LaserData;
import com.peco2282.bcreborn.common.SimpleInventory;
import com.peco2282.bcreborn.common.block.entity.BuildCraftBlockEntity;
import com.peco2282.bcreborn.common.blueprint.BlueprintReadConfiguration;
import com.peco2282.bcreborn.common.internal.IBoxProvider;
import com.peco2282.bcreborn.common.internal.ILEDProvider;
import com.peco2282.bcreborn.api.serialization.BufferReader;
import com.peco2282.bcreborn.api.serialization.BufferWriter;
import com.peco2282.bcreborn.api.serialization.NbtReader;
import com.peco2282.bcreborn.api.serialization.NbtWriter;
import com.peco2282.bcreborn.common.packet.BCNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Locale;

public class ArchitectBlockEntity extends BuildCraftBlockEntity implements MenuProvider, ILEDProvider, Container, IBlockEntityContainer, IBoxProvider {

  private final SimpleInventory inv = new SimpleInventory(2, "Architect", 1);
  public String currentAuthorName = "";
  public Mode mode = Mode.NONE;
  public Box box = new Box();
  public String name = "";
  public BlueprintReadConfiguration readConfiguration = new BlueprintReadConfiguration();
  public ArrayList<LaserData> subLasers = new ArrayList<>();
  public ArrayList<BlockPos> subBlueprints = new ArrayList<>();
  private RecursiveBlueprintReader reader;
  private boolean clientIsWorking, initialized;

  public ArchitectBlockEntity(BlockPos pos, BlockState state) {
    super(BuildersBlockEntityTypes.ARCHITECT.get(), pos, state);
    box.kind = Box.Kind.BLUE_STRIPES;
  }

  public Box getBox() {
    return box;
  }

  public ArrayList<BlockPos> getSubBlueprints() {
    return subBlueprints;
  }

  public Container getInventory() {
    return inv;
  }

  @Override
  public void initialize() {
    super.initialize();
    if (!getLevel().isClientSide && !initialized) {
      if (!box.isInitialized()) {
        // Original TileArchitect.initialize(): take a landmark box that this table touches.
        IAreaProvider a = Utils.getNearbyAreaProvider(getLevel(), worldPosition);
        if (a != null) {
          mode = Mode.COPY;
          box.initialize(a.xMin(), a.yMin(), a.zMin(), a.xMax(), a.yMax(), a.zMax());
          if (box.isInitialized()) {
            box.createLaserData();
          }
          a.removeFromWorld();
          setChanged();
          getLevel().sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        if (!box.isInitialized()) {
          if (BCRebornCore.DEVELOPER_MODE) {
            mode = Mode.EDIT;
          } else {
            mode = Mode.NONE;
          }
        }
      } else {
        mode = Mode.COPY;
        box.createLaserData();
      }
      initialized = true;
    } else if (getLevel().isClientSide) {
      if (box.isInitialized()) {
        box.createLaserData();
      }
    }
  }

  @Override
  protected void tick(Level level, BlockPos pos, BlockState state) {
    if (!level.isClientSide) {
      // Original TileArchitect.updateEntity(): the reader stores the finished blueprint itself (createBlueprint),
      // so nothing is moved between the slots here.
      if (mode == Mode.COPY && reader != null) {
        reader.iterate();

        if (reader.isDone()) {
          reader = null;
          setChanged();
          level.sendBlockUpdated(pos, state, state, 3);
        }
      }
    }
  }

  @Override
  public void load(CompoundTag nbt) {
    NbtReader.of(nbt)
      .rawTagAction(super::load)
      .applySerializable("box", box)
      .applySerializable("Items", inv)
      .applyEnum("mode", Mode.class, it -> mode = it)
      .applyString("name", it -> name = it)
      .applyString("lastAuthor", it -> currentAuthorName = it)
      .applySerializable("readConfiguration", readConfiguration)
      .applyLongArray("subBlueprints", la -> {
        subBlueprints.clear();
        subLasers.clear();
        for (long tag : la) {
          addSubBlueprint(BlockPos.of(tag));
        }
      })

    ;
  }

  @Override
  protected void saveAdditional(CompoundTag nbt) {
    NbtWriter.of(nbt)
      .rawTagAction(super::saveAdditional)
      .putIf("box", box, box.isInitialized())
      .putSerializable("Items", inv)
      .putEnum("mode", mode)
      .putString("name", name)
      .putString("lastAuthor", currentAuthorName)
      .putSerializable("readConfiguration", readConfiguration)
      .putLongArray("subBlueprints", subBlueprints.stream().mapToLong(BlockPos::asLong).toArray());
  }

  @Override
  public void writeData(FriendlyByteBuf data) {
    BufferWriter.of(data)
      .writeSerializable(box)
      .writeString(name)
      .writeBoolean(getIsWorking())
      .writeEnum(mode)
      .writeIf(mode == Mode.COPY, buf -> buf
        .writeSerializable(readConfiguration)
        .writeCollection(subLasers)
      )
      .done();
  }

  @Override
  public void readData(FriendlyByteBuf stream) {
    BufferReader.of(stream)
      .applySerializable(box)
      .applyString(it -> name = it)
      .applyBoolean(it -> clientIsWorking = it)
      .applyEnum(Mode.class, e -> mode = e)
      .apply(it -> {
        if (level != null && level.isClientSide) {
          if (box.isInitialized()) {
            box.createLaserData();
          }
        }

        if (mode == Mode.COPY) {
          it
            .applySerializable(readConfiguration)
            .applySerializableCollection(LaserData::new, list -> {
              subLasers.clear();
              subLasers.addAll(list);
            });
        }
      });
  }

  private boolean getIsWorking() {
    return mode == Mode.COPY && reader != null;
  }

  public int getComputingProgressScaled(int scale) {
    if (reader != null) {
      return (int) (reader.getComputingProgressScaled() * scale);
    } else {
      return 0;
    }
  }

  public void setReadConfiguration(BlueprintReadConfiguration config) {
    this.readConfiguration = config;
  }

  public void rpcSetConfiguration(BlueprintReadConfiguration conf) {
    readConfiguration = conf;
    BCNetworkManager.sendSetReadArchitectConfiguration(getBlockPos(), readConfiguration);
  }

  public void addSubBlueprint(BlockEntity sub) {
    if (mode == Mode.COPY) {
      addSubBlueprint(sub.getBlockPos());
      setChanged();
      getLevel().sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
    }
  }

  private void addSubBlueprint(BlockPos pos) {
    subBlueprints.add(pos);

    LaserData laser = new LaserData(new Position(pos.getX(), pos.getY(), pos.getZ()), new Position(this.getBlockPos().getX(), this.getBlockPos().getY(), this.getBlockPos().getZ()));

    laser.head.x += 0.5F;
    laser.head.y += 0.5F;
    laser.head.z += 0.5F;

    laser.tail.x += 0.5F;
    laser.tail.y += 0.5F;
    laser.tail.z += 0.5F;

    laser.kind = com.peco2282.bcreborn.common.LaserKind.Blue;
    subLasers.add(laser);
  }

  public void storeBlueprintStack(ItemStack blueprintStack) {
    setItem(1, blueprintStack);
    removeItem(0, 1);
  }

  private void initializeBlueprint() {
    if (getLevel().isClientSide) {
      return;
    }

    if (mode == Mode.COPY) {
      reader = new RecursiveBlueprintReader(this);
    }
    setChanged();
    getLevel().sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
  }

  @Override
  public Component getName() {
    return getDisplayName();
  }

  public void setName(String name) {
    this.name = name;
  }

  @Override
  public Component getDisplayName() {
    // Original GuiArchitect: the title is the name of the block; the blueprint's name is only in the text field.
    return Component.translatable("menu.bcrebornbuilders.architect");
  }

  @Override
  public @Nullable AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
    return new ArchitectMenu(windowId, inventory, this);
  }

  @Override
  public AbstractContainerMenu createMenu(int p_58627_, Inventory p_58628_) {
    return new ArchitectMenu(p_58627_, p_58628_, this);
  }

  @Override
  public int getContainerSize() {
    return 2;
  }

  @Override
  public boolean isEmpty() {
    return inv.isEmpty();
  }

  @Override
  public ItemStack getItem(int p_18942_) {
    return inv.getItem(p_18942_);
  }

  @Override
  public ItemStack removeItem(int p_18942_, int p_18943_) {
    ItemStack result = inv.removeItem(p_18942_, p_18943_);
    if (p_18942_ == 0) {
      initializeBlueprint();
    }
    return result;
  }

  @Override
  public ItemStack removeItemNoUpdate(int p_18951_) {
    return inv.removeItemNoUpdate(p_18951_);
  }

  @Override
  public void setItem(int p_18944_, ItemStack p_18945_) {
    inv.setItem(p_18944_, p_18945_);
    if (p_18944_ == 0) {
      initializeBlueprint();
    }
  }

  /** Original isItemValidForSlot(): automation cannot insert into the Architect Table. */
  @Override
  public boolean canPlaceItem(int slot, ItemStack stack) {
    return false;
  }

  @Override
  public int getMaxStackSize() {
    return 1;
  }

  @Override
  public boolean stillValid(Player player) {
    return mode != Mode.NONE && super.stillValid(player);
  }

  @Override
  public void clearContent() {
    inv.clearContent();
  }

  @Override
  public int getLEDLevel(int led) {
    boolean condition = switch (led) {
      case 0 -> clientIsWorking;
      case 1 -> mode == Mode.COPY && box != null && box.isInitialized();
      case 2 -> mode == Mode.EDIT;
      default -> false;
    };
    return condition ? 15 : 0;
  }

  @Override
  public AABB getRenderBoundingBox() {
    Box completeBox = new Box(this).extendToEncompass(box);
    for (LaserData d : subLasers) {
      completeBox.extendToEncompass(d.tail);
    }
    return completeBox.getBoundingBox();
  }

  public enum Mode implements StringRepresentable {
    NONE, EDIT, COPY;

    @Override
    public String getSerializedName() {
      return name().toLowerCase(Locale.ROOT);
    }
  }
}
