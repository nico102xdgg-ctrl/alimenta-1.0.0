package geko.alimentabestia.client.render;

import geko.alimentabestia.block.SillaBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class SillaBlockRenderer extends GeoBlockRenderer<SillaBlockEntity> {
    public SillaBlockRenderer(BlockEntityRendererProvider.Context context) {
        super(new SillaModel<>());
    }
}
