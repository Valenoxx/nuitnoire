package com.grandregent.nuitnoire.client;

import com.grandregent.nuitnoire.NuitNoire;
import com.grandregent.nuitnoire.entity.StalkerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class StalkerRenderer extends MobRenderer<StalkerEntity, StalkerModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(NuitNoire.MODID, "textures/entity/stalker.png");

    public StalkerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new StalkerModel(ctx.bakeLayer(StalkerModel.LAYER)), 0.0F);
        this.addLayer(new StalkerEyesLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(StalkerEntity e) {
        return TEXTURE;
    }
}
