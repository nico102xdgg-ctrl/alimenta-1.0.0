package geko.alimentabestia.game;

import geko.alimentabestia.entity.FocaEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import software.bernie.geckolib.core.animation.RawAnimation;

public final class AlimentaHooks {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("beast.idle");
    private static final RawAnimation PRE_HUNGRY = RawAnimation.begin().thenPlayAndHold("beast.pre_hungry");
    private static final RawAnimation IDLE_DEATH = RawAnimation.begin().thenLoop("beast.idle_death_player");

    private AlimentaHooks() {
    }

    public static RawAnimation pick(FocaEntity foca) {
        FocaEntity.AnimState state = foca.getAnimState();
        if (state == FocaEntity.AnimState.PRE_HUNGRY) {
            return PRE_HUNGRY;
        }
        if (state == FocaEntity.AnimState.IDLE_DEATH) {
            return IDLE_DEATH;
        }
        return IDLE;
    }

    public static void onDeathStart(ServerPlayer player) {
        if (player != null) {
            player.getInventory().clearContent();
            player.setGameMode(GameType.SPECTATOR);
        }
    }

    public static void cycle(PlayerSession session) {
        if (!session.dying && session.phase == PlayerSession.Phase.SEAL_AWAY && session.sealCountdown == 61) {
            session.updateFocaAnim(FocaEntity.AnimState.PRE_HUNGRY);
        }
    }
}
