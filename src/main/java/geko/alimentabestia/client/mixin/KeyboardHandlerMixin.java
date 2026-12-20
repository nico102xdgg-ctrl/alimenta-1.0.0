package geko.alimentabestia.client.mixin;

import geko.alimentabestia.client.ClientMinigameState;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reserva las letras A-Z para el minijuego: ningun otro keybind (voicechat V, inventario E...) las recibe. */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void gekoAlimentaBestia$reserveLetters(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        if (key < 65 || key > 90) {
            return;
        }
        if (!ClientMinigameState.areKeysActive()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.screen != null || window != client.getWindow().getWindow()) {
            return;
        }
        ci.cancel();
    }
}
