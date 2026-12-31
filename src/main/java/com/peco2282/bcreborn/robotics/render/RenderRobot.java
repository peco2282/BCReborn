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
package com.peco2282.bcreborn.robotics.render;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.peco2282.bcreborn.BCRebornRobotics;
import com.peco2282.bcreborn.api.robots.IRobotOverlayItem;
import com.peco2282.bcreborn.common.LaserData;
import com.peco2282.bcreborn.common.LaserKind;
import com.peco2282.bcreborn.core.block.render.LaserRenderer;
import com.peco2282.bcreborn.robotics.entity.RobotEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.SkullModelBase;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ForgeHooksClient;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public class RenderRobot extends EntityRenderer<RobotEntity> {
  public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(BCRebornRobotics.location("robot"), "main");
  private static final ResourceLocation OVERLAY_RED = BCRebornRobotics.location("textures/entity/overlay_side.png");
  private static final ResourceLocation OVERLAY_CYAN = BCRebornRobotics.location("textures/entity/overlay_bottom.png");
  private final ModelPart box;
  private final ModelPart helmetBox;
  private final HumanoidModel<RobotEntity> armorModel;
  private final Map<SkullBlock.Type, SkullModelBase> skulls;
  private final ItemRenderer itemRenderer;

  public RenderRobot(EntityRendererProvider.Context context) {
    super(context);
    this.itemRenderer = context.getItemRenderer();

    ModelPart root = context.bakeLayer(RobotModelLayers.ROBOT);
    this.box = root.getChild("box");
    this.helmetBox = root.getChild("helmetBox");
    this.armorModel = new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
    this.skulls = SkullBlockRenderer.createSkullRenderers(context.getModelSet());
  }

  public static LayerDefinition createLayer() {
    MeshDefinition mesh = new MeshDefinition();
    PartDefinition root = mesh.getRoot();
    root.addOrReplaceChild("box", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -4F, -4F, 8, 8, 8), PartPose.ZERO);
    root.addOrReplaceChild("helmetBox", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -8F, -4F, 8, 8, 8), PartPose.ZERO);
    return LayerDefinition.create(mesh, 64, 32);
  }

  @Override
  public void render(RobotEntity robot, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
    renderLaser(robot, partialTicks, poseStack, bufferSource, packedLight);
    poseStack.pushPose();

    float robotYaw = Mth.rotLerp(partialTicks, robot.yRotO, robot.getYRot());
    poseStack.mulPose(Axis.YP.rotationDegrees(-robotYaw));

    // Items in slots
    for (int i = 0; i < 4; i++) {
      ItemStack stack = robot.getItem(i);
      if (!stack.isEmpty()) {
        poseStack.pushPose();
        float tx = (i == 1 || i == 2) ? 0.125F : -0.125F;
        float tz = (i == 2 || i == 3) ? 0.125F : -0.125F;
        poseStack.translate(tx, 0, tz);
        doRenderItem(stack, poseStack, bufferSource, packedLight);
        poseStack.popPose();
      }
    }

    // Item in use
    ItemStack itemInUse = robot.itemInUse;
    if (itemInUse != null && !itemInUse.isEmpty()) {
      poseStack.pushPose();
      poseStack.mulPose(Axis.ZP.rotationDegrees(robot.itemAngle2));
      if (robot.itemActive) {
        // Original: one degree every 10 ms, from 0 to 45.
        float stage = (robot.tickCount + partialTicks) * 5F % 45F;
        poseStack.mulPose(Axis.ZP.rotationDegrees(stage));
      }
      poseStack.translate(-0.4F, 0, 0);
      poseStack.mulPose(Axis.YP.rotationDegrees(-45F + 180F));
      poseStack.scale(0.8F, 0.8F, 0.8F);

      itemRenderer.renderStatic(itemInUse, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, robot.level(), robot.getId());
      poseStack.popPose();
    }

    // Robot body
    ResourceLocation texture = robot.getTexture();
    if (texture == null) {
      texture = BCRebornRobotics.location("textures/entity/robot_base.png");
    }
    poseStack.pushPose();
    float storagePercent = (float) robot.getBattery().getEnergyStored() / (float) robot.getBattery().getMaxEnergyStored();
    if (robot.hurtTime > 0) {
      poseStack.mulPose(Axis.ZP.rotationDegrees(robot.hurtTime * 0.01f));
    }

    VertexConsumer bodyConsumer = bufferSource.getBuffer(RenderType.entityCutout(texture));
    float tint = robot.hurtTime > 0 ? 0.6F : 1.0F;
    box.render(poseStack, bodyConsumer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, tint, tint, 1.0F);

    // Original RenderRobot.doRenderRobot(isAsleep = robot.isActive()): the lights only while the robot is awake.
    if (!robot.isActive()) {
      renderLights(box, storagePercent, poseStack, bufferSource);
    }
    poseStack.popPose();

    // Wearables
    for (ItemStack wearable : robot.getWearables()) {
      doRenderWearable(robot, wearable, poseStack, bufferSource, packedLight);
    }

    poseStack.popPose();
    super.render(robot, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
  }

  /** Original {@code doRenderRobot()}: the glowing sides, as bright as the battery is full, and the glowing bottom. */
  static void renderLights(ModelPart box, float storagePercent, PoseStack poseStack, MultiBufferSource bufferSource) {
    box.render(poseStack, bufferSource.getBuffer(RenderType.entityTranslucent(OVERLAY_RED)), LightTexture.FULL_BRIGHT,
      OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, storagePercent);
    box.render(poseStack, bufferSource.getBuffer(RenderType.entityCutout(OVERLAY_CYAN)), LightTexture.FULL_BRIGHT,
      OverlayTexture.NO_OVERLAY);
  }

  /** The laser runs from the robot to a point of the world, so it does not turn with the robot. */
  private static void renderLaser(RobotEntity robot, float partialTicks, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
    if (!robot.laser.isVisible) return;
    Vec3 origin = robot.getPosition(partialTicks);
    LaserData laser = new LaserData(
      new Vec3(robot.laser.tail.x, robot.laser.tail.y, robot.laser.tail.z).subtract(origin), Vec3.ZERO, LaserKind.Yellow);
    laser.isVisible = true;
    laser.isGlowing = robot.laser.isGlowing;
    laser.update();
    LaserRenderer.renderLaser(poseStack, bufferSource, laser, packedLight);
  }

  private void doRenderItem(ItemStack stack, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
    poseStack.pushPose();
    poseStack.translate(0, 0.28F, 0);
    poseStack.scale(0.5f, 0.5f, 0.5f);
    itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, null, 0);
    poseStack.popPose();
  }

  private void doRenderWearable(RobotEntity entity, ItemStack wearable, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
    Item item = wearable.getItem();
    if (item instanceof IRobotOverlayItem) {
      // IRobotOverlayItem still uses TextureManager, this is a limitation of not updating API
      ((IRobotOverlayItem) item).renderRobotOverlay(wearable, Minecraft.getInstance().getTextureManager());
    } else if (item instanceof ArmorItem armorItem && armorItem.getEquipmentSlot() == EquipmentSlot.HEAD) {
      ResourceLocation material = ResourceLocation.parse(armorItem.getMaterial().getName());
      String texture = material.getNamespace() + ":textures/models/armor/" + material.getPath() + "_layer_1";
      poseStack.pushPose();
      poseStack.scale(1.0125F, 1.0125F, 1.0125F);
      poseStack.translate(0.0f, -0.25f, 0.0f);
      poseStack.mulPose(Axis.ZP.rotationDegrees(180F));

      int color = item instanceof DyeableLeatherItem dyeable ? dyeable.getColor(wearable) : 0xFFFFFF;
      renderHelmet(entity, wearable, texture + ".png", null, color, poseStack, bufferSource, packedLight);
      if (item instanceof DyeableLeatherItem) {
        renderHelmet(entity, wearable, texture + "_overlay.png", "overlay", 0xFFFFFF, poseStack, bufferSource, packedLight);
      }

      poseStack.popPose();
    } else if (item instanceof BlockItem blockItem && blockItem.getBlock() instanceof AbstractSkullBlock) {
      doRenderSkull(wearable, poseStack, bufferSource, packedLight);
    }
  }

  /** Original: the model of the item if it has one of its own, otherwise the head of the armour as a plain box. */
  @SuppressWarnings("UnstableApiUsage")
  private void renderHelmet(RobotEntity entity, ItemStack wearable, String defaultTexture, @Nullable String type, int color,
                            PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
    ResourceLocation texture = ResourceLocation.parse(
      ForgeHooksClient.getArmorTexture(entity, wearable, defaultTexture, EquipmentSlot.HEAD, type));
    VertexConsumer consumer = bufferSource.getBuffer(RenderType.armorCutoutNoCull(texture));
    float red = (color >> 16 & 255) / 255.0F;
    float green = (color >> 8 & 255) / 255.0F;
    float blue = (color & 255) / 255.0F;
    Model model = ForgeHooksClient.getArmorModel(entity, wearable, EquipmentSlot.HEAD, armorModel);
    poseStack.pushPose();
    poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
    if (model != armorModel) {
      model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, red, green, blue, 1.0F);
    } else {
      helmetBox.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, red, green, blue, 1.0F);
    }
    poseStack.popPose();
  }

  /** The hat layer of a player's skin, a box of its own in the original, is part of the game's skull model now. */
  private void doRenderSkull(ItemStack wearable, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
    SkullBlock.Type type = ((AbstractSkullBlock) ((BlockItem) wearable.getItem()).getBlock()).getType();
    SkullModelBase model = skulls.get(type);
    if (model == null) return;
    CompoundTag nbt = wearable.getTag();
    GameProfile profile = nbt != null && nbt.contains("SkullOwner", Tag.TAG_COMPOUND)
      ? NbtUtils.readGameProfile(nbt.getCompound("SkullOwner")) : null;

    poseStack.pushPose();
    poseStack.scale(1.0125F, 1.0125F, 1.0125F);
    poseStack.translate(-0.5F, -0.25F, -0.5F);
    SkullBlockRenderer.renderSkull(null, -90.0F, 0.0F, poseStack, bufferSource, packedLight, model,
      SkullBlockRenderer.getRenderType(type, profile));
    poseStack.popPose();
  }

  @Override
  public ResourceLocation getTextureLocation(RobotEntity robot) {
    // Before the board is synced the robot has no texture yet; the original then showed the plain robot.
    ResourceLocation texture = robot.getTexture();
    return texture != null ? texture : BCRebornRobotics.location("textures/entity/robot_base.png");
  }
}
