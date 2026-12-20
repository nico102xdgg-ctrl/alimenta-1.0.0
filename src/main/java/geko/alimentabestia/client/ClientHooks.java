package geko.alimentabestia.client;

import geko.alimentabestia.client.hud.CelebrationEffect;
import geko.alimentabestia.net.MinigameStatePacket;

/** Puntos de entrada del cliente llamados desde los paquetes (se cargan solo en Dist.CLIENT). */
public final class ClientHooks {
    private ClientHooks() {
    }

    public static void minigameState(MinigameStatePacket packet) {
        ClientMinigameState.accept(packet);
    }

    public static void sealFed() {
        CelebrationEffect.trigger();
    }
}
