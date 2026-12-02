package com.qwert04ek.genderstatsupgrade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GenderFeatureRenderer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final ModelPart leftBust;
    private final ModelPart rightBust;
    private final ModelPart leftOverlay;
    private final ModelPart rightOverlay;

    // Хранилище инерции пружинной физики для каждого игрока
    private static final Map<UUID, float[]> SPRING_STATE = new HashMap<>();

    public GenderFeatureRenderer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Округлый анатомический профиль (3.3 x 3.3 x 2.5)
        root.addOrReplaceChild("left_bust",
                CubeListBuilder.create().texOffs(20, 21)
                        .addBox(-3.3F, 0.0F, -2.1F, 3.3F, 3.3F, 2.5F),
                PartPose.ZERO);

        root.addOrReplaceChild("right_bust",
                CubeListBuilder.create().texOffs(24, 21)
                        .addBox(0.0F, 0.0F, -2.1F, 3.3F, 3.3F, 2.5F),
                PartPose.ZERO);

        // Внешний слой одежды (куртка/платье)
        root.addOrReplaceChild("left_overlay",
                CubeListBuilder.create().texOffs(20, 37)
                        .addBox(-3.3F, 0.0F, -2.1F, 3.3F, 3.3F, 2.5F, new CubeDeformation(0.20F)),
                PartPose.ZERO);

        root.addOrReplaceChild("right_overlay",
                CubeListBuilder.create().texOffs(24, 37)
                        .addBox(0.0F, 0.0F, -2.1F, 3.3F, 3.3F, 2.5F, new CubeDeformation(0.20F)),
                PartPose.ZERO);

        ModelPart baked = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        this.leftBust = baked.getChild("left_bust");
        this.rightBust = baked.getChild("right_bust");
        this.leftOverlay = baked.getChild("left_overlay");
        this.rightOverlay = baked.getChild("right_overlay");
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;

        ModNetworking.VisualData data = ModNetworking.CLIENT_VISUALS.get(player.getUUID());
        boolean isGirl = (data != null && data.isGirl()) || player.getTags().contains("gsu_girl");
        if (!isGirl) return;

        boolean showOnArmor = (data == null) || data.showOnArmor();
        boolean hasChestplate = !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
        if (hasChestplate && !showOnArmor) return;

        float rawSize = (data != null) ? data.bustSize() : 1.2F;
        if (rawSize <= 0.02F) return;

        float cleavage = (data != null) ? data.cleavage() : 0.35F; // 0.0 .. 1.5
        float yOffset = (data != null) ? data.yOffset() : 0.5F;    // 0.0 .. 1.0
        float angle = (data != null) ? data.angle() : 0.45F;       // 0.0 .. 1.5
        float physics = (data != null) ? data.physics() : 1.0F;    // 0.0 .. 3.0

        // Гармоничный масштаб вплоть до 1000% (rawSize = 10.0)
        float sizeFactor = (float) Math.sqrt(rawSize);
        float armorBonus = hasChestplate ? 1.12F : 1.0F;
        float scaleX = (0.90F + sizeFactor * 0.14F) * armorBonus;
        float scaleY = (0.88F + sizeFactor * 0.22F) * armorBonus;
        float scaleZ = (0.55F + sizeFactor * 0.52F) * armorBonus;

        // Пружинная физика (Spring Physics): инерция по вертикали и при повороте тела!
        float[] spring = SPRING_STATE.computeIfAbsent(player.getUUID(), id -> new float[]{0.0F, 0.0F, player.yBodyRot});
        float targetVelY = (float) Mth.clamp(player.getDeltaMovement().y, -0.8D, 0.8D);
        float bodyRotDiff = Mth.wrapDegrees(player.yBodyRot - spring[2]);
        spring[2] = player.yBodyRot;

        // Упругий отклик пружины (умножается на ползунок Физики до 300%)
        spring[1] += ((-targetVelY * 18.0F) - spring[0]) * 0.18F;
        spring[1] *= 0.78F; // затухание
        spring[0] += spring[1];

        float walkWave = Mth.sin(limbSwing * 0.6662F) * limbSwingAmount * 4.5F * physics;
        float dynamicPitch = (spring[0] * physics) + walkWave;
        float dynamicYaw = Mth.clamp(bodyRotDiff * 0.35F * physics, -18.0F, 18.0F);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);

        renderHalf(poseStack, consumer, packedLight, overlay, true, cleavage, yOffset, angle, dynamicPitch, dynamicYaw, hasChestplate, scaleX, scaleY, scaleZ);
        renderHalf(poseStack, consumer, packedLight, overlay, false, cleavage, yOffset, angle, dynamicPitch, dynamicYaw, hasChestplate, scaleX, scaleY, scaleZ);
    }

    private void renderHalf(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, boolean isLeft,
                            float cleavage, float yOffset, float angle, float dynamicPitch, float dynamicYaw,
                            boolean hasChestplate, float sx, float sy, float sz) {
        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);

        float sideSign = isLeft ? -1.0F : 1.0F;
        float spreadX = sideSign * (0.004F + cleavage * 0.055F);
        float posY = 0.05F + (1.0F - yOffset) * 0.13F;
        float posZ = hasChestplate ? -0.085F : -0.055F;

        float tiltX = 4.0F + angle * 24.0F - dynamicPitch;
        float spreadYaw = sideSign * (cleavage * 14.0F) + dynamicYaw;

        poseStack.translate(spreadX, posY, posZ);
        poseStack.mulPose(Axis.YP.rotationDegrees(spreadYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(tiltX));
        poseStack.scale(sx, sy, sz);

        if (isLeft) {
            this.leftBust.render(poseStack, consumer, light, overlay);
            this.leftOverlay.render(poseStack, consumer, light, overlay);
        } else {
            this.rightBust.render(poseStack, consumer, light, overlay);
            this.rightOverlay.render(poseStack, consumer, light, overlay);
        }
        poseStack.popPose();
    }
}
