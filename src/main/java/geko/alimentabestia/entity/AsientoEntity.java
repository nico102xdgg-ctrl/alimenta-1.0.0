package geko.alimentabestia.entity;

import geko.alimentabestia.ModEntities;
import geko.alimentabestia.block.SillaBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;

/** Entidad invisible sobre la silla donde se sienta el jugador. */
public class AsientoEntity extends Entity {
    private static final double SEAT_HEIGHT = 0.3;

    public AsientoEntity(EntityType<? extends AsientoEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noPhysics = true;
    }

    public static boolean sit(Level level, BlockPos pos, Player player) {
        if (player.isPassenger()) {
            return false;
        }
        AsientoEntity asiento = existing(level, pos);
        if (asiento != null && asiento.isVehicle()) {
            return false;
        }
        if (asiento == null) {
            asiento = new AsientoEntity(ModEntities.ASIENTO.get(), level);
            asiento.setPos(pos.getX() + 0.5, pos.getY() + SEAT_HEIGHT, pos.getZ() + 0.5);
            level.addFreshEntity(asiento);
        }
        return player.startRiding(asiento, true);
    }

    public static boolean isOccupied(Level level, BlockPos pos) {
        AsientoEntity asiento = existing(level, pos);
        return asiento != null && asiento.isVehicle();
    }

    @Nullable
    public static Player sitter(Level level, BlockPos pos) {
        AsientoEntity asiento = existing(level, pos);
        if (asiento != null && asiento.getFirstPassenger() instanceof Player player) {
            return player;
        }
        return null;
    }

    @Nullable
    private static AsientoEntity existing(Level level, BlockPos pos) {
        List<AsientoEntity> asientos = level.getEntitiesOfClass(AsientoEntity.class, new AABB(pos), a -> !a.isRemoved());
        return asientos.isEmpty() ? null : asientos.get(0);
    }

    /**
     * En 1.20.1 la altura del pasajero = y del vehiculo + este valor + el offset propio del jugador (-0.35).
     * Con 0.35 el jugador queda justo a la altura de la entidad, como en la version Fabric 1.21.
     */
    @Override
    public double getPassengersRidingOffset() {
        return 0.35;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return new Vec3(this.getX(), this.blockPosition().getY() + 1.0, this.getZ());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (!(this.level().getBlockState(this.blockPosition()).getBlock() instanceof SillaBlock)) {
            this.ejectPassengers();
            this.discard();
            return;
        }
        if (!this.isVehicle()) {
            this.discard();
        }
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
