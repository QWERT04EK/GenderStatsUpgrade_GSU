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
import net.minecraft.core.Direction;

import java.util.Set;

public class GenderFeatureRenderer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final ModelPart leftBust;
    private final ModelPart rightBust;
    private final ModelPart leftOverlay;
    private final ModelPart rightOverlay;

    public GenderFeatureRenderer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Берём текстуру строго из верхней зоны груди (u=20..28, v=21..25), исключая заднюю невидимую стенку
        Set<Direction> visibleFaces = Set.of(Direction.NORTH, Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST);

        root.addOrReplaceChild("left_bust",
                CubeListBuilder.create()
                        .texOffs(20, 21)
                        .addBox(-3.6F, 0.0F, -2.0F, 3.6F, 3.6F, 2.0F, CubeDeformation.NONE, 1.0F, 1.0F),
                PartPose.ZERO);

        root.addOrReplaceChild("right_bust",
                CubeListBuilder.create()
                        .texOffs(24, 21)
                        .addBox(0.0F, 0.0F, -2.0F, 3.6F, 3.6F, 2.0F, CubeDeformation.NONE, 1.0F, 1.0F),
                PartPose.ZERO);

        // Второй слой одежды (координаты u=20..28, v=37..41) для платьев/фартуков/куртки
        root.addOrReplaceChild("left_overlay",
                CubeListBuilder.create()
                        .texOffs(20, 37)
                        .addBox(-3.6F, 0.0F, -2.0F, 3.6F, 3.6F, 2.0F, new CubeDeformation(0.24F)),
                PartPose.ZERO);

        root.addOrReplaceChild("right_overlay",
                CubeListBuilder.create()
                        .texOffs(24, 37)
                        .addBox(0.0F, 0.0F, -2.0F, 3.6F, 3.6F, 2.0F, new CubeDeformation(0.24F)),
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

        boolean isMommy = (data != null && data.isMommy()) || player.getTags().contains("gsu_mommy");
        float rawSize = (data != null) ? data.bustSize() : 1.0F;
        if (rawSize <= 0.02F) return;

        // Плавная формула естественного масштаба (поддерживает от 0.0 до 4.0 и секретные 8.0 у Мамочки)
        float depthScale = Math.min(rawSize, isMommy ? 4.2F : 2.3F);
        float heightScale = 0.85F + Math.min(rawSize, 5.0F) * 0.14F;
        float widthScale = 0.94F + Math.min(rawSize, 6.0F) * 0.04F;

        poseStack.pushPose();
        this.getParentModel().body.translateAndRotate(poseStack);

        // Смещаем строго вперёд от грудной клетки, чтобы модель не проваливалась внутрь тела и не висела у пояса
        poseStack.translate(0.0F, 0.11F, -0.06F);
        poseStack.mulPose(Axis.XP.rotationDegrees(8.0F + Math.min(rawSize * 2.0F, 12.0F)));
        poseStack.scale(widthScale, heightScale, depthScale);

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(player.getSkin().texture()));
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);

        this.leftBust.render(poseStack, consumer, packedLight, overlay);
        this.rightBust.render(poseStack, consumer, packedLight, overlay);
        this.leftOverlay.render(poseStack, consumer, packedLight, overlay);
        this.rightOverlay.render(poseStack, consumer, packedLight, overlay);

        poseStack.popPose();
    }
}
