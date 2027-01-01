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
package com.peco2282.bcreborn.common.blueprint;

import com.peco2282.bcreborn.BCReborn;
import com.peco2282.bcreborn.api.blueprints.BuilderAPI;
import com.peco2282.bcreborn.api.blueprints.Schematic;
import com.peco2282.bcreborn.api.blueprints.SchematicBlock;
import com.peco2282.bcreborn.api.blueprints.SchematicEntity;
import com.peco2282.bcreborn.api.core.BuildCraftAPI;
import com.peco2282.bcreborn.api.core.IInvSlot;
import com.peco2282.bcreborn.api.core.StackKey;
import com.peco2282.bcreborn.common.builder.*;
import com.peco2282.bcreborn.common.builder.BuildingSlotBlock.Mode;
import com.peco2282.bcreborn.common.inventory.InventoryCopy;
import com.peco2282.bcreborn.common.inventory.InventoryIterator;
import com.peco2282.bcreborn.common.utils.BlockUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.Map.Entry;

public class BptBuilderBlueprint extends BptBuilderBase {
  private final ArrayList<RequirementItemStack> neededItems = new ArrayList<>();
  private final LinkedList<BuildingSlotEntity> entityList = new LinkedList<>();
  private final LinkedList<BuildingSlot> postProcessing = new LinkedList<>();
  private final IndexRequirementMap requirementMap = new IndexRequirementMap();
  protected HashSet<Integer> builtEntities = new HashSet<>();
  /** The materials of slots a robot paid for but could not reach ({@link #postponeSlot}). */
  private final HashMap<BlockPos, LinkedList<ItemStack>> paidSlots = new HashMap<>();
  protected HashMap<BuilderItemMetaPair, List<BuildingSlotBlock>> buildList = new HashMap<>();
  protected int[] buildStageOccurences;
  private BuildingSlotMapIterator iterator;

  public BptBuilderBlueprint(Blueprint bluePrint, Level world, int x, int y, int z) {
    super(bluePrint, world, x, y, z);
  }

  @Override
  protected void internalInit() {
    for (int j = blueprint.sizeY - 1; j >= 0; --j) {
      int yCoord = j + y - blueprint.anchorY;

      // 1.7.10 worlds spanned y = 0..height; use the level's real build range (negative y included).
      if (context.world.isOutsideBuildHeight(yCoord)) {
        continue;
      }

      for (int i = 0; i < blueprint.sizeX; ++i) {
        int xCoord = i + x - blueprint.anchorX;

        for (int k = 0; k < blueprint.sizeZ; ++k) {
          int zCoord = k + z - blueprint.anchorZ;

          if (!isLocationUsed(xCoord, yCoord, zCoord)) {
            SchematicBlock slot = (SchematicBlock) blueprint.get(i, j, k);

            // Original: an empty position is cleared (as air) only when the blueprint excavates.
            if (slot == null && !blueprint.excavate) {
              continue;
            }
            if (slot == null) {
              slot = new SchematicBlock();
              slot.state = Blocks.AIR.defaultBlockState();
            }

            if (!SchematicRegistry.INSTANCE.isAllowedForBuilding(slot.state)) {
              continue;
            }

            BuildingSlotBlock b = new BuildingSlotBlock();
            b.schematic = slot;
            b.x = xCoord;
            b.y = yCoord;
            b.z = zCoord;
            b.mode = BuildingSlotBlock.Mode.ClearIfInvalid;
            b.buildStage = 0;

            addToBuildList(b);
          }
        }
      }
    }

    LinkedList<BuildingSlotBlock> tmpStandalone = new LinkedList<>();
    LinkedList<BuildingSlotBlock> tmpExpanding = new LinkedList<>();

    for (int j = 0; j < blueprint.sizeY; ++j) {
      int yCoord = j + y - blueprint.anchorY;

      // 1.7.10 worlds spanned y = 0..height; use the level's real build range (negative y included).
      if (context.world.isOutsideBuildHeight(yCoord)) {
        continue;
      }

      for (int i = 0; i < blueprint.sizeX; ++i) {
        int xCoord = i + x - blueprint.anchorX;

        for (int k = 0; k < blueprint.sizeZ; ++k) {
          int zCoord = k + z - blueprint.anchorZ;

          SchematicBlock slot = (SchematicBlock) blueprint.get(i, j, k);

          if (slot == null || !SchematicRegistry.INSTANCE.isAllowedForBuilding(slot.state)) {
            continue;
          }

          BuildingSlotBlock b = new BuildingSlotBlock();
          b.schematic = slot;
          b.x = xCoord;
          b.y = yCoord;
          b.z = zCoord;
          b.mode = BuildingSlotBlock.Mode.Build;

          if (!isLocationUsed(xCoord, yCoord, zCoord)) {
            switch (slot.getBuildStage()) {
              case STANDALONE:
                tmpStandalone.add(b);
                b.buildStage = 1;
                break;
              case EXPANDING:
                tmpExpanding.add(b);
                b.buildStage = 2;
                break;
            }
          } else {
            postProcessing.add(b);
          }
        }
      }
    }

    for (BuildingSlotBlock b : tmpStandalone) {
      addToBuildList(b);
    }
    for (BuildingSlotBlock b : tmpExpanding) {
      addToBuildList(b);
    }

    int seqId = 0;

    for (SchematicEntity e : ((Blueprint) blueprint).entities) {

      BuildingSlotEntity b = new BuildingSlotEntity();
      b.schematic = e;
      b.sequenceNumber = seqId;

      if (!builtEntities.contains(seqId)) {
        entityList.add(b);
      } else {
        postProcessing.add(b);
      }

      seqId++;
    }

    recomputeNeededItems();
  }

  public void deploy() {
    initialize();

    for (List<BuildingSlotBlock> lb : buildList.values()) {
      for (BuildingSlotBlock b : lb) {
        if (b.mode == Mode.ClearIfInvalid) {
          context.world.setBlock(new BlockPos(b.x, b.y, b.z), Blocks.AIR.defaultBlockState(), 3);
        } else if (!b.schematic.doNotBuild()) {
          b.stackConsumed = new LinkedList<>();

          try {
            for (ItemStack stk : b.getRequirements(context)) {
              if (stk != null) {
                b.stackConsumed.add(stk.copy());
              }
            }
          } catch (Throwable t) {
            BCReborn.commonLogger().error("Blueprint deploy error", t);
          }

          b.writeToWorld(context);
        }
      }
    }

    for (BuildingSlotEntity e : entityList) {
      e.stackConsumed = new LinkedList<>();

      try {
        for (ItemStack stk : e.getRequirements(context)) {
          if (stk != null) {
            e.stackConsumed.add(stk.copy());
          }
        }
      } catch (Throwable t) {
        BCReborn.commonLogger().error("Blueprint deploy error", t);
      }

      e.writeToWorld(context);
    }

    for (List<BuildingSlotBlock> lb : buildList.values()) {
      for (BuildingSlotBlock b : lb) {
        if (b.mode != Mode.ClearIfInvalid) {
          b.postProcessing(context);
        }
      }
    }

    for (BuildingSlotEntity e : entityList) {
      e.postProcessing(context);
    }
  }

  private void checkDone() {
    done = getBuildListCount() == 0 && entityList.isEmpty();
  }

  private int getBuildListCount() {
    int out = 0;
    if (buildStageOccurences != null) {
      for (int buildStageOccurence : buildStageOccurences) {
        out += buildStageOccurence;
      }
    }
    return out;
  }

  @org.jetbrains.annotations.Nullable
  @Override
  public BuildingSlot reserveNextBlock(Level world) {
    if (getBuildListCount() != 0) {
      BuildingSlot slot = internalGetNextBlock(world, null);
      checkDone();

      if (slot != null) {
        slot.reserved = true;
        if (slot instanceof BuildingSlotBlock block && block.mode == Mode.Build) {
          LinkedList<ItemStack> paid = paidSlots.remove(new BlockPos(block.x, block.y, block.z));
          if (paid != null) slot.stackConsumed = paid;
        }
      }

      return slot;
    }

    return null;
  }

  /**
   * Gives a reserved slot back so that the other slots come first. Its materials are kept for whoever takes it next.
   */
  public void postponeSlot(BuildingSlot slot) {
    slot.postponed = true;
    slot.reserved = false;
    if (slot instanceof BuildingSlotBlock block && block.mode == Mode.Build && block.stackConsumed != null) {
      paidSlots.put(new BlockPos(block.x, block.y, block.z), block.stackConsumed);
    } else {
      slot.stackConsumed = null; // the tools of a block to clear are put in again when it is reserved
    }
  }

  /** Takes the materials of the postponed slots, for a marker that is broken before they are built. */
  public List<ItemStack> removePaidMaterials() {
    List<ItemStack> stacks = new ArrayList<>();
    paidSlots.values().forEach(stacks::addAll);
    paidSlots.clear();
    return stacks;
  }

  private void addToBuildList(BuildingSlotBlock b) {
    BuilderItemMetaPair imp = new BuilderItemMetaPair(context, b);
    if (!buildList.containsKey(imp)) {
      buildList.put(imp, new ArrayList<>());
    }
    buildList.get(imp).add(b);

    if (buildStageOccurences == null) {
      buildStageOccurences = new int[Math.max(3, b.buildStage + 1)];
    } else if (buildStageOccurences.length <= b.buildStage) {
      int[] newBSO = new int[b.buildStage + 1];
      System.arraycopy(buildStageOccurences, 0, newBSO, 0, buildStageOccurences.length);
      buildStageOccurences = newBSO;
    }
    buildStageOccurences[b.buildStage]++;

    if (b.mode == Mode.Build) {
      requirementMap.add(b, context);
      b.internalRequirementRemovalListener = requirementMap;
    }
  }

  @Override
  public @Nullable BuildingSlot getNextBlock(Level world, AbstractBuilderBlockEntity inv) {
    if (getBuildListCount() != 0) {
      BuildingSlot slot = internalGetNextBlock(world, inv);
      checkDone();
      return slot;
    }

    if (!entityList.isEmpty()) {
      BuildingSlot slot = internalGetNextEntity(world, inv);
      checkDone();
      return slot;
    }

    checkDone();
    return null;
  }

  protected boolean readyForSlotLookup(@Nullable AbstractBuilderBlockEntity builder) {
    // Original: no builder (a builder robot reserving a slot at a construction marker) is always ready.
    return builder == null || builder.energyAvailable() >= BuilderAPI.BREAK_ENERGY;
  }

  /**
   * Gets the next available block. If builder is not null, then building will
   * be verified and performed. Otherwise, the next possible building slot is
   * returned, possibly for reservation, with no building.
   */
  @org.jetbrains.annotations.Nullable
  private BuildingSlot internalGetNextBlock(Level world, @Nullable AbstractBuilderBlockEntity builder) {
    if (!readyForSlotLookup(builder)) {
      return null;
    }

    if (iterator == null) {
      iterator = new BuildingSlotMapIterator(this, builder);
    }

    BuildingSlotBlock slot;
    iterator.refresh(builder);

    while (readyForSlotLookup(builder) && (slot = iterator.next()) != null) {
      if (!world.isLoaded(new BlockPos(slot.x, slot.y, slot.z))) {
        continue;
      }

      boolean skipped = false;

      for (int i = 0; i < slot.buildStage; i++) {
        if (buildStageOccurences[i] > 0) {
          iterator.skipKey();
          skipped = true;
          break;
        }
      }

      if (skipped) {
        continue;
      }

      if (slot.built) {
        iterator.remove();
        markLocationUsed(slot.x, slot.y, slot.z);
        postProcessing.add(slot);

        continue;
      }

      if (slot.reserved) {
        continue;
      }

      try {
        if (slot.isAlreadyBuilt(context)) {
          if (slot.mode == Mode.Build) {
            requirementMap.remove(slot);

            // Even slots that considered already built may need
            // post processing calls. For example, flowing water
            // may need to be adjusted, engines may need to be
            // turned to the right direction, etc.
            postProcessing.add(slot);
          }

          iterator.remove();
          continue;
        }

        if (BlockUtils.isUnbreakableBlock(world, slot.x, slot.y, slot.z)) {
          // if the block can't be broken, just forget this iterator
          iterator.remove();
          markLocationUsed(slot.x, slot.y, slot.z);
          requirementMap.remove(slot);
        } else {
          if (slot.mode == Mode.ClearIfInvalid) {
            if (BuildCraftAPI.isSoftBlock(world, slot.x, slot.y,
              slot.z)
              || isBlockBreakCanceled(world, slot.x, slot.y, slot.z)) {
              // The original marks the location as used here and below. The block is still to be built, so a world
              // saved during the work would load a blueprint that is done without it.
              iterator.remove();
            } else if (builder == null) {
              // Original: only reserved here; the robot breaks the block itself.
              createDestroyItems(slot);
              return slot;
            } else {
              if (canDestroy(builder, context, slot)) {
                consumeEnergyToDestroy(builder, slot);
                createDestroyItems(slot);

                iterator.remove();
                return slot;
              }
            }
          } else if (!slot.schematic.doNotBuild()) {
            if (builder == null) {
              // Original: only reserved here; the robot brings the requirements and builds the slot itself.
              return slot;
            } else if (checkRequirements(builder, slot.schematic)) {
              if (!BuildCraftAPI.isSoftBlock(world, slot.x, slot.y,
                slot.z) || requirementMap.contains(new BlockPos(slot.x, slot.y, slot.z))) {
                continue; // Can't build yet, wait (#2751)
              } else if (isBlockPlaceCanceled(world, slot.x, slot.y, slot.z, slot.schematic)) {
                // Forge does not allow us to place a block in
                // this position.
                iterator.remove();
                requirementMap.remove(slot);
                markLocationUsed(slot.x, slot.y, slot.z);
                continue;
              }

              // At this stage, regardless of the fact that the
              // block can actually be built or not, we'll try.
              // When the item reaches the actual block, we'll
              // verify that the location is indeed clear, and
              // avoid building otherwise.
              builder.consumeEnergy(slot.getEnergyRequirement());
              useRequirements(builder, slot);

              iterator.remove();
              markLocationUsed(slot.x, slot.y, slot.z);
              postProcessing.add(slot);
              return slot;
            }
          } else {
            // Even slots that don't need to be build may need
            // post processing, see above for the argument.
            postProcessing.add(slot);
            requirementMap.remove(slot);
            iterator.remove();
          }
        }
      } catch (Throwable t) {
        // Defensive code against errors in implementers
        BCReborn.commonLogger().error("Blueprint deploy error", t);
        iterator.remove();
        requirementMap.remove(slot);
      }
    }

    return null;
  }

  // TODO: Remove recomputeNeededItems() and replace with something more efficient
  @org.jetbrains.annotations.Nullable
  private BuildingSlot internalGetNextEntity(Level world, AbstractBuilderBlockEntity builder) {
    Iterator<BuildingSlotEntity> it = entityList.iterator();

    while (it.hasNext()) {
      BuildingSlotEntity slot = it.next();

      if (slot.isAlreadyBuilt(context)) {
        it.remove();
        recomputeNeededItems();
      } else {
        if (checkRequirements(builder, slot.schematic)) {
          builder.consumeEnergy(slot.getEnergyRequirement());
          useRequirements(builder, slot);

          it.remove();
          recomputeNeededItems();
          postProcessing.add(slot);
          builtEntities.add(slot.sequenceNumber);
          return slot;
        }
      }
    }

    return null;
  }

  public boolean checkRequirements(AbstractBuilderBlockEntity builder, Schematic slot) {
    LinkedList<ItemStack> tmpReq = new LinkedList<>();

    try {
      LinkedList<ItemStack> req = new LinkedList<>();

      slot.getRequirementsForPlacement(context, req);
      if (slot instanceof SchematicBlock block) block.getContentRequirements(context, req);

      for (ItemStack stk : req) {
        if (stk != null) {
          tmpReq.add(stk.copy());
        }
      }
    } catch (Throwable t) {
      // Defensive code against errors in implementers
      BCReborn.commonLogger().error("Blueprint deploy error", t);
    }

    LinkedList<ItemStack> stacksUsed = new LinkedList<>();

    if (com.peco2282.bcreborn.common.utils.Utils.server(context.world()).getWorldData().getGameType() == GameType.CREATIVE) {
      stacksUsed.addAll(tmpReq);

      return !(builder.energyAvailable() < slot.getEnergyRequirement(stacksUsed));
    }

    Container invCopy = new InventoryCopy(builder);

    for (ItemStack reqStk : tmpReq) {
      // Original: a fluid is paid with a bucket's worth from the builder's tanks, or with a full container.
      Fluid fluid = requiredFluid(reqStk);
      if (fluid != null && builder.drainBuild(new FluidStack(fluid, FluidType.BUCKET_VOLUME), false)) {
        continue;
      }

      for (IInvSlot slotInv : InventoryIterator.getIterable(invCopy, Direction.UP)) {
        if (!builder.isBuildingMaterialSlot(slotInv.getIndex())) {
          continue;
        }

        ItemStack invStk = slotInv.getStackInSlot();
        if (invStk.isEmpty()) {
          continue;
        }

        if (slot.isItemMatchingRequirement(invStk, reqStk) || holdsBucketOf(invStk, fluid)) {
          try {
            stacksUsed.add(slot.useItem(context, reqStk, slotInv));
          } catch (Throwable t) {
            // Defensive code against errors in implementers
            BCReborn.commonLogger().error("Blueprint deploy error", t);
          }

          if (reqStk.getCount() == 0) {
            break;
          }
        }
      }

      if (reqStk.getCount() != 0) {
        return false;
      }
    }

    return builder.energyAvailable() >= slot.getEnergyRequirement(stacksUsed);
  }

  @Override
  public void useRequirements(Container inv, BuildingSlot slot) {
    if (slot instanceof BuildingSlotBlock && ((BuildingSlotBlock) slot).mode == Mode.ClearIfInvalid) {
      return;
    }

    LinkedList<ItemStack> tmpReq = new LinkedList<>();

    try {
      for (ItemStack stk : slot.getRequirements(context)) {
        if (stk != null) {
          tmpReq.add(stk.copy());
        }
      }
    } catch (Throwable t) {
      // Defensive code against errors in implementers
      BCReborn.commonLogger().error("Blueprint deploy error", t);

    }

    if (com.peco2282.bcreborn.common.utils.Utils.server(context.world()).getWorldData().getGameType() == GameType.CREATIVE) {
      for (ItemStack s : tmpReq) {
        slot.addStackConsumed(s);
      }

      return;
    }

    ListIterator<ItemStack> itr = tmpReq.listIterator();

    while (itr.hasNext()) {
      ItemStack reqStk = itr.next();
      boolean smallStack = reqStk.getCount() == 1;
      ItemStack usedStack = reqStk;

      Fluid fluid = requiredFluid(reqStk);
      if (fluid != null && inv instanceof AbstractBuilderBlockEntity builderTile
        && builderTile.drainBuild(new FluidStack(fluid, FluidType.BUCKET_VOLUME), true)) {
        slot.addStackConsumed(reqStk.copy());
        continue;
      }

      for (IInvSlot slotInv : InventoryIterator.getIterable(inv, Direction.UP)) {
        if (inv instanceof AbstractBuilderBlockEntity &&
          !((AbstractBuilderBlockEntity) inv).isBuildingMaterialSlot(slotInv.getIndex())) {
          continue;
        }

        ItemStack invStk = slotInv.getStackInSlot();

        if (invStk.isEmpty()) {
          continue;
        }

        if (holdsBucketOf(invStk, fluid) || slot.getSchematic().isItemMatchingRequirement(invStk, reqStk)) {
          try {
            usedStack = slot.getSchematic().useItem(context, reqStk, slotInv);
            slot.addStackConsumed(usedStack);
          } catch (Throwable t) {
            // Defensive code against errors in implementers
            BCReborn.commonLogger().error("Blueprint deploy error", t);
          }

          if (reqStk.getCount() == 0) {
            break;
          }
        }
      }

      if (reqStk.getCount() != 0) {
        return;
      }

      if (smallStack) {
        itr.set(usedStack); // set to the actual item used.
      }
    }
  }

  /** The fluid a requirement stands for: a filled bucket (the requirement of a fluid source block). */
  @Nullable
  private static Fluid requiredFluid(ItemStack requirement) {
    if (requirement.getItem() instanceof net.minecraft.world.item.BucketItem bucket
      && bucket.getFluid() != net.minecraft.world.level.material.Fluids.EMPTY) {
      return bucket.getFluid();
    }
    return null;
  }

  /** Original {@code compatibleContainer}: a container that holds at least a bucket of the fluid. */
  private static boolean holdsBucketOf(ItemStack stack, @Nullable Fluid fluid) {
    if (fluid == null) return false;
    return net.minecraftforge.fluids.FluidUtil.getFluidContained(stack.copyWithCount(1))
      .map(contained -> contained.getFluid().isSame(fluid) && contained.getAmount() >= FluidType.BUCKET_VOLUME).orElse(false);
  }

  public List<RequirementItemStack> getNeededItems() {
    return neededItems;
  }

  protected void onRemoveBuildingSlotBlock(BuildingSlotBlock slot) {
    buildStageOccurences[slot.buildStage]--;
    LinkedList<ItemStack> stacks = new LinkedList<>();

    try {
      stacks = slot.getRequirements(context);
    } catch (Throwable t) {
      // Defensive code against errors in implementers
      BCReborn.commonLogger().error("Blueprint deploy error", t);
    }

    HashMap<StackKey, Integer> computeStacks = new HashMap<>();

    for (ItemStack stack : stacks) {
      if (stack == null || stack.isEmpty() || stack.getCount() == 0) {
        continue;
      }

      StackKey key = new StackKey(stack);

      if (!computeStacks.containsKey(key)) {
        computeStacks.put(key, stack.getCount());
      } else {
        Integer num = computeStacks.get(key);
        num += stack.getCount();
        computeStacks.put(key, num);
      }
    }

    for (RequirementItemStack ris : neededItems) {
      StackKey stackKey = new StackKey(ris.stack);
      if (computeStacks.containsKey(stackKey)) {
        Integer num = computeStacks.get(stackKey);
        if (ris.size <= num) {
          recomputeNeededItems();
          return;
        } else {
          neededItems.set(neededItems.indexOf(ris), new RequirementItemStack(ris.stack, ris.size - num));
        }
      }
    }

    sortNeededItems();
  }

  private void sortNeededItems() {
    neededItems.sort((o1, o2) -> {
      if (o1.size != o2.size) {
        return o1.size < o2.size ? 1 : -1;
      } else {
        ItemStack os1 = o1.stack;
        ItemStack os2 = o2.stack;
        if (Item.getId(os1.getItem()) > Item.getId(os2.getItem())) {
          return -1;
        } else if (Item.getId(os1.getItem()) < Item.getId(os2.getItem())) {
          return 1;
        } else return Integer.compare(os2.getDamageValue(), os1.getDamageValue());
      }
    });
  }

  private void recomputeNeededItems() {
    neededItems.clear();

    HashMap<StackKey, Integer> computeStacks = new HashMap<>();

    for (List<BuildingSlotBlock> lb : buildList.values()) {
      for (BuildingSlotBlock slot : lb) {
        if (slot == null) {
          continue;
        }

        LinkedList<ItemStack> stacks = new LinkedList<>();

        try {
          stacks = slot.getRequirements(context);
        } catch (Throwable t) {
          // Defensive code against errors in implementers
          BCReborn.commonLogger().error("Blueprint deploy error", t);
        }

        for (ItemStack stack : stacks) {
          if (stack == null || stack.isEmpty() || stack.getCount() == 0) {
            continue;
          }

          StackKey key = new StackKey(stack);

          if (!computeStacks.containsKey(key)) {
            computeStacks.put(key, stack.getCount());
          } else {
            Integer num = computeStacks.get(key);
            num += stack.getCount();

            computeStacks.put(key, num);
          }
        }
      }
    }

    for (BuildingSlotEntity slot : entityList) {
      LinkedList<ItemStack> stacks = new LinkedList<>();

      try {
        stacks = slot.getRequirements(context);
      } catch (Throwable t) {
        // Defensive code against errors in implementers
        BCReborn.commonLogger().error("Blueprint deploy error", t);
      }

      for (ItemStack stack : stacks) {
        if (stack == null || stack.isEmpty() || stack.getCount() == 0) {
          continue;
        }

        StackKey key = new StackKey(stack);

        if (!computeStacks.containsKey(key)) {
          computeStacks.put(key, stack.getCount());
        } else {
          Integer num = computeStacks.get(key);
          num += stack.getCount();

          computeStacks.put(key, num);
        }

      }
    }

    for (Entry<StackKey, Integer> e : computeStacks.entrySet()) {
      neededItems.add(new RequirementItemStack(e.getKey().stack().copy(), e.getValue()));
    }

    sortNeededItems();
  }

  @Override
  public void postProcessing(Level world) {
    for (BuildingSlot s : postProcessing) {
      try {
        s.postProcessing(context);
      } catch (Throwable t) {
        // Defensive code against errors in implementers
        BCReborn.commonLogger().error("Blueprint deploy error", t);
      }
    }
  }

  @Override
  public void saveBuildStateToNBT(CompoundTag nbt, IBuildingItemsProvider builder) {
    super.saveBuildStateToNBT(nbt, builder);

    int[] entitiesBuiltArr = new int[builtEntities.size()];

    int id = 0;

    for (Integer i : builtEntities) {
      entitiesBuiltArr[id] = i;
      id++;
    }

    nbt.putIntArray("builtEntities", entitiesBuiltArr);

    ListTag paid = new ListTag();
    paidSlots.forEach((pos, stacks) -> {
      CompoundTag slot = new CompoundTag();
      slot.putLong("pos", pos.asLong());
      ListTag items = new ListTag();
      for (ItemStack stack : stacks) items.add(stack.save(new CompoundTag()));
      slot.put("items", items);
      paid.add(slot);
    });
    if (!paid.isEmpty()) nbt.put("paidSlots", paid);
  }

  @Override
  public void loadBuildStateToNBT(CompoundTag nbt, IBuildingItemsProvider builder) {
    super.loadBuildStateToNBT(nbt, builder);

    int[] entitiesBuiltArr = nbt.getIntArray("builtEntities");

    for (int i : entitiesBuiltArr) {
      builtEntities.add(i);
    }

    ListTag paid = nbt.getList("paidSlots", Tag.TAG_COMPOUND);
    for (int i = 0; i < paid.size(); i++) {
      LinkedList<ItemStack> stacks = new LinkedList<>();
      for (Tag item : paid.getCompound(i).getList("items", Tag.TAG_COMPOUND)) stacks.add(ItemStack.of((CompoundTag) item));
      paidSlots.put(BlockPos.of(paid.getCompound(i).getLong("pos")), stacks);
    }
  }
}
