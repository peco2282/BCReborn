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
package com.peco2282.bcreborn.transport.pipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

public class TravelingItem {
  /** The format of {@code ItemStack.CODEC}, which leaves out the capability data other mods keep on their items. */
  private static final Codec<ItemStack> STACK_CODEC = CompoundTag.CODEC.comapFlatMap(tag -> {
    ItemStack stack = ItemStack.of(tag);
    return stack.isEmpty() ? DataResult.error(() -> "Unknown item in a pipe: " + tag.getString("id")) : DataResult.success(stack);
  }, stack -> stack.save(new CompoundTag()));
  public static final Codec<TravelingItem> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    STACK_CODEC.fieldOf("stack").forGetter(TravelingItem::getStack),
    Direction.CODEC.fieldOf("entry_direction").forGetter(TravelingItem::getEntryDirection),
    Codec.FLOAT.optionalFieldOf("progress", 0.0f).forGetter(TravelingItem::getProgress),
    Direction.CODEC.optionalFieldOf("next_direction").forGetter(item -> Optional.ofNullable(item.getNextDirection())),
    Codec.FLOAT.optionalFieldOf("speed", 0.01f).forGetter(TravelingItem::getSpeed),
    Codec.INT.optionalFieldOf("bounce_count", 0).forGetter(TravelingItem::getBounceCount),
    Codec.INT.optionalFieldOf("boosted_blocks", 0).forGetter(TravelingItem::getBoostedBlocksRemaining),
    DyeColor.CODEC.optionalFieldOf("color").forGetter(item -> Optional.ofNullable(item.getColor()))
  ).apply(instance, TravelingItem::new));
  private final ItemStack stack;

  /**
   * このアイテムが「現在のパイプに入ってきた方向」。
   * 例: 北から入ってきた場合は NORTH。
   * <p>
   * 折り返し時は入口と出口を交換し、到達した面から来た道を戻る。
   * <p>
   * 注意: 「現在の進行方向」は nextDirection が担う。
   * entryDirection は「どこから来たか」の記録であり、routing 除外判定にも使用される。
   * <p>
   * 将来 Diamond pipe / Iron pipe でフィルタリングを実装する際も、
   * この責務分離（来た方向 vs 次の方向）を維持すること。
   */
  private Direction entryDirection;

  private float progress; // 0.0 to 1.0
  private float prevProgress; // 前tickのprogress（partialTick補間用）
  private boolean centerReached; // 中央到達フラグ（Voidパイプ等で使用）
  @org.jetbrains.annotations.Nullable
  private Direction nextDirection;
  /** BuildCraft 1.7.10 TransportConstants.PIPE_DEFAULT_SPEED. */
  private float speed = 0.01f;
  // bounceCount は将来の jam detection / congestion system 用。
  // 現時点では挙動変更には使用しない。
  private int bounceCount;
  // 金パイプ加速後の残り距離カウンタ（ブロック数）。丸石=16、焼石=32 で減衰完了。
  private int boostedBlocksRemaining;
  /** Original {@code blacklist}: the sides this item came from or was refused at in this pipe (not saved). */
  private final EnumSet<Direction> blacklist = EnumSet.noneOf(Direction.class);
  /**
   * Original {@code TravelingItem.color}: the paint applied by a Lapis or Emzuli pipe, or null if unpainted.
   * It belongs to the travelling item, not to the stack, so it is lost when the item leaves the pipe network.
   */
  @Nullable
  private DyeColor color;

  public TravelingItem(ItemStack stack, Direction from) {
    this.stack = stack;
    // from はアイテムが「入ってきた側の面」(例: 北の隣パイプから来た → from=NORTH)
    // entryDirection はその方向をそのまま保持する（来た方向 = NORTH）
    this.entryDirection = from;
    this.progress = 0;
    this.prevProgress = 0;
    this.nextDirection = null;
  }

  public TravelingItem(ItemStack stack, Direction from, float speed) {
    this(stack, from);
    this.speed = speed;
  }

  @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
  private TravelingItem(ItemStack stack, Direction entryDirection, float progress, Optional<Direction> nextDirection, float speed, int bounceCount, int boostedBlocksRemaining, Optional<DyeColor> color) {
    this.stack = stack;
    this.entryDirection = entryDirection;
    this.progress = progress;
    this.prevProgress = progress;
    this.nextDirection = nextDirection.orElse(null);
    this.speed = speed;
    this.bounceCount = bounceCount;
    this.boostedBlocksRemaining = boostedBlocksRemaining;
    this.color = color.orElse(null);
  }

  public static TravelingItem load(CompoundTag tag) {
    return CODEC.parse(NbtOps.INSTANCE, tag).resultOrPartial(System.err::println).orElseThrow();
  }

  @org.jetbrains.annotations.Nullable
  public Direction getNextDirection() {
    return nextDirection;
  }

  public void setNextDirection(@org.jetbrains.annotations.Nullable Direction nextDirection) {
    this.nextDirection = nextDirection;
  }

  @Nullable
  public DyeColor getColor() {
    return color;
  }

  public void setColor(@Nullable DyeColor color) {
    this.color = color;
  }

  public ItemStack getStack() {
    return stack;
  }

  /**
   * このアイテムが現在のパイプに入ってきた方向を返す。
   * routing 時の除外判定（来た方向には戻らない）に使用する。
   * 折り返し時の出口は、元の entryDirection と同じ面になる。
   */
  public Direction getEntryDirection() {
    return entryDirection;
  }

  public void addToBlacklist(Direction side) {
    blacklist.add(side);
  }

  public boolean isBlacklisted(Direction side) {
    return blacklist.contains(side);
  }

  public boolean hasSameBlacklist(TravelingItem other) {
    return blacklist.equals(other.blacklist);
  }

  public void reverse() {
    if (nextDirection == null) return;
    Direction previousEntry = entryDirection;
    entryDirection = nextDirection;
    nextDirection = previousEntry;
    progress = 0;
    prevProgress = 0;
    centerReached = false;
    incrementBounceCount();
  }

  public float getProgress() {
    return progress;
  }

  public void setProgress(float progress) {
    this.progress = progress;
  }

  public int getBoostedBlocksRemaining() {
    return boostedBlocksRemaining;
  }

  public void setBoostedBlocksRemaining(int blocks) {
    this.boostedBlocksRemaining = blocks;
  }

  public int getBounceCount() {
    return bounceCount;
  }

  public void incrementBounceCount() {
    bounceCount++;
  }

  public void resetBounceCount() {
    bounceCount = 0;
  }

  public float getSpeed() {
    return speed;
  }

  public void setSpeed(float speed) {
    this.speed = speed;
  }

  public void tick(Level level, BlockPos pos) {
    // 毎 tick speed 分だけ進捗を加算する。progress >= 1.0 で到達判定。
    prevProgress = progress;
    progress += speed;
  }

  /**
   * アイテムがパイプ中央（progress >= 0.5）に到達したかどうか。
   * 一度 true になったら次のパイプへ移動するまで true を返し続ける。
   * Voidパイプ等の「中央到達時処理」に使用する。
   */
  public boolean isAtCenter() {
    return progress >= 0.5f;
  }

  public boolean isCenterReached() {
    return centerReached;
  }

  public void setCenterReached(boolean centerReached) {
    this.centerReached = centerReached;
  }

  public float getPrevProgress() {
    return prevProgress;
  }

  public void setPrevProgress(float prevProgress) {
    this.prevProgress = prevProgress;
  }

  public boolean isReached() {
    return progress >= 1.0f;
  }

  /** Only what the client draws and moves on by itself; the save data goes through {@link #CODEC}. */
  public void writeSync(FriendlyByteBuf buffer) {
    buffer.writeItem(stack);
    buffer.writeByte(entryDirection.get3DDataValue());
    buffer.writeByte(nextDirection == null ? -1 : nextDirection.get3DDataValue());
    buffer.writeByte(color == null ? -1 : color.getId());
    buffer.writeFloat(progress);
    buffer.writeFloat(speed);
  }

  public static TravelingItem readSync(FriendlyByteBuf buffer) {
    ItemStack stack = buffer.readItem();
    Direction entry = Direction.from3DDataValue(buffer.readByte());
    int next = buffer.readByte();
    int color = buffer.readByte();
    return new TravelingItem(stack, entry, buffer.readFloat(),
      Optional.ofNullable(next < 0 ? null : Direction.from3DDataValue(next)), buffer.readFloat(), 0, 0,
      Optional.ofNullable(color < 0 ? null : DyeColor.byId(color)));
  }

  public CompoundTag save() {
    return (CompoundTag) CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow(false, System.err::println);
  }
}
