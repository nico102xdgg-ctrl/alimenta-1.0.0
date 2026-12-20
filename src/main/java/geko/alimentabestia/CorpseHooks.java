package geko.alimentabestia;

import geko.alimentabestia.entity.CorpseEntity;
import geko.alimentabestia.entity.FocaEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public final class CorpseHooks {
    private CorpseHooks() {
    }

    public static void onDeath(FocaEntity foca, ServerPlayer player) {
        if (foca != null && player != null) {
            foca.setOwnerString(player.getUUID().toString());
        }
    }

    /** Evita que otro estado pise la animacion de muerte mientras haya cadaver cerca. */
    public static FocaEntity.AnimState filterState(FocaEntity foca, FocaEntity.AnimState state) {
        if (state == FocaEntity.AnimState.MURIENDO || state == FocaEntity.AnimState.IDLE_DEATH) {
            return state;
        }
        FocaEntity.AnimState current = foca.getAnimState();
        if (current != FocaEntity.AnimState.MURIENDO && current != FocaEntity.AnimState.IDLE_DEATH) {
            return state;
        }
        Level level = foca.level();
        if (level != null && hasCorpse(level, foca)) {
            return current;
        }
        return state;
    }

    private static boolean hasCorpse(Level level, FocaEntity foca) {
        String uuid = foca.getUUID().toString();
        List<CorpseEntity> list = level.getEntitiesOfClass(CorpseEntity.class, foca.getBoundingBox().inflate(2.0),
                corpse -> !corpse.isRemoved() && uuid.equals(corpse.focaUuid()));
        return list != null && !list.isEmpty();
    }

    public static int clearAll(MinecraftServer server) {
        int removed = 0;
        for (ServerLevel level : server.getAllLevels()) {
            List<CorpseEntity> corpses = new ArrayList<>();
            List<FocaEntity> focas = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof CorpseEntity corpse) {
                    corpses.add(corpse);
                } else if (entity instanceof FocaEntity foca) {
                    focas.add(foca);
                }
            }
            for (CorpseEntity corpse : corpses) {
                corpse.discard();
                ++removed;
            }
            for (FocaEntity foca : focas) {
                FocaEntity.AnimState state = foca.getAnimState();
                if (state == FocaEntity.AnimState.MURIENDO || state == FocaEntity.AnimState.IDLE_DEATH) {
                    foca.setAnimState(FocaEntity.AnimState.REPOSO);
                }
            }
        }
        return removed;
    }
}
