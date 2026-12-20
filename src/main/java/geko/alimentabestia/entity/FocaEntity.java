package geko.alimentabestia.entity;

import geko.alimentabestia.CorpseHooks;
import geko.alimentabestia.game.AlimentaHooks;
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
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class FocaEntity extends Mob implements GeoEntity {
    private static final EntityDataAccessor<Byte> DATA_ANIM_STATE = SynchedEntityData.defineId(FocaEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<String> DATA_OWNER = SynchedEntityData.defineId(FocaEntity.class, EntityDataSerializers.STRING);

    private static final RawAnimation NADANDO = RawAnimation.begin().thenLoop("beast.idle");
    private static final RawAnimation PEDIR = RawAnimation.begin().thenLoop("beast.hungry");
    private static final RawAnimation COMIENDO = RawAnimation.begin().thenPlay("beast.eat").thenLoop("beast.idle");
    private static final RawAnimation MURIENDO = RawAnimation.begin().thenPlay("beast.kill").thenLoop("beast.idle_death_player");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int focaId;

    public FocaEntity(EntityType<? extends FocaEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setInvulnerable(true);
        this.noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0);
    }

    public void setFocaId(int focaId) {
        this.focaId = focaId;
    }

    public int getFocaId() {
        return this.focaId;
    }

    public AnimState getAnimState() {
        return AnimState.values()[this.entityData.get(DATA_ANIM_STATE)];
    }

    public void setAnimState(AnimState animState) {
        AnimState state = CorpseHooks.filterState(this, animState);
        if (this.getAnimState() != state) {
            this.entityData.set(DATA_ANIM_STATE, (byte) state.ordinal());
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ANIM_STATE, (byte) AnimState.REPOSO.ordinal());
        this.entityData.define(DATA_OWNER, "");
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(2.0, 0.5, 3.0);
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
        this.focaId = tag.getInt("FocaId");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FocaId", this.focaId);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "foca", 0, state -> {
            RawAnimation animation = switch (this.getAnimState()) {
                case NADANDO -> NADANDO;
                case PEDIR -> PEDIR;
                case COMIENDO -> COMIENDO;
                case MURIENDO -> MURIENDO;
                default -> AlimentaHooks.pick(this);
            };
            return state.setAndContinue(animation);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public String ownerString() {
        return this.entityData.get(DATA_OWNER);
    }

    public void setOwnerString(String owner) {
        this.entityData.set(DATA_OWNER, owner);
    }

    public enum AnimState {
        NADANDO,
        PEDIR,
        COMIENDO,
        MURIENDO,
        REPOSO,
        PRE_HUNGRY,
        IDLE_DEATH
    }
}
