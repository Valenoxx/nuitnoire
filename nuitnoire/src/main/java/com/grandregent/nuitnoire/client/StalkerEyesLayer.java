package com.grandregent.nuitnoire.client;

import com.grandregent.nuitnoire.NuitNoire;
import com.grandregent.nuitnoire.entity.StalkerEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** Yeux rouges lumineux, visibles même dans le noir complet. */
public class StalkerEyesLayer extends EyesLayer<StalkerEntity, StalkerModel> {
    private static final RenderType EYES =
            RenderType.eyes(new ResourceLocation(NuitNoire.MODID, "textures/entity/stalker_eyes.png"));

    public StalkerEyesLayer(RenderLayerParent<StalkerEntity, StalkerModel> parent) {
        super(parent);
    }

    @Override
    public RenderType renderType() { return EYES; }
}
