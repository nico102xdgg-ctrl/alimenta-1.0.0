package geko.alimentabestia.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/** Cadaver del jugador (o su traje) que la foca se come. */
public class CorpseEntity extends Mob implements GeoEntity {
    public static final int KIND_PLAYER = 0;
    public static final int KIND_SUIT = 1;
    public static final int STATE_KILL = 0;
    public static final int STATE_MOUTH = 1;
    public static final int KILL_TICKS = 530;

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<String> DATA_OWNER = SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.STRING);

    private static final RawAnimation PLAYER_KILL = RawAnimation.begin().thenPlay("corpse.beast_ki").thenLoop("corpse.beast_mouth");
    private static final RawAnimation PLAYER_MOUTH = RawAnimation.begin().thenLoop("corpse.beast_mouth");
    private static final RawAnimation SUIT_KILL = RawAnimation.begin().thenPlay("traje.beast_ki").thenLoop("traje.beast_mouth");
    private static final RawAnimation SUIT_MOUTH = RawAnimation.begin().thenLoop("traje.beast_mouth");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private String focaUuid = "";
    private int killTicks;
    private String ownerCacheKey;
    private UUID ownerCache;

    public CorpseEntity(EntityType<? extends CorpseEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setInvulnerable(true);
        this.noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0);
    }

    public void init(int kind, String owner, String foca) {
        this.entityData.set(DATA_KIND, (byte) kind);
        this.entityData.set(DATA_STATE, (byte) 0);
        this.entityData.set(DATA_OWNER, owner == null ? "" : owner);
        this.focaUuid = foca == null ? "" : foca;
        this.killTicks = 0;
    }

    public int kind() {
        return this.entityData.get(DATA_KIND);
    }

    public int state() {
        return this.entityData.get(DATA_STATE);
    }

    public void setState(int state) {
        if (this.state() != state) {
            this.entityData.set(DATA_STATE, (byte) state);
        }
    }

    public String ownerString() {
        return this.entityData.get(DATA_OWNER);
    }

    public UUID ownerUuid() {
        String owner = this.ownerString();
        if (!owner.equals(this.ownerCacheKey)) {
            this.ownerCacheKey = owner;
            try {
                this.ownerCache = owner.isEmpty() ? null : UUID.fromString(owner);
            } catch (IllegalArgumentException e) {
                this.ownerCache = null;
            }
        }
        return this.ownerCache;
    }

    public String focaUuid() {
        return this.focaUuid;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_KIND, (byte) 0);
        this.entityData.define(DATA_STATE, (byte) 0);
        this.entityData.define(DATA_OWNER, "");
    }

    @Override
    public void tick() {
        super.tick();
        if (this.state() == STATE_KILL && ++this.killTicks >= KILL_TICKS) {
            this.setState(STATE_MOUTH);
        }
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(32.0, 12.0, 32.0);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void travel(Vec3 movement) {
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_KIND, (byte) tag.getInt("CorpseKind"));
        this.entityData.set(DATA_STATE, (byte) tag.getInt("CorpseState"));
        this.entityData.set(DATA_OWNER, tag.getString("CorpseOwner"));
        this.focaUuid = tag.getString("CorpseFoca");
        this.killTicks = tag.getInt("CorpseKillTicks");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("CorpseKind", this.kind());
        tag.putInt("CorpseState", this.state());
        tag.putString("CorpseOwner", this.ownerString());
        tag.putString("CorpseFoca", this.focaUuid);
        tag.putInt("CorpseKillTicks", this.killTicks);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "corpse", 0, state -> {
            boolean suit = this.kind() == KIND_SUIT;
            boolean killing = this.state() == STATE_KILL;
            RawAnimation animation = suit ? (killing ? SUIT_KILL : SUIT_MOUTH) : (killing ? PLAYER_KILL : PLAYER_MOUTH);
            return state.setAndContinue(animation);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
