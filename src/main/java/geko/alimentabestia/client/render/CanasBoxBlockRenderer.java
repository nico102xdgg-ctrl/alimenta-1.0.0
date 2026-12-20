package geko.alimentabestia.client.render;

import geko.alimentabestia.block.CanasBoxBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class CanasBoxBlockRenderer extends GeoBlockRenderer<CanasBoxBlockEntity> {
    public CanasBoxBlockRenderer(BlockEntityRendererProvider.Context context) {
        super(new CanasBoxModel<>());
    }
}
