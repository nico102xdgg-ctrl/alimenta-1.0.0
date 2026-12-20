package geko.alimentabestia;

import com.mojang.logging.LogUtils;
import geko.alimentabestia.entity.CorpseEntity;
import geko.alimentabestia.entity.FocaEntity;
import geko.alimentabestia.game.GameManager;
import geko.alimentabestia.net.ModNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(AlimentaBestia.MOD_ID)
public class AlimentaBestia {
    public static final String MOD_ID = "geko_alimentabestia";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AlimentaBestia() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.BLOCK_ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        modBus.addListener(AlimentaBestia::registerAttributes);

        ModNetwork.register();

        MinecraftForge.EVENT_BUS.register(GameManager.get());
        MinecraftForge.EVENT_BUS.register(CanasBox.class);
        MinecraftForge.EVENT_BUS.register(geko.alimentabestia.command.GabCommand.class);
        LOGGER.info("Geko - Alimenta Bestia listo (Forge 1.20.1)");
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.FOCA.get(), FocaEntity.createAttributes().build());
        event.put(ModEntities.CORPSE.get(), CorpseEntity.createAttributes().build());
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
