package geko.alimentabestia.client.render;

import geko.alimentabestia.AlimentaBestia;
import geko.alimentabestia.item.CanaItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.state.BoneSnapshot;
import software.bernie.geckolib.model.GeoModel;

public class CanaModel extends GeoModel<CanaItem> {
    private static final ResourceLocation MODEL = AlimentaBestia.id("geo/cana.geo.json");
    private static final ResourceLocation TEXTURE = AlimentaBestia.id("textures/item/cana.png");
    private static final ResourceLocation ANIMATION = AlimentaBestia.id("animations/cana.animation.json");

    private CanaRenderer renderer;

    void setRenderer(CanaRenderer renderer) {
        this.renderer = renderer;
    }

    /** Solo se anima en primera persona; en tercera persona la cana se queda en su pose inicial. */
    @Override
    public void handleAnimations(CanaItem animatable, long instanceId, AnimationState<CanaItem> state) {
        if (this.renderer == null || this.renderer.isFirstPerson()) {
            super.handleAnimations(animatable, instanceId, state);
            return;
        }
        for (CoreGeoBone core : this.getAnimationProcessor().getRegisteredBones()) {
            if (core instanceof GeoBone bone) {
                resetBone(bone);
            }
        }
    }

    private static void resetBone(GeoBone bone) {
        BoneSnapshot initial = bone.getInitialSnapshot();
        if (initial == null) {
            return;
        }
        bone.setPosX(initial.getOffsetX());
        bone.setPosY(initial.getOffsetY());
        bone.setPosZ(initial.getOffsetZ());
        bone.setRotX(initial.getRotX());
        bone.setRotY(initial.getRotY());
        bone.setRotZ(initial.getRotZ());
        bone.setScaleX(initial.getScaleX());
        bone.setScaleY(initial.getScaleY());
        bone.setScaleZ(initial.getScaleZ());
    }

    @Override
    public ResourceLocation getModelResource(CanaItem animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CanaItem animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(CanaItem animatable) {
        return ANIMATION;
    }
}
