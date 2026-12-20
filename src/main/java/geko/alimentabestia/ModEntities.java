package geko.alimentabestia;

import geko.alimentabestia.entity.AsientoEntity;
import geko.alimentabestia.entity.CeboEntity;
import geko.alimentabestia.entity.CorpseEntity;
import geko.alimentabestia.entity.FocaEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AlimentaBestia.MOD_ID);

    public static final RegistryObject<EntityType<CeboEntity>> CEBO = ENTITIES.register("cebo",
            () -> EntityType.Builder.<CeboEntity>of(CeboEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).noSummon().clientTrackingRange(4).updateInterval(5).build("cebo"));
    public static final RegistryObject<EntityType<FocaEntity>> FOCA = ENTITIES.register("foca",
            () -> EntityType.Builder.<FocaEntity>of(FocaEntity::new, MobCategory.MISC)
                    .sized(2.0f, 1.3f).noSummon().clientTrackingRange(10).updateInterval(10).build("foca"));
    public static final RegistryObject<EntityType<AsientoEntity>> ASIENTO = ENTITIES.register("asiento",
            () -> EntityType.Builder.<AsientoEntity>of(AsientoEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).noSummon().noSave().clientTrackingRange(8).updateInterval(10).build("asiento"));
    public static final RegistryObject<EntityType<CorpseEntity>> CORPSE = ENTITIES.register("corpse",
            () -> EntityType.Builder.<CorpseEntity>of(CorpseEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).noSummon().clientTrackingRange(10).updateInterval(10).build("corpse"));

    private ModEntities() {
    }
}
