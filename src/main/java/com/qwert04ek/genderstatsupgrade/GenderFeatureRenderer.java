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

public class GenderFeatureRenderer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final ModelPart bustPart;

    public GenderFeatureRenderer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Берём UV-координаты с передней части торса скина игрока (20, 20)
        root.addOrReplaceChild("bust",
                CubeListBuilder.create()
                        .texOffs(20, 20)
                        .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 4.0F, 3.0F, new CubeDeformation(-0.1F)),
                PartPose.ZERO
        );
        this.bustPart = LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("bust");
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;

        ModNetworking.VisualData data = ModNetworking.CLIENT_VISUALS.get(player.getUUID());
        boolean isGirl = (data != null && data.isGirl()) || player.getTags().contains("gsu_girl");
        if (!isGirl) return;

        boolean isMommy = (data != null && data.isMommy()) || player.getTags().contains("gsu_mommy");
        float scale = isMommy ? 2.4F : (data != null ? data.bustSize() : 1.0F);
        if (scale <= 0.05F) return;

        poseStack.pushPose();
        // Привязываем к наклону и повороту туловища игрока (включая приседание)
        this.getParentModel().body.translateAndRotate(poseStack);

        // Позиционируем на груди и наклоняем вниз для естественной формы
        poseStack.translate(0.0F, 0.14F, -0.10F * scale);
        poseStack.mulPose(Axis.XP.rotationDegrees(22.0F));
        poseStack.scale(0.95F, 0.85F * Math.min(scale, 1.8F), scale);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        this.bustPart.render(poseStack, consumer, packedLight, overlay);
        poseStack.popPose();
    }
}
