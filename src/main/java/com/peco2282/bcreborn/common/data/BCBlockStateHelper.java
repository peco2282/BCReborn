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
package com.peco2282.bcreborn.common.data;

import com.peco2282.bcreborn.common.block.MarkerBlock;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.generators.*;
import net.minecraftforge.common.data.ExistingFileHelper;

@SuppressWarnings("UnusedReturnValue")
public abstract class BCBlockStateHelper extends BlockStateProvider {
  private final ModelProvider<?> provider;

  public BCBlockStateHelper(PackOutput output, String modid, ExistingFileHelper exFileHelper) {
    super(output, modid, exFileHelper);
    this.provider = models();
  }

  protected abstract void registerStatesAndModels();

  protected ItemModelBuilder basicItem(Item item) {
    return itemModels().basicItem(item);
  }

  protected BlockModelBuilder getBlockBuilder(String name) {
    return models().getBuilder(name);
  }

  protected ItemModelBuilder getItemBuilder(String name) {
    return itemModels().getBuilder(name);
  }

  protected ModelFile.ExistingModelFile getExistingFile(ResourceLocation name) {
    return provider.getExistingFile(name);
  }

  protected ItemModelBuilder withExistingItemParent(String name, ResourceLocation parent) {
    return itemModels().withExistingParent(name, parent);
  }

  /** A marker model turned to the face it is mounted on, with a flat item. */
  protected void registerMarker(Block block, String modelName, ResourceLocation texture) {
    ModelFile model = models()
      .getBuilder(modelName)
      .texture("torch", texture)
      .texture("particle", texture)
      .renderType("cutout")
      .ao(false)

      // 芯
      .element()
      .from(7, 0, 7)
      .to(9, 10, 9)
      .shade(false)
      .face(Direction.UP)
      .uvs(7, 6, 9, 8)
      .texture("#torch")
      .end()
      .face(Direction.DOWN)
      .uvs(7, 13, 9, 15)
      .texture("#torch")
      .end()
      .end()

      // X面
      .element()
      .from(7, 0, 0)
      .to(9, 16, 16)
      .shade(false)
      .face(Direction.WEST)
      .uvs(0, 0, 16, 16)
      .texture("#torch")
      .end()
      .face(Direction.EAST)
      .uvs(0, 0, 16, 16)
      .texture("#torch")
      .end()
      .end()

      // Z面
      .element()
      .from(0, 0, 7)
      .to(16, 16, 9)
      .shade(false)
      .face(Direction.NORTH)
      .uvs(0, 0, 16, 16)
      .texture("#torch")
      .end()
      .face(Direction.SOUTH)
      .uvs(0, 0, 16, 16)
      .texture("#torch")
      .end()
      .end();

    getVariantBuilder(block)
      .forAllStates(state -> {
        Direction dir = state.getValue(MarkerBlock.FACING);

        int xRot = switch (dir) {
          case UP -> 0;
          case DOWN -> 180;
          default -> 90;
        };

        int yRot = switch (dir) {
          case EAST -> 90;
          case SOUTH -> 180;
          case WEST -> 270;
          default -> 0;
        };

        return ConfiguredModel.builder()
          .modelFile(model)
          .rotationX(xRot)
          .rotationY(yRot)
          .build();
      });

    itemModels().withExistingParent(key(block).getPath(), mcLoc("item/generated")).texture("layer0", texture);
  }

  private static ResourceLocation key(Block block) {
    return com.peco2282.bcreborn.common.utils.RegistryKeys.of(block);
  }
}
