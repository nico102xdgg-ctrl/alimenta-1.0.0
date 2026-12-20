package geko.alimentabestia.game;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Enlaces silla -> foca, guardados por dimension. */
public class SeatLinks extends SavedData {
    private static final String FILE_NAME = "geko_alimentabestia_asientos";
    private static final String TAG_LINKS = "Enlaces";
    private static final String TAG_SEAT = "Silla";
    private static final String TAG_FOCA = "Foca";
    private static final String TAG_NEXT_ID = "SiguienteIdFoca";

    private final Map<BlockPos, UUID> links = new HashMap<>();
    private int nextFocaId = 1;

    public static SeatLinks get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(SeatLinks::load, SeatLinks::new, FILE_NAME);
    }

    private static SeatLinks load(CompoundTag tag) {
        SeatLinks data = new SeatLinks();
        ListTag list = tag.getList(TAG_LINKS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); ++i) {
            CompoundTag entry = list.getCompound(i);
            if (!entry.hasUUID(TAG_FOCA)) {
                continue;
            }
            data.links.put(BlockPos.of(entry.getLong(TAG_SEAT)), entry.getUUID(TAG_FOCA));
        }
        data.nextFocaId = Math.max(1, tag.getInt(TAG_NEXT_ID));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<BlockPos, UUID> entry : this.links.entrySet()) {
            CompoundTag compound = new CompoundTag();
            compound.putLong(TAG_SEAT, entry.getKey().asLong());
            compound.putUUID(TAG_FOCA, entry.getValue());
            list.add(compound);
        }
        tag.put(TAG_LINKS, list);
        tag.putInt(TAG_NEXT_ID, this.nextFocaId);
        return tag;
    }

    public int takeFocaId() {
        int id = this.nextFocaId++;
        this.setDirty();
        return id;
    }

    public void link(BlockPos seat, UUID foca) {
        this.links.put(seat.immutable(), foca);
        this.setDirty();
    }

    public boolean unlink(BlockPos seat) {
        boolean removed = this.links.remove(seat) != null;
        if (removed) {
            this.setDirty();
        }
        return removed;
    }

    @Nullable
    public UUID focaAt(BlockPos seat) {
        return this.links.get(seat);
    }

    @Nullable
    public BlockPos seatOf(UUID foca) {
        for (Map.Entry<BlockPos, UUID> entry : this.links.entrySet()) {
            if (entry.getValue().equals(foca)) {
                return entry.getKey();
            }
        }
        return null;
    }
}
