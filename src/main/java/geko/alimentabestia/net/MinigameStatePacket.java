package geko.alimentabestia.net;

import geko.alimentabestia.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Servidor -> cliente: estado del minijuego (movimiento bloqueado, teclas en pantalla). */
public record MinigameStatePacket(boolean movementLocked, boolean keysActive, List<KeyView> keys) {
    public static final MinigameStatePacket INACTIVE = new MinigameStatePacket(false, false, List.of());

    public static void encode(MinigameStatePacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.movementLocked);
        buf.writeBoolean(msg.keysActive);
        buf.writeCollection(msg.keys, KeyView::write);
    }

    public static MinigameStatePacket decode(FriendlyByteBuf buf) {
        boolean locked = buf.readBoolean();
        boolean active = buf.readBoolean();
        List<KeyView> keys = buf.readCollection(ArrayList::new, KeyView::read);
        return new MinigameStatePacket(locked, active, keys);
    }

    public static void handle(MinigameStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.minigameState(msg)));
        context.setPacketHandled(true);
    }
}
