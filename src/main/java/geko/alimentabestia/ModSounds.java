package geko.alimentabestia;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, AlimentaBestia.MOD_ID);

    public static final RegistryObject<SoundEvent> TECLA = create("tecla");
    public static final RegistryObject<SoundEvent> PLAYER_PASS = create("player_pass");
    public static final RegistryObject<SoundEvent> ALERT = create("alert");
    public static final RegistryObject<SoundEvent> EAT_BEAST = create("eat_beast");

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> create(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(AlimentaBestia.id(name)));
    }
}
