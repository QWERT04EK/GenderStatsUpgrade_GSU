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

        // Компактные округлые формы 3.6 x 3.6 x 2.6 (не вытянутые в палку!)
        // UV (20, 21) и (24, 21) берут пиксели строго с центра груди скина
        root.addOrReplaceChild("left_bust",
                CubeListBuilder.create()
                        .texOffs(20, 21)
                        .addBox(-3.75F, 0.0F, -2.2F, 3.65F, 3.6F, 2.6F),
                PartPose.ZERO);

        root.addOrReplaceChild("right_bust",
                CubeListBuilder.create()
                        .texOffs(24, 21)
                        .addBox(0.10F, 0.0F, -2.2F, 3.65F, 3.6F, 2.6F),
                PartPose.ZERO);

        // Второй слой одежды (платье/фартук/куртка: UV 20,37 и 24,37)
        root.addOrReplaceChild("left_overlay",
                CubeListBuilder.create()
                        .texOffs(20, 37)
                        .addBox(-3.75F, 0.0F, -2.2F, 3.65F, 3.6F, 2.6F, new CubeDeformation(0.22F)),
                PartPose.ZERO);

        root.addOrReplaceChild("right_overlay",
                CubeListBuilder.create()
                        .texOffs(24, 37)
                        .addBox(0.10F, 0.0F, -2.2F, 3.65F, 3.6F, 2.6F, new CubeDeformation(0.22F)),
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

        // Гармоничное масштабирование всех осей (чтобы сохранялась округлая форма, а не прямоугольная доска)
        float sizeFactor = (float) Math.sqrt(rawSize); // плавный рост от 0.0 до ~2.8 при 800%
        float scaleX = 0.88F + sizeFactor * 0.16F;
        float scaleY = 0.85F + sizeFactor * 0.28F;
        float scaleZ = 0.65F + sizeFactor * 0.55F;

        // Живая физика: лёгкое покачивание при беге и прыжке
        float walkBounce = Mth.sin(limbSwing * 0.6662F) * limbSwingAmount * 0.025F * Math.min(sizeFactor, 2.0F);
        float verticalVel = (float) Mth.clamp(player.getDeltaMovement().y, -0.5D, 0.5D);
        float physicsPitch = (verticalVel * 14.0F) + (Mth.cos(limbSwing * 1.3324F) * limbSwingAmount * 3.5F);

        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);

        // Точная посадка на верхней части грудной клетки
        poseStack.translate(0.0F, 0.12F + walkBounce, -0.05F);
        poseStack.mulPose(Axis.XP.rotationDegrees(12.0F + sizeFactor * 4.0F - physicsPitch));
        poseStack.scale(scaleX, scaleY, scaleZ);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);

        this.leftBust.render(poseStack, consumer, packedLight, overlay);
        this.rightBust.render(poseStack, consumer, packedLight, overlay);
        this.leftOverlay.render(poseStack, consumer, packedLight, overlay);
        this.rightOverlay.render(poseStack, consumer, packedLight, overlay);

        poseStack.popPose();
    }
}
