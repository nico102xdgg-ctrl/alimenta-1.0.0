package geko.alimentabestia.net;

import geko.alimentabestia.client.ClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: la foca fue alimentada (efecto verde + sonido). */
public record SealFedPacket() {
    public static final SealFedPacket INSTANCE = new SealFedPacket();

    public static void encode(SealFedPacket msg, FriendlyByteBuf buf) {
    }

    public static SealFedPacket decode(FriendlyByteBuf buf) {
        return INSTANCE;
    }

    public static void handle(SealFedPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHooks::sealFed));
        context.setPacketHandled(true);
    }
}
