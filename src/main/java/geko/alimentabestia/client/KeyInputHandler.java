package geko.alimentabestia.client;

import com.mojang.blaze3d.platform.InputConstants;
import geko.alimentabestia.ModSounds;
import geko.alimentabestia.net.KeyPressPacket;
import geko.alimentabestia.net.KeyView;
import geko.alimentabestia.net.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

import java.util.Arrays;

/** Lee las letras A-Z directamente del teclado (el mixin las esconde del resto del juego). */
public final class KeyInputHandler {
    private static final int ALPHABET_SIZE = 26;
    private static final boolean[] held = new boolean[ALPHABET_SIZE];
    private static final boolean[] onScreen = new boolean[ALPHABET_SIZE];

    private KeyInputHandler() {
    }

    public static void tick(Minecraft client) {
        if (client.player == null || client.screen != null || !ClientMinigameState.areKeysActive()) {
            Arrays.fill(held, false);
            return;
        }
        Arrays.fill(onScreen, false);
        for (KeyView key : ClientMinigameState.keys()) {
            int index = key.letter() - 'a';
            if (index < 0 || index >= ALPHABET_SIZE) {
                continue;
            }
            onScreen[index] = true;
        }
        long window = client.getWindow().getWindow();
        for (int index = 0; index < ALPHABET_SIZE; ++index) {
            boolean down = InputConstants.isKeyDown(window, 65 + index);
            boolean pressed = down && !held[index];
            held[index] = down;
            if (!pressed || !onScreen[index]) {
                continue;
            }
            char letter = (char) ('a' + index);
            ClientMinigameState.flash(letter);
            client.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.TECLA.get(), 1.0f));
            ModNetwork.CHANNEL.sendToServer(new KeyPressPacket(letter));
        }
    }
}
