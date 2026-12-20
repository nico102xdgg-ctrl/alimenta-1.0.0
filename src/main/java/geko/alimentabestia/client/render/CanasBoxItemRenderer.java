package geko.alimentabestia.client.render;

import geko.alimentabestia.item.CanasBoxItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class CanasBoxItemRenderer extends GeoItemRenderer<CanasBoxItem> {
    public CanasBoxItemRenderer() {
        super(new CanasBoxModel<>());
    }
}
