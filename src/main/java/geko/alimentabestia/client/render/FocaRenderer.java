package geko.alimentabestia.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import geko.alimentabestia.AlimentaBestia;
import geko.alimentabestia.entity.FocaEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import java.util.UUID;

/** La foca; los huesos "player_*" usan la skin de la victima y "layer_*" la textura del traje. */
public class FocaRenderer extends GeoEntityRenderer<FocaEntity> {
    private static final ResourceLocation SUIT_TEXTURE = AlimentaBestia.id("textures/entity/traje.png");

    private String cachedOwner = null;
    private UUID cachedUuid = null;

    public FocaRenderer(EntityRendererProvider.Context context) {
        super(context, new FocaModel());
        this.shadowRadius = 1.2f;
    }

    @Override
    public void renderRecursively(PoseStack poseStack, FocaEntity animatable, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource,
                                  VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                                  float red, float green, float blue, float alpha) {
        String name = bone.getName();
        ResourceLocation texture = null;
        if (name.startsWith("player_")) {
            texture = CorpseModel.skinOf(this.ownerOf(animatable));
        } else if (name.startsWith("layer_")) {
            texture = SUIT_TEXTURE;
        }
        if (texture != null) {
            RenderType override = this.getRenderType(animatable, texture, bufferSource, partialTick);
            if (override != null) {
                renderType = override;
                buffer = bufferSource.getBuffer(renderType);
            }
        }
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, false, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    private UUID ownerOf(FocaEntity foca) {
        String owner = foca.ownerString();
        if (owner == null || owner.isEmpty()) {
            return null;
        }
        if (!owner.equals(this.cachedOwner)) {
            this.cachedOwner = owner;
            try {
                this.cachedUuid = UUID.fromString(owner);
            } catch (IllegalArgumentException e) {
                this.cachedUuid = null;
            }
        }
        return this.cachedUuid;
    }
}
