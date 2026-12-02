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

public class GenderFeatureRenderer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final ModelPart leftBust;
    private final ModelPart rightBust;
    private final ModelPart leftOverlay;
    private final ModelPart rightOverlay;

    public GenderFeatureRenderer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("left_bust",
                CubeListBuilder.create().texOffs(20, 21)
                        .addBox(-3.2F, 0.0F, -2.0F, 3.2F, 3.2F, 2.4F),
                PartPose.ZERO);

        root.addOrReplaceChild("right_bust",
                CubeListBuilder.create().texOffs(24, 21)
                        .addBox(0.0F, 0.0F, -2.0F, 3.2F, 3.2F, 2.4F),
                PartPose.ZERO);

        root.addOrReplaceChild("left_overlay",
                CubeListBuilder.create().texOffs(20, 37)
                        .addBox(-3.2F, 0.0F, -2.0F, 3.2F, 3.2F, 2.4F, new CubeDeformation(0.18F)),
                PartPose.ZERO);

        root.addOrReplaceChild("right_overlay",
                CubeListBuilder.create().texOffs(24, 37)
                        .addBox(0.0F, 0.0F, -2.0F, 3.2F, 3.2F, 2.4F, new CubeDeformation(0.18F)),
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

        float rawSize = (data != null) ? data.bustSize() : 1.0F;
        if (rawSize <= 0.02F) return;

        float cleavage = (data != null) ? data.cleavage() : 0.35F; // 0.0 .. 1.0 (расхождение в стороны)
        float yOffset = (data != null) ? data.yOffset() : 0.5F;    // 0.0 .. 1.0 (высота)
        float angle = (data != null) ? data.angle() : 0.4F;        // 0.0 .. 1.0 (угол наклона)

        float sizeFactor = (float) Math.sqrt(rawSize);
        float scaleX = 0.90F + sizeFactor * 0.14F;
        float scaleY = 0.88F + sizeFactor * 0.22F;
        float scaleZ = 0.55F + sizeFactor * 0.50F;

        float walkBounce = Mth.sin(limbSwing * 0.6662F) * limbSwingAmount * 0.02F * Math.min(sizeFactor, 2.0F);
        float verticalVel = (float) Mth.clamp(player.getDeltaMovement().y, -0.5D, 0.5D);
        float physicsPitch = (verticalVel * 12.0F) + (Mth.cos(limbSwing * 1.3324F) * limbSwingAmount * 3.0F);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);

        renderHalf(poseStack, consumer, packedLight, overlay, true, sizeFactor, cleavage, yOffset, angle, walkBounce, physicsPitch, scaleX, scaleY, scaleZ);
        renderHalf(poseStack, consumer, packedLight, overlay, false, sizeFactor, cleavage, yOffset, angle, walkBounce, physicsPitch, scaleX, scaleY, scaleZ);
    }

    private void renderHalf(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, boolean isLeft,
                            float sizeFactor, float cleavage, float yOffset, float angle,
                            float walkBounce, float physicsPitch, float sx, float sy, float sz) {
        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);

        float sideSign = isLeft ? -1.0F : 1.0F;
        // Ползунок Расхождения (cleavage) раздвигает половинки в стороны и поворачивает их наружу!
        float spreadX = sideSign * (0.005F + cleavage * 0.055F);
        // Ползунок Высоты (yOffset) двигает по вертикали торса
        float posY = 0.06F + (1.0F - yOffset) * 0.12F + walkBounce;
        // Ползунок Угла (angle) меняет наклон
        float tiltX = 4.0F + angle * 26.0F - physicsPitch;
        float spreadYaw = sideSign * (cleavage * 14.0F);

        poseStack.translate(spreadX, posY, -0.055F);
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
