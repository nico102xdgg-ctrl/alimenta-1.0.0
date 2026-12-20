package geko.alimentabestia.net;

import geko.alimentabestia.game.GameManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: letra pulsada (a-z). */
public record KeyPressPacket(char letter) {
    public boolean isValid() {
        return this.letter >= 'a' && this.letter <= 'z';
    }

    public static void encode(KeyPressPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.letter - 'a');
    }

    public static KeyPressPacket decode(FriendlyByteBuf buf) {
        return new KeyPressPacket((char) ('a' + buf.readByte()));
    }

    public static void handle(KeyPressPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !msg.isValid()) {
                return;
            }
            GameManager.get().onKeyPress(player, msg.letter());
        });
        context.setPacketHandled(true);
    }
}
