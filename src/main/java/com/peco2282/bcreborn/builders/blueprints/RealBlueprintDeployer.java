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
package com.peco2282.bcreborn.builders.blueprints;


import com.peco2282.bcreborn.api.blueprints.BlueprintDeployer;
import com.peco2282.bcreborn.api.blueprints.Translation;
import com.peco2282.bcreborn.common.blueprint.*;
import net.minecraft.core.Direction;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.Level;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;

public class RealBlueprintDeployer extends BlueprintDeployer {

  @Override
  public void deployBlueprint(Level world, int x, int y, int z,
                              Direction dir, File file) {

    // Blueprint files are compressed; LibraryDatabase logs a file it cannot read and gives an empty tag.
    var nbt = LibraryDatabase.load(file);
    if (nbt.isEmpty()) return;
    deployBlueprint(world, x, y, z, dir, (Blueprint) BlueprintBase.loadBluePrint(nbt));
  }

  @Override
  public void deployBlueprintFromFileStream(Level world, int x, int y, int z,
                                            Direction dir, byte[] data) {

    try {
      deployBlueprint(world, x, y, z, dir, (Blueprint) BlueprintBase.loadBluePrint(NbtIo.readCompressed(new ByteArrayInputStream(data))));
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  private void deployBlueprint(Level world, int x, int y, int z, Direction dir, Blueprint bpt) {
    bpt.id = new LibraryId();
    bpt.id.extension = "bpt";

    BptContext context = bpt.getContext(world, bpt.getBoxForPos(x, y, z));

    if (bpt.rotate) {
      // Facing east needs no turn.
      if (dir == Direction.SOUTH) {
        bpt.rotateLeft(context);
      } else if (dir == Direction.WEST) {
        bpt.rotateLeft(context);
        bpt.rotateLeft(context);
      } else if (dir == Direction.NORTH) {
        bpt.rotateLeft(context);
        bpt.rotateLeft(context);
        bpt.rotateLeft(context);
      }
    }

    Translation transform = new Translation();

    transform.x = x - bpt.anchorX;
    transform.y = y - bpt.anchorY;
    transform.z = z - bpt.anchorZ;

    bpt.translateToWorld(transform);

    new BptBuilderBlueprint(bpt, world, x, y, z).deploy();
  }
}

