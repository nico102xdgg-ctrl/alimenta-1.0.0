package geko.alimentabestia;

import geko.alimentabestia.item.CanaItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Caja de canas: da una cana al hacer click derecho (si el pickup esta activado) y programa el sonido de muerte. */
public final class CanasBox {
    private static final int KILL_SOUND_DELAY_TICKS = 100;

    public static volatile boolean pickup = true;

    private static final List<Pending> PENDING = new ArrayList<>();
    private static long now = 0L;

    private CanasBox() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ++now;
        if (PENDING.isEmpty()) {
            return;
        }
        Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            Pending pending = it.next();
            if (pending.due > now) {
                continue;
            }
            it.remove();
            playKillSound(pending.level, pending.pos);
        }
    }

    public static void killSound(ServerLevel level, BlockPos pos) {
        PENDING.add(new Pending(level, pos, now + KILL_SOUND_DELAY_TICKS));
    }

    private static void playKillSound(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                ModSounds.EAT_BEAST.get(), SoundSource.HOSTILE, 2.0f, 1.0f);
    }

    private static boolean hasRod(Player player) {
        Inventory inv = player.getInventory();
        int size = inv.getContainerSize();
        for (int i = 0; i < size; ++i) {
            ItemStack stack = inv.getItem(i);
            if (stack != null && !stack.isEmpty() && stack.getItem() instanceof CanaItem) {
                return true;
            }
        }
        return false;
    }

    public static void use(Player player, Level level, BlockPos pos, Item item, SoundEvent sound) {
        if (!pickup) {
            player.displayClientMessage(Component.literal("La caja de canas esta desactivada."), true);
            return;
        }
        if (hasRod(player)) {
            player.displayClientMessage(Component.literal("Ya tienes una ca\u00f1a."), true);
            return;
        }
        player.getInventory().add(new ItemStack(item));
        level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, 3.0f, 1.0f);
    }

    private record Pending(ServerLevel level, BlockPos pos, long due) {
    }
}
