package geko.alimentabestia.game;

import geko.alimentabestia.CanasBox;
import geko.alimentabestia.CorpseHooks;
import geko.alimentabestia.GameConfig;
import geko.alimentabestia.ModItems;
import geko.alimentabestia.ModSounds;
import geko.alimentabestia.block.SillaBlock;
import geko.alimentabestia.entity.AsientoEntity;
import geko.alimentabestia.entity.CeboEntity;
import geko.alimentabestia.entity.FocaEntity;
import geko.alimentabestia.item.CanaItem;
import geko.alimentabestia.net.KeyView;
import geko.alimentabestia.net.MinigameStatePacket;
import geko.alimentabestia.net.ModNetwork;
import geko.alimentabestia.net.SealFedPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.GeoItem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Partida de un jugador sentado en una silla. */
public final class PlayerSession {
    /** Colores/estilos de barra que el cliente reconoce como "barras propias" del mod. */
    public static final BossEvent.BossBarColor HUNGER_COLOR = BossEvent.BossBarColor.RED;
    public static final BossEvent.BossBarOverlay HUNGER_OVERLAY = BossEvent.BossBarOverlay.NOTCHED_6;
    public static final BossEvent.BossBarColor FISH_COLOR = BossEvent.BossBarColor.BLUE;
    public static final BossEvent.BossBarOverlay FISH_OVERLAY = BossEvent.BossBarOverlay.NOTCHED_10;

    private static final long NO_ROD_ANIM = Long.MAX_VALUE;
    private static final float CAST_POWER = 0.6f;
    private static final float CAST_PITCH = 20.0f;

    private final ServerLevel level;
    private final BlockPos seat;
    private final KeyBoard keys;
    Phase phase = Phase.SEAL_AWAY;
    int sealCountdown = 420;
    private int sealBegTicksLeft;
    private float hunger = 100.0f;
    private float fishProgress;
    private int sealsFed;
    private int elapsedTicks;
    private boolean hookLanded;
    private CeboEntity bait;
    private long rodAnimId = NO_ROD_ANIM;
    private boolean eliminated;
    boolean dying;
    private int deathAnimTicksLeft;
    private int surfaceAnimTicksLeft;
    private int offlineTicks = -1;
    private boolean graceWarned;
    private final ServerBossEvent hungerBar;
    private final ServerBossEvent fishBar;
    private MinigameStatePacket lastSent;
    private boolean stateDirty = true;

    PlayerSession(ServerPlayer player, BlockPos seat) {
        this.level = player.serverLevel();
        this.seat = seat.immutable();
        this.keys = new KeyBoard(player.getRandom());
        this.hungerBar = new ServerBossEvent(Component.empty(), HUNGER_COLOR, HUNGER_OVERLAY);
        this.fishBar = new ServerBossEvent(Component.empty(), FISH_COLOR, FISH_OVERLAY);
        this.attachBars(player);
        this.refreshBars();
    }

    void start(ServerPlayer player) {
        this.attachBars(player);
        this.refreshBars();
        this.updateFocaAnim(FocaEntity.AnimState.NADANDO);
        this.stateDirty = true;
        this.syncIfChanged(player);
    }

    BlockPos seat() {
        return this.seat;
    }

    void tick(@Nullable ServerPlayer player) {
        if (player == null) {
            if (!this.tickOffline()) {
                return;
            }
        } else {
            this.offlineTicks = -1;
            this.attachBars(player);
            this.keepSeatedUnlessDying(player);
        }
        if (this.eliminated) {
            return;
        }
        ++this.elapsedTicks;
        this.tickSealCycle(player);
        this.tickSurfaceAnimation();
        if (player != null) {
            this.updateFishingAndDrain(player);
            if (this.areKeysActive(player)) {
                this.keys.tick(this.elapsedTicks);
            }
            this.refreshBars();
            this.syncIfChanged(player);
        }
    }

    private boolean tickOffline() {
        if (this.offlineTicks < GameConfig.RECONNECT_GRACE_TICKS) {
            ++this.offlineTicks;
            return false;
        }
        if (!this.graceWarned) {
            this.graceWarned = true;
            GameManager.get().notifyAdmins(Component.literal("Se acabo el margen de reconexion: ").withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal("la partida de la silla " + this.describeSeat() + " sigue corriendo sin el.").withStyle(ChatFormatting.GRAY)));
        }
        return true;
    }

    private void tickSealCycle(@Nullable ServerPlayer player) {
        AlimentaHooks.cycle(this);
        if (this.dying) {
            if (--this.deathAnimTicksLeft <= 0) {
                this.eliminate(player);
            }
            return;
        }
        if (this.phase == Phase.SEAL_AWAY) {
            if (--this.sealCountdown <= 0) {
                this.phase = Phase.SEAL_PRESENT;
                this.onSealArrived(player);
            }
            return;
        }
        this.hunger -= GameConfig.hungerDrainPerTick();
        if (this.hunger <= 0.0f) {
            this.hunger = 0.0f;
            this.beginDeathAnimation(player);
            return;
        }
        if (--this.sealBegTicksLeft <= 0) {
            this.onSealLeaves(player);
        }
    }

    private void onSealArrived(@Nullable ServerPlayer player) {
        this.sealBegTicksLeft = GameConfig.SEAL_BEG_TICKS;
        this.beginSurfaceAnimation(FocaEntity.AnimState.PEDIR, 200);
        if (player != null) {
            player.playNotifySound(ModSounds.ALERT.get(), SoundSource.MASTER, 1.0f, 1.0f);
        }
    }

    private static void stopAlert(@Nullable ServerPlayer player) {
        if (player != null) {
            player.connection.send(new ClientboundStopSoundPacket(ModSounds.ALERT.getId(), SoundSource.MASTER));
        }
    }

    private void onSealLeaves(@Nullable ServerPlayer player) {
        this.phase = Phase.SEAL_AWAY;
        this.sealCountdown = 420;
        this.sealBegTicksLeft = 0;
        this.surfaceAnimTicksLeft = 0;
        this.updateFocaAnim(FocaEntity.AnimState.NADANDO);
        stopAlert(player);
    }

    private void beginDeathAnimation(@Nullable ServerPlayer player) {
        AlimentaHooks.onDeathStart(player);
        this.dying = true;
        this.deathAnimTicksLeft = 530;
        this.surfaceAnimTicksLeft = 0;
        this.updateFocaAnim(FocaEntity.AnimState.MURIENDO);
        CorpseHooks.onDeath(this.foca(), player);
        CanasBox.killSound(this.level, this.seat);
    }

    private void eliminate(@Nullable ServerPlayer player) {
        this.eliminated = true;
        this.dying = false;
        int seconds = this.elapsedTicks / 20;
        this.hungerBar.removeAllPlayers();
        this.fishBar.removeAllPlayers();
        this.keys.clear();
        this.releaseBait(player);
        stopAlert(player);
        this.updateFocaAnim(FocaEntity.AnimState.IDLE_DEATH);
        if (player != null) {
            BlockPos p = player.blockPosition();
            player.server.getPlayerList().broadcastSystemMessage(Component.literal("")
                    .append(player.getName())
                    .append(Component.literal(" ha perdido el juego, coords: " + p.getX() + " " + p.getY() + " " + p.getZ())), false);
            player.sendSystemMessage(Component.literal("\u00a1Has perdido! ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                    .append(Component.literal("La foca se quedo sin comida.").withStyle(ChatFormatting.RED)));
            player.sendSystemMessage(Component.literal("Aguantaste " + seconds + "s y la alimentaste " + this.sealsFed
                    + (this.sealsFed == 1 ? " vez" : " veces") + ".").withStyle(ChatFormatting.GRAY));
            this.stateDirty = true;
            this.syncIfChanged(player);
        }
        GameManager.get().notifyAdmins(Component.literal("Eliminado en la silla " + this.describeSeat() + ": ").withStyle(ChatFormatting.RED)
                .append(Component.literal(seconds + "s \u00b7 " + this.sealsFed + " focas").withStyle(ChatFormatting.GRAY)));
    }

    private void beginSurfaceAnimation(FocaEntity.AnimState state, int ticks) {
        this.surfaceAnimTicksLeft = ticks;
        this.updateFocaAnim(state);
    }

    private void tickSurfaceAnimation() {
        if (this.surfaceAnimTicksLeft > 0 && --this.surfaceAnimTicksLeft <= 0) {
            this.updateFocaAnim(FocaEntity.AnimState.NADANDO);
        }
    }

    @Nullable
    private FocaEntity foca() {
        UUID uuid = SeatLinks.get(this.level).focaAt(this.seat);
        if (uuid == null) {
            return null;
        }
        Entity entity = this.level.getEntity(uuid);
        return entity instanceof FocaEntity foca && !foca.isRemoved() ? foca : null;
    }

    void updateFocaAnim(FocaEntity.AnimState state) {
        FocaEntity foca = this.foca();
        if (foca != null) {
            foca.setAnimState(state);
        }
    }

    void onKeyPress(ServerPlayer player, char letter) {
        if (!this.areKeysActive(player)) {
            return;
        }
        float gained = scaledPress(this.keys, letter, this.elapsedTicks);
        if (gained <= 0.0f) {
            return;
        }
        this.fishProgress += gained;
        this.stateDirty = true;
        if (this.fishProgress >= GameConfig.FISH_MAX) {
            this.fishProgress = 0.0f;
            this.giveFish(player);
            this.releaseBait(player);
        }
        this.refreshBars();
    }

    private void giveFish(ServerPlayer player) {
        ItemStack stack = new ItemStack(ModItems.PESCADO.get());
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    boolean feedSeal(ServerPlayer player) {
        if (this.eliminated || this.phase != Phase.SEAL_PRESENT) {
            return false;
        }
        this.phase = Phase.SEAL_AWAY;
        this.sealCountdown = 550;
        this.sealBegTicksLeft = 0;
        ++this.sealsFed;
        stopAlert(player);
        this.beginSurfaceAnimation(FocaEntity.AnimState.COMIENDO, 130);
        ModNetwork.sendToPlayer(player, SealFedPacket.INSTANCE);
        this.refreshBars();
        return true;
    }

    boolean toggleCast(ServerPlayer player) {
        if (this.eliminated || rodStack(player).isEmpty()) {
            return false;
        }
        if (this.bait != null && !this.bait.isRemoved()) {
            this.releaseBait(player);
        } else {
            this.castBait(player);
        }
        return true;
    }

    private void castBait(ServerPlayer player) {
        this.releaseBait(player);
        this.keys.clear();
        float yaw = player.getYRot() * ((float) Math.PI / 180);
        double pitch = Math.toRadians(CAST_PITCH);
        double flat = Math.cos(pitch);
        CeboEntity cebo = new CeboEntity(this.level, player);
        cebo.shoot(-Mth.sin(yaw) * flat, Math.sin(pitch), Mth.cos(yaw) * flat, CAST_POWER, 0.0f);
        this.level.addFreshEntity(cebo);
        this.bait = cebo;
    }

    private void updateFishingState(ServerPlayer player) {
        if (this.bait != null && rodStack(player).isEmpty()) {
            this.releaseBait(player);
            return;
        }
        if (this.bait == null || this.bait.isRemoved()) {
            if (this.hookLanded) {
                this.hookLanded = false;
                this.playRodAnimation(player, "idle");
            }
            this.bait = null;
            return;
        }
        if (!this.hookLanded && this.bait.isFloating()) {
            this.hookLanded = true;
            this.playRodAnimation(player, "pescar");
        }
    }

    private void playRodAnimation(ServerPlayer player, String animation) {
        ItemStack rod = rodStack(player);
        if (!rod.isEmpty()) {
            this.rodAnimId = GeoItem.getOrAssignId(rod, player.serverLevel());
        }
        if (this.rodAnimId == NO_ROD_ANIM) {
            return;
        }
        ModItems.CANA.get().triggerAnim(player, this.rodAnimId, CanaItem.CONTROLLER, animation);
    }

    private void releaseBait(@Nullable ServerPlayer player) {
        if (this.bait != null) {
            this.bait.discard();
            this.bait = null;
        }
        if (this.hookLanded) {
            this.hookLanded = false;
            if (player != null) {
                this.playRodAnimation(player, "idle");
            }
        }
    }

    private static ItemStack rodStack(ServerPlayer player) {
        if (player.getMainHandItem().getItem() instanceof CanaItem) {
            return player.getMainHandItem();
        }
        return player.getOffhandItem().getItem() instanceof CanaItem ? player.getOffhandItem() : ItemStack.EMPTY;
    }

    private boolean areKeysActive(ServerPlayer player) {
        return !this.eliminated && this.bait != null && !this.bait.isRemoved() && !rodStack(player).isEmpty();
    }

    boolean isMovementLocked() {
        return true;
    }

    private void keepSeated(ServerPlayer player) {
        Entity vehicle = player.getVehicle();
        if (vehicle instanceof AsientoEntity asiento && asiento.blockPosition().equals(this.seat)) {
            return;
        }
        if (!(this.level.getBlockState(this.seat).getBlock() instanceof SillaBlock)) {
            return;
        }
        if (player.isPassenger()) {
            player.stopRiding();
        }
        AsientoEntity.sit(this.level, this.seat, player);
    }

    private String describeSeat() {
        return this.seat.getX() + " " + this.seat.getY() + " " + this.seat.getZ();
    }

    void onDisconnect(@Nullable ServerPlayer player) {
        this.offlineTicks = 0;
        this.graceWarned = false;
        this.releaseBait(null);
        this.hungerBar.removeAllPlayers();
        this.fishBar.removeAllPlayers();
        int seconds = GameConfig.RECONNECT_GRACE_TICKS / 20;
        String name = player == null ? "Un jugador" : player.getName().getString();
        GameManager.get().notifyAdmins(Component.literal(name + " se ha desconectado. ").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal("Su partida (silla " + this.describeSeat() + ") queda congelada " + seconds + "s.").withStyle(ChatFormatting.GRAY)));
    }

    void onReconnect(ServerPlayer player) {
        this.offlineTicks = -1;
        this.graceWarned = false;
        this.attachBars(player);
        this.refreshBars();
        this.keepSeated(player);
        this.stateDirty = true;
        this.syncIfChanged(player);
        GameManager.get().notifyAdmins(Component.literal(player.getName().getString() + " ha vuelto").withStyle(ChatFormatting.GREEN)
                .append(Component.literal(" \u00b7 silla " + this.describeSeat()).withStyle(ChatFormatting.GRAY)));
    }

    private void attachBars(ServerPlayer player) {
        if (this.eliminated || this.hungerBar.getPlayers().contains(player)) {
            return;
        }
        this.hungerBar.removeAllPlayers();
        this.fishBar.removeAllPlayers();
        this.hungerBar.addPlayer(player);
        this.fishBar.addPlayer(player);
    }

    private void refreshBars() {
        this.hungerBar.setProgress(Mth.clamp(this.hunger / GameConfig.HUNGER_MAX, 0.0f, 1.0f));
        this.fishBar.setProgress(Mth.clamp(this.fishProgress / GameConfig.FISH_MAX, 0.0f, 1.0f));
    }

    private void syncIfChanged(ServerPlayer player) {
        boolean keysActive = this.areKeysActive(player);
        if (!this.stateDirty && !this.keys.isDirty() && this.lastSent != null
                && this.lastSent.keysActive() == keysActive && this.lastSent.movementLocked() == this.isMovementLocked()) {
            return;
        }
        List<KeyView> views;
        if (keysActive) {
            List<KeyChallenge> active = this.keys.active();
            views = new ArrayList<>(active.size());
            for (KeyChallenge challenge : active) {
                views.add(new KeyView(challenge.letter(), challenge.x(), challenge.y()));
            }
        } else {
            views = List.of();
        }
        this.lastSent = new MinigameStatePacket(this.isMovementLocked(), keysActive, views);
        this.stateDirty = false;
        this.keys.clearDirty();
        ModNetwork.sendToPlayer(player, this.lastSent);
    }

    void dispose(@Nullable ServerPlayer player) {
        this.hungerBar.removeAllPlayers();
        this.fishBar.removeAllPlayers();
        this.keys.clear();
        this.releaseBait(player);
        this.dying = false;
        this.surfaceAnimTicksLeft = 0;
        FocaEntity foca = this.foca();
        if (foca != null && foca.getAnimState() != FocaEntity.AnimState.MURIENDO && foca.getAnimState() != FocaEntity.AnimState.IDLE_DEATH) {
            this.updateFocaAnim(FocaEntity.AnimState.REPOSO);
        }
        stopAlert(player);
    }

    private void keepSeatedUnlessDying(ServerPlayer player) {
        if (!this.dying) {
            this.keepSeated(player);
            return;
        }
        this.releaseBait(player);
        if (this.deathAnimTicksLeft == 130) {
            player.kill();
            return;
        }
        if (this.deathAnimTicksLeft > 130) {
            this.keepSeated(player);
        }
    }

    private static float scaledPress(KeyBoard keyBoard, char letter, int sessionTick) {
        return keyBoard.press(letter, sessionTick) * GameConfig.fishPerPress() / 6.67f;
    }

    private void updateFishingAndDrain(ServerPlayer player) {
        if (this.fishProgress > 0.0f && rodStack(player).isEmpty()) {
            this.fishProgress = Math.max(this.fishProgress - 5.0f, 0.0f);
            this.stateDirty = true;
        }
        this.updateFishingState(player);
    }

    enum Phase {
        SEAL_AWAY,
        SEAL_PRESENT
    }
}
