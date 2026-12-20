package geko.alimentabestia.client.render;

import geko.alimentabestia.entity.CorpseEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CorpseRenderer extends GeoEntityRenderer<CorpseEntity> {
    public CorpseRenderer(EntityRendererProvider.Context context) {
        super(context, new CorpseModel());
        this.shadowRadius = 0.0f;
    }
}
