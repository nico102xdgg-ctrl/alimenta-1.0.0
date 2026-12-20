package geko.alimentabestia.client.render;

import geko.alimentabestia.AlimentaBestia;
import geko.alimentabestia.entity.CorpseEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

import java.util.UUID;

public class CorpseModel extends GeoModel<CorpseEntity> {
    private static final ResourceLocation PLAYER_MODEL = AlimentaBestia.id("geo/corpse.geo.json");
    private static final ResourceLocation SUIT_MODEL = AlimentaBestia.id("geo/traje.geo.json");
    private static final ResourceLocation SUIT_TEXTURE = AlimentaBestia.id("textures/entity/traje.png");
    private static final ResourceLocation PLAYER_ANIMATION = AlimentaBestia.id("animations/corpse.animation.json");
    private static final ResourceLocation SUIT_ANIMATION = AlimentaBestia.id("animations/traje.animation.json");
    private static final UUID NO_OWNER = new UUID(0L, 0L);

    @Override
    public ResourceLocation getModelResource(CorpseEntity corpse) {
        return corpse.kind() == CorpseEntity.KIND_SUIT ? SUIT_MODEL : PLAYER_MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CorpseEntity corpse) {
        return corpse.kind() == CorpseEntity.KIND_SUIT ? SUIT_TEXTURE : skinOf(corpse.ownerUuid());
    }

    @Override
    public ResourceLocation getAnimationResource(CorpseEntity corpse) {
        return corpse.kind() == CorpseEntity.KIND_SUIT ? SUIT_ANIMATION : PLAYER_ANIMATION;
    }

    static ResourceLocation skinOf(UUID uuid) {
        if (uuid == null) {
            return DefaultPlayerSkin.getDefaultSkin(NO_OWNER);
        }
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        var info = connection == null ? null : connection.getPlayerInfo(uuid);
        return info != null ? info.getSkinLocation() : DefaultPlayerSkin.getDefaultSkin(uuid);
    }
}
