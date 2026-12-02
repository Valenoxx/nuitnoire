package com.grandregent.nuitnoire.client;

import com.grandregent.nuitnoire.NuitNoire;
import com.grandregent.nuitnoire.entity.StalkerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Silhouette longue et maigre : petite tête inclinée, torse étroit, bras qui pendent jusqu'au sol
 * terminés par des griffes, jambes très longues. Texture 64x64, yeux en (6-8, 8-9).
 */
public class StalkerModel extends EntityModel<StalkerEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NuitNoire.MODID, "stalker"), "main");

    private final ModelPart root, head, rightArm, leftArm, rightLeg, leftLeg;

    public StalkerModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    private static CubeListBuilder arm() {
        return CubeListBuilder.create().texOffs(24, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 26.0F, 2.0F)
                .texOffs(48, 16)
                .addBox(-1.5F, 26.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .addBox(0.5F, 26.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .addBox(-0.5F, 26.0F, 0.5F, 1.0F, 4.0F, 1.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition p = mesh.getRoot();
        p.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.5F, -6.0F, -2.5F, 5.0F, 6.0F, 5.0F), PartPose.offset(0.0F, -8.0F, 0.0F));
        p.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-3.0F, -12.0F, -1.5F, 6.0F, 12.0F, 3.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        p.addOrReplaceChild("right_arm", arm(), PartPose.offset(-4.5F, -7.0F, 0.0F));
        p.addOrReplaceChild("left_arm", arm(), PartPose.offset(4.5F, -7.0F, 0.0F));
        p.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(40, 16)
                .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F), PartPose.offset(-1.5F, 4.0F, 0.0F));
        p.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(40, 16)
                .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F), PartPose.offset(1.5F, 4.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(StalkerEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        head.xRot = headPitch * ((float) Math.PI / 180F);
        head.zRot = Mth.sin(age * 0.03F) * 0.06F; // légère inclinaison dérangeante
        float swing = limbSwing * 0.5F;
        rightLeg.xRot = Mth.cos(swing) * 1.1F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(swing + (float) Math.PI) * 1.1F * limbSwingAmount;
        rightArm.xRot = Mth.cos(swing + (float) Math.PI) * 0.5F * limbSwingAmount + 0.05F;
        leftArm.xRot = Mth.cos(swing) * 0.5F * limbSwingAmount + 0.05F;
        float sway = Mth.sin(age * 0.04F) * 0.04F;
        rightArm.zRot = 0.04F + sway;
        leftArm.zRot = -0.04F - sway;
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r, g, b, a);
    }
}
