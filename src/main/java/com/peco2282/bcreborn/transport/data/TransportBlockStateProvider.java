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
package com.peco2282.bcreborn.transport.data;

import com.peco2282.bcreborn.BCRebornTransport;
import com.peco2282.bcreborn.transport.TransportBlocks;
import com.peco2282.bcreborn.transport.block.PipeBlock;
import com.peco2282.bcreborn.transport.pipe.PipeGlassColor;
import com.peco2282.bcreborn.transport.pipe.PipeMaterial;
import com.peco2282.bcreborn.transport.pipe.PipeType;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.model.generators.BlockModelBuilder;
import net.minecraftforge.client.model.generators.BlockStateProvider;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.MultiPartBlockStateBuilder;
import net.minecraftforge.common.data.ExistingFileHelper;
import net.minecraftforge.registries.RegistryObject;

import java.util.Set;

public class TransportBlockStateProvider extends BlockStateProvider {
  private static final Set<PipeMaterial> WOOD_FAMILY = Set.of(
    PipeMaterial.WOOD, PipeMaterial.EMERALD, PipeMaterial.EMZULI
  );

  public TransportBlockStateProvider(PackOutput output, ExistingFileHelper exFileHelper) {
    super(output, BCRebornTransport.MODID, exFileHelper);
  }

  @Override
  protected void registerStatesAndModels() {
    TransportBlocks.pipesForEach((type, material, block) -> generatePipeBlockState(material, type, block));
    simpleBlockWithItem(TransportBlocks.FILTERED_BUFFER.get(), models().cubeAll("filtered_buffer", modLoc("block/filtered_buffer_block/default")));
    itemModels().getBuilder("facade")
      .parent(new net.minecraftforge.client.model.generators.ModelFile.UncheckedModelFile(mcLoc("builtin/entity")))
      // Turned like a block; in the inventory moved to the middle, as the original FacadeItemRenderer does.
      .transforms()
      .transform(ItemDisplayContext.GUI).rotation(30, 225, 0).translation(3.1F, 1.4F, 0).scale(0.6875F).end()
      .transform(ItemDisplayContext.GROUND).translation(0, 3, 0).scale(0.25F).end()
      .transform(ItemDisplayContext.FIXED).scale(0.5F).end()
      .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0).translation(0, 2.5F, 0).scale(0.375F).end()
      .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 45, 0).scale(0.4F).end()
      .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 225, 0).scale(0.4F).end()
      .end();
  }

  private void generatePipeBlockState(PipeMaterial material, PipeType type, RegistryObject<PipeBlock> block) {
    String baseName = material.getSerializedName();
    String typeName = type.getSerializedName();

    ResourceLocation centerTex = getPipeTexture(material, type, "center");

    // センターモデルの作成
    BlockModelBuilder centerModel = models().withExistingParent("block/pipe/" + baseName + "_" + typeName + "_center", "block/block")
      .texture("particle", centerTex)
      .element()
      .from(4, 4, 4)
      .to(12, 12, 12)
      .face(Direction.NORTH).texture("#texture").uvs(4, 4, 12, 12).end()
      .face(Direction.SOUTH).texture("#texture").uvs(4, 4, 12, 12).end()
      .face(Direction.EAST).texture("#texture").uvs(4, 4, 12, 12).end()
      .face(Direction.WEST).texture("#texture").uvs(4, 4, 12, 12).end()
      .face(Direction.UP).texture("#texture").uvs(4, 4, 12, 12).end()
      .face(Direction.DOWN).texture("#texture").uvs(4, 4, 12, 12).end()
      .end()
      .renderType("cutout")
      .texture("texture", centerTex);

    MultiPartBlockStateBuilder builder = getMultipartBuilder(block.get());

    // waterloggedプロパティの全バリエーションに対応するための空のパーツ
    // 色付きパイプのオーバーレイ（必要に応じて実装）
    // 現時点では基本色のみ対応
    builder.part().modelFile(centerModel).addModel();

    // Connection arms. The side kept in EXTRACTION_SIDE (appearance only) changes the arm's texture:
    // - Iron item/fluid pipes and the Daizuli pipe mirror their output side into it. As in the original
    //   PipeItemsIron / PipeItemsDaizuli.getIconIndex(), the output arm uses the standard texture and every other
    //   arm the material's solid texture.
    // - Wooden-family item/fluid pipes (Wood, Emerald, Emzuli) keep their extraction side there. As in the original
    //   PipeItemsWood / PipeFluidsWood.getIconIndex(), the extraction arm uses the solid texture and every other arm
    //   the standard one.
    boolean ironOutputSkin = (material == PipeMaterial.IRON && type != PipeType.ENERGY) || material == PipeMaterial.DAIZULI;
    boolean woodExtractSkin = WOOD_FAMILY.contains(material) && (type == PipeType.ITEM || type == PipeType.FLUID);
    ResourceLocation solidArmTex = solidTexture(material);
    for (Direction side : Direction.values()) {
      ResourceLocation sideTex = getPipeTexture(material, type, side.getName());
      BlockModelBuilder sideModel = buildArmModel("block/pipe/" + baseName + "_" + typeName + "_" + side.getName(), side, sideTex);

      if (!ironOutputSkin && !woodExtractSkin) {
        builder.part()
          .modelFile(sideModel)
          .addModel()
          .condition(PipeBlock.PROPERTY_MAP.get(side), true);
        continue;
      }

      int sideValue = side.get3DDataValue();
      BlockModelBuilder solidModel = buildArmModel("block/pipe/" + baseName + "_" + typeName + "_" + side.getName() + "_solid",
        side, solidArmTex);
      // Iron: the standard arm on the marked side. Wood: the solid arm on the marked side.
      BlockModelBuilder markedModel = ironOutputSkin ? sideModel : solidModel;
      BlockModelBuilder otherModel = ironOutputSkin ? solidModel : sideModel;
      builder.part()
        .modelFile(markedModel)
        .addModel()
        .condition(PipeBlock.PROPERTY_MAP.get(side), true)
        .condition(PipeBlock.EXTRACTION_SIDE, sideValue);
      builder.part()
        .modelFile(otherModel)
        .addModel()
        .condition(PipeBlock.PROPERTY_MAP.get(side), true)
        .condition(PipeBlock.EXTRACTION_SIDE, otherSideValues(sideValue));
    }

    // アイテムモデルの作成
    // Original PipeItemRenderer: the item is a whole length of pipe; a stained one shows its glass inside.
    String itemName = com.peco2282.bcreborn.common.utils.RegistryKeys.of(block).getPath();
    boolean ownItemTexture = material == PipeMaterial.DIAMOND && type != PipeType.ENERGY;
    ResourceLocation itemTex = ownItemTexture
      ? modLoc(type == PipeType.FLUID ? "block/pipes/pipe_fluids_diamond_item" : "block/pipes/pipe_items_diamond_item") : centerTex;
    ItemModelBuilder stained = itemModels().withExistingParent("item/stained/" + itemName, "block/block")
      .renderType("translucent").texture("texture", itemTex).texture("glass", modLoc("block/pipes/pipe_stained_overlay"));
    pipeLength(stained, "#glass", 1 / 256.0F, 0);
    pipeLength(stained, "#texture", 0, -1);
    ItemModelBuilder item = itemModels().withExistingParent(itemName, "block/block")
      .renderType("cutout").texture("texture", itemTex);
    pipeLength(item, "#texture", 0, -1);
    item.override().predicate(PipeGlassColor.STAINED_PROPERTY, 1).model(stained).end();
  }

  /** A pipe from the bottom to the top of the block, {@code inset} pixels smaller on every side. */
  private static void pipeLength(ItemModelBuilder model, String texture, float inset, int tintIndex) {
    model.element()
      .from(4 + inset, inset, 4 + inset)
      .to(12 - inset, 16 - inset, 12 - inset)
      .allFaces((face, builder) -> {
        builder.texture(texture).tintindex(tintIndex);
        if (face.getAxis() == Direction.Axis.Y) builder.uvs(4, 4, 12, 12);
        else builder.uvs(4, 0, 12, 16);
      })
      .end();
  }

  /** The material's solid texture (original PipeAll*_Solid), used for the marked or unmarked arms. */
  private ResourceLocation solidTexture(PipeMaterial material) {
    return modLoc(switch (material) {
      case WOOD -> "block/pipes/pipe_all_wood_solid";
      case EMERALD -> "block/pipes/pipe_all_emerald_solid";
      case EMZULI -> "block/pipes/pipe_all_emzuli_solid";
      case DAIZULI -> "block/pipes/pipe_all_daizuli_solid";
      default -> "block/pipes/pipe_all_iron_solid";
    });
  }

  private ResourceLocation getPipeTexture(PipeMaterial material, PipeType type, String side) {
    String materialName = material.getSerializedName();
    String resPath = resolveTexturePath(material, type, side, materialName);
    return modLoc(resPath);
  }

  private String resolveTexturePath(PipeMaterial material, PipeType type, String side, String materialName) {
    // ENERGYパイプのテクスチャ解決
    if (type == PipeType.ENERGY) {
      return resolveEnergyTexture(material, materialName);
    }

    if (type == PipeType.STRUCTURE) {
      return "block/pipes/pipe_structure_cobblestone";
    }

    // FLUIDパイプのテクスチャ解決
    if (type == PipeType.FLUID) {
      return resolveFluidTexture(material, materialName);
    }

    // ITEMパイプのテクスチャ解決
    return resolveItemTexture(material, side, materialName);
  }

  private String resolveEnergyTexture(PipeMaterial material, String materialName) {
    return switch (material) {
      case WOOD -> "block/pipes/pipe_power_wood_standard";
      case IRON -> "block/pipes/pipe_power_iron_m128"; // original item icon; placed pipes follow their limit
      case EMERALD -> "block/pipes/pipe_power_emerald_standard";
      case QUARTZ -> "block/pipes/pipe_power_quartz";
      case SANDSTONE -> "block/pipes/pipe_power_sandstone";
      case GOLD -> "block/pipes/pipe_power_gold";
      case DIAMOND -> "block/pipes/pipe_power_diamond";
      case COBBLESTONE -> "block/pipes/pipe_power_cobblestone";
      default -> "block/pipes/pipe_power_stone";
    };
  }

  private String resolveFluidTexture(PipeMaterial material, String materialName) {
    return switch (material) {
      case WOOD -> "block/pipes/pipe_fluids_wood_standard";
      case IRON -> "block/pipes/pipe_fluids_iron_standard";
      case EMERALD -> "block/pipes/pipe_fluids_emerald_standard";
      case COBBLESTONE -> "block/pipes/pipe_fluids_cobblestone";
      case STONE -> "block/pipes/pipe_fluids_stone";
      case GOLD -> "block/pipes/pipe_fluids_gold";
      case CLAY -> "block/pipes/pipe_fluids_clay";
      case QUARTZ -> "block/pipes/pipe_fluids_quartz";
      case SANDSTONE -> "block/pipes/pipe_fluids_sandstone";
      case OBSIDIAN -> "block/pipes/pipe_fluids_void";
      case DIAMOND -> "block/pipes/pipe_fluids_diamond_center";
      // VOID, LAPIS, DAIZULI, STRIPES, EMZULI はfluidテクスチャなし → voidにフォールバック
      default -> "block/pipes/pipe_fluids_void";
    };
  }

  private String resolveItemTexture(PipeMaterial material, String side, String materialName) {
    return switch (material) {
      case WOOD -> "block/pipes/pipe_items_wood_standard";
      case IRON -> "block/pipes/pipe_items_iron_standard";
      case EMERALD -> "block/pipes/pipe_items_emerald_standard";
      case EMZULI -> "block/pipes/pipe_items_emzuli_standard";
      case COBBLESTONE -> "block/pipes/pipe_items_cobblestone";
      case STONE -> "block/pipes/pipe_items_stone";
      case GOLD -> "block/pipes/pipe_items_gold";
      case CLAY -> "block/pipes/pipe_items_clay";
      case QUARTZ -> "block/pipes/pipe_items_quartz";
      case SANDSTONE -> "block/pipes/pipe_items_sandstone";
      case OBSIDIAN -> "block/pipes/pipe_items_obsidian";
      case VOID -> "block/pipes/pipe_items_void";
      case STRIPES -> "block/pipes/pipe_stripes";
      // DIAMONDはサイド別テクスチャあり
      case DIAMOND -> "block/pipes/pipe_items_diamond_" + side;
      // LAPISはカラーバリアントのみ → blueをデフォルトとして使用
      case LAPIS -> "block/pipes/pipe_items_lapis_blue";
      // Daizuli only has colour variants; the default colour is black (original EnumColor.BLACK).
      case DAIZULI -> "block/pipes/pipe_items_daizuli_black";
    };
  }

  private BlockModelBuilder buildArmModel(String name, Direction side, ResourceLocation texture) {
    float[] from = getSideFrom(side);
    float[] to = getSideTo(side);
    BlockModelBuilder model = models().withExistingParent(name, "block/block")
      .texture("particle", texture)
      .texture("texture", texture)
      .renderType("cutout");

    var element = model.element()
      .from(from[0], from[1], from[2])
      .to(to[0], to[1], to[2]);
    for (Direction dir : Direction.values()) {
      float[] uv = getSideUV(side, dir);
      element.face(dir).texture("#texture").uvs(uv[0], uv[1], uv[2], uv[3]).end();
    }
    element.end();
    return model;
  }

  /** Every EXTRACTION_SIDE value (0..6, including NONE) except {@code sideValue}. */
  private static Integer[] otherSideValues(int sideValue) {
    Integer[] values = new Integer[PipeBlock.EXTRACTION_SIDE_NONE];
    int i = 0;
    for (int v = 0; v <= PipeBlock.EXTRACTION_SIDE_NONE; v++) {
      if (v != sideValue) values[i++] = v;
    }
    return values;
  }

  private float[] getSideFrom(Direction side) {
    return switch (side) {
      case NORTH -> new float[]{4, 4, 0};
      case SOUTH -> new float[]{4, 4, 12};
      case WEST -> new float[]{0, 4, 4};
      case EAST -> new float[]{12, 4, 4};
      case DOWN -> new float[]{4, 0, 4};
      case UP -> new float[]{4, 12, 4};
    };
  }

  private float[] getSideTo(Direction side) {
    return switch (side) {
      case NORTH -> new float[]{12, 12, 4};
      case SOUTH -> new float[]{12, 12, 16};
      case WEST -> new float[]{4, 12, 12};
      case EAST -> new float[]{16, 12, 12};
      case DOWN -> new float[]{12, 4, 12};
      case UP -> new float[]{12, 16, 12};
    };
  }

  /**
   * サイドモデルの各面のUV座標を返す。
   * パイプの断面は常に4〜12px、長さ方向は0〜4px（near側）または12〜16px（far側）。
   */
  private float[] getSideUV(Direction pipeDir, Direction face) {
    // 断面の範囲（常に4〜12）
    // 長さ方向の範囲（near=0〜4, far=12〜16）
    return switch (pipeDir) {
      case NORTH -> switch (face) {
        case NORTH -> new float[]{4, 4, 12, 12}; // 先端面
        case SOUTH -> new float[]{4, 4, 12, 12}; // 根元面（センターと接する）
        case WEST, EAST -> new float[]{0, 4, 4, 12};
        case UP, DOWN -> new float[]{4, 0, 12, 4};
      };
      case SOUTH -> switch (face) {
        case SOUTH, NORTH -> new float[]{4, 4, 12, 12};
        case WEST, EAST -> new float[]{12, 4, 16, 12};
        case UP, DOWN -> new float[]{4, 12, 12, 16};
      };
      case WEST -> switch (face) {
        case WEST, EAST -> new float[]{4, 4, 12, 12};
        case NORTH, DOWN, UP, SOUTH -> new float[]{0, 4, 4, 12};
      };
      case EAST -> switch (face) {
        case EAST, WEST -> new float[]{4, 4, 12, 12};
        case NORTH, DOWN, UP, SOUTH -> new float[]{12, 4, 16, 12};
      };
      case DOWN -> switch (face) {
        case DOWN, UP -> new float[]{4, 4, 12, 12};
        case NORTH, EAST, WEST, SOUTH -> new float[]{4, 0, 12, 4};
      };
      case UP -> switch (face) {
        case UP, DOWN -> new float[]{4, 4, 12, 12};
        case NORTH, EAST, WEST, SOUTH -> new float[]{4, 12, 12, 16};
      };
    };
  }

  private Direction getUp(Direction side) {
    return side.getAxis().isHorizontal() ? Direction.UP : Direction.NORTH;
  }

  private Direction getDown(Direction side) {
    return side.getAxis().isHorizontal() ? Direction.DOWN : Direction.SOUTH;
  }
}
