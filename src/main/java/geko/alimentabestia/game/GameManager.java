package geko.alimentabestia.game;

import geko.alimentabestia.entity.AsientoEntity;
import geko.alimentabestia.block.SillaBlock;
import geko.alimentabestia.net.MinigameStatePacket;
import geko.alimentabestia.net.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Estado global del minijuego (una partida por jugador sentado). */
public final class GameManager {
    private static final GameManager INSTANCE = new GameManager();

    private final Map<UUID, PlayerSession> sessions = new HashMap<>();
    private final Map<BlockPos, UUID> claimedSeats = new HashMap<>();
    private MinecraftServer server;
    private boolean enabled;

    private GameManager() {
    }

    public static GameManager get() {
        return INSTANCE;
    }

    // ---- eventos de Forge ----

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        this.server = event.getServer();
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        this.shutdown();
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            this.tick();
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            this.onJoin(player);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            this.onDisconnect(player);
        }
    }

    // ---- logica ----

    public boolean isEnabled() {
        return this.enabled;
    }

    public int setEnabled(boolean value) {
        if (this.enabled == value || this.server == null) {
            this.enabled = value;
            return 0;
        }
        this.enabled = value;
        if (!this.enabled) {
            this.stopEveryone();
            return 0;
        }
        int started = 0;
        for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
            BlockPos seat = this.seatOf(player);
            if (seat != null && this.startSession(player, seat)) {
                ++started;
            }
        }
        return started;
    }

    private void stopEveryone() {
        for (Map.Entry<UUID, PlayerSession> entry : this.sessions.entrySet()) {
            ServerPlayer player = this.playerOf(entry.getKey());
            entry.getValue().dispose(player);
            if (player != null) {
                player.stopRiding();
                ModNetwork.sendToPlayer(player, MinigameStatePacket.INACTIVE);
            }
        }
        this.sessions.clear();
        this.claimedSeats.clear();
    }

    public boolean trySit(ServerPlayer player, BlockPos seat) {
        if (player.isPassenger()) {
            return false;
        }
        if (this.enabled) {
            UUID owner = this.claimedSeats.get(seat);
            if (owner != null && !owner.equals(player.getUUID())) {
                return false;
            }
            PlayerSession session = this.sessions.get(player.getUUID());
            if (session != null && !session.seat().equals(seat)) {
                return false;
            }
        }
        if (!AsientoEntity.sit(player.level(), seat, (Player) player)) {
            return false;
        }
        if (this.enabled && !this.sessions.containsKey(player.getUUID())) {
            this.startSession(player, seat);
        }
        return true;
    }

    @Nullable
    private BlockPos seatOf(ServerPlayer player) {
        Entity vehicle = player.getVehicle();
        if (!(vehicle instanceof AsientoEntity asiento)) {
            return null;
        }
        BlockPos pos = asiento.blockPosition();
        return player.level().getBlockState(pos).getBlock() instanceof SillaBlock ? pos : null;
    }

    private boolean startSession(ServerPlayer player, BlockPos seat) {
        if (this.claimedSeats.containsKey(seat)) {
            return false;
        }
        PlayerSession session = new PlayerSession(player, seat);
        this.sessions.put(player.getUUID(), session);
        this.claimedSeats.put(seat.immutable(), player.getUUID());
        session.start(player);
        return true;
    }

    private void tick() {
        if (!this.enabled || this.sessions.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, PlayerSession> entry : this.sessions.entrySet()) {
            entry.getValue().tick(this.playerOf(entry.getKey()));
        }
    }

    private void onJoin(ServerPlayer player) {
        PlayerSession session = this.sessions.get(player.getUUID());
        if (this.enabled && session != null) {
            session.onReconnect(player);
        }
    }

    private void onDisconnect(ServerPlayer player) {
        PlayerSession session = this.sessions.get(player.getUUID());
        if (session != null) {
            session.onDisconnect(player);
        }
    }

    @Nullable
    private ServerPlayer playerOf(UUID uuid) {
        return this.server == null ? null : this.server.getPlayerList().getPlayer(uuid);
    }

    private void shutdown() {
        if (this.enabled) {
            this.stopEveryone();
        }
        this.sessions.clear();
        this.claimedSeats.clear();
        this.enabled = false;
        this.server = null;
    }

    public void notifyAdmins(Component message) {
        if (this.server == null) {
            return;
        }
        MutableComponent line = Component.literal("[Alimenta Bestia] ").withStyle(ChatFormatting.DARK_AQUA).append(message);
        this.server.sendSystemMessage(line);
        for (ServerPlayer admin : this.server.getPlayerList().getPlayers()) {
            if (admin.hasPermissions(2)) {
                admin.sendSystemMessage(line);
            }
        }
    }

    public void onKeyPress(ServerPlayer player, char letter) {
        PlayerSession session = this.sessions.get(player.getUUID());
        if (session != null) {
            session.onKeyPress(player, letter);
        }
    }

    public boolean toggleCast(ServerPlayer player) {
        PlayerSession session = this.sessions.get(player.getUUID());
        return session != null && session.toggleCast(player);
    }

    public boolean feedSeal(ServerPlayer player) {
        PlayerSession session = this.sessions.get(player.getUUID());
        return session != null && session.feedSeal(player);
    }

    public int playing() {
        return this.sessions.size();
    }
}
