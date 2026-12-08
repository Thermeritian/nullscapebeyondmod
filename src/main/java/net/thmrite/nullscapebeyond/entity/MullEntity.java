package net.thmrite.nullscapebeyond.entity;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.entity.ai.MullGoals;
import net.thmrite.nullscapebeyond.registry.ModEntities;
import net.thmrite.nullscapebeyond.registry.ModItems;
import net.thmrite.nullscapebeyond.registry.ModSounds;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Mull: cow-like herbivore. Never hostile: when aggravated it shoves (launches things 4 blocks up, no damage) and runs away.
 * Eats grass (sheep style), drinks from water, can lose and regrow its two horns.
 */
public class MullEntity extends Animal implements GeoEntity {

    public enum Action { NONE, EAT, DRINK, SHOVE }

    // ------------------------------------------------------------------ tuning
    public static final int SHOVE_TICKS = 12;                 // shove animation = 0.58 s
    public static final int SHOVE_IMPACT_TICK = 7;            // tick of the animation where the horn connects (tune to your animation)
    public static final int EAT_TICKS = 83;                   // eat animation = 4.12 s
    public static final int EAT_BITE_TICK = 40;               // ticks after the start where the head reaches the ground / water
    private static final double SHOVE_UP = 0.75D;             // launch speed, about 4 blocks of height
    private static final double SHOVE_PUSH = 0.25D;           // small horizontal push away from the mull
    private static final float HORN_SNAP_CHANCE = 0.5F;       // when a shove hits a raised shield
    private static final int HORN_REGROW_TICKS = 20 * 60 * 10; // one horn back every 10 minutes
    private static final double WITNESS_RADIUS = 14.0D;

    public static final TagKey<Item> FOOD_TAG = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "mull_food"));

    private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(MullEntity.class, EntityDataSerializers.INT);
    /** bit 0 = Left_Horn, bit 1 = Right_Horn */
    private static final EntityDataAccessor<Integer> DATA_HORNS = SynchedEntityData.defineId(MullEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ANIM_SHOVE = RawAnimation.begin().thenPlay("shove");
    private static final RawAnimation ANIM_EAT = RawAnimation.begin().thenPlay("eat");   // also used for drinking

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private int shoveCooldown;
    private int eatCooldown = 200;
    private int drinkCooldown = 400;
    private int hornRegrow;
    private int fleeTicks;
    @Nullable private Entity fleeFrom;
    @Nullable private LivingEntity shoveTarget;
    private boolean duel;           // true = shoving another Mull (no knockback)

    public MullEntity(EntityType<? extends MullEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.2D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MullGoals.FleeGoal(this));
        this.goalSelector.addGoal(1, new MullGoals.ShoveGoal(this));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.25D, this::isFood, false));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.25D));
        this.goalSelector.addGoal(5, new MullGoals.DrinkWaterGoal(this));
        this.goalSelector.addGoal(5, new MullGoals.EatGrassGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACTION, 0);
        builder.define(DATA_HORNS, 3);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Horns", this.entityData.get(DATA_HORNS));
        tag.putInt("HornRegrow", hornRegrow);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Horns")) this.entityData.set(DATA_HORNS, tag.getInt("Horns") & 3);
        hornRegrow = tag.getInt("HornRegrow");
    }

    // ------------------------------------------------------------------ state accessors
    public Action getAction() { return Action.values()[Mth.clamp(this.entityData.get(DATA_ACTION), 0, 3)]; }
    public void setAction(Action a) { this.entityData.set(DATA_ACTION, a.ordinal()); }
    public boolean hasLeftHorn() { return (this.entityData.get(DATA_HORNS) & 1) != 0; }
    public boolean hasRightHorn() { return (this.entityData.get(DATA_HORNS) & 2) != 0; }

    public int getEatCooldown() { return eatCooldown; }
    public void setEatCooldown(int v) { eatCooldown = v; }
    public int getDrinkCooldown() { return drinkCooldown; }
    public void setDrinkCooldown(int v) { drinkCooldown = v; }
    public int getFleeTicks() { return fleeTicks; }
    @Nullable public Entity getFleeFrom() { return fleeFrom; }
    @Nullable public LivingEntity getShoveTarget() { return shoveTarget; }
    public boolean isDuel() { return duel; }

    public void startFleeing(@Nullable Entity from, int ticks) {
        this.fleeFrom = from;
        this.fleeTicks = Math.max(this.fleeTicks, ticks);
    }

    // ------------------------------------------------------------------ tick
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;

        if (shoveCooldown > 0) shoveCooldown--;
        if (eatCooldown > 0) eatCooldown--;
        if (drinkCooldown > 0) drinkCooldown--;
        if (fleeTicks > 0 && --fleeTicks == 0) fleeFrom = null;

        // horns grow back one at a time
        int horns = this.entityData.get(DATA_HORNS);
        if (horns != 3 && ++hornRegrow >= HORN_REGROW_TICKS) {
            hornRegrow = 0;
            this.entityData.set(DATA_HORNS, horns | (hasLeftHorn() ? 2 : 1));
        }

        // rare territorial duel with a neighbour (no knockback, but everybody who sees it gets spooked)
        if (!isBaby() && shoveTarget == null && getAction() == Action.NONE && shoveCooldown <= 0 && fleeTicks <= 0
                && !isInLove() && this.random.nextInt(6000) == 0) {
            List<MullEntity> near = level().getEntitiesOfClass(MullEntity.class, getBoundingBox().inflate(6.0D),
                    m -> m != this && !m.isBaby() && m.getAction() == Action.NONE && m.fleeTicks <= 0 && hasLineOfSight(m));
            if (!near.isEmpty()) {
                shoveTarget = near.get(this.random.nextInt(near.size()));
                duel = true;
            }
        }
    }

    // ------------------------------------------------------------------ aggravation
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) return false;
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive()) {
            Entity attacker = source.getEntity();
            if (attacker instanceof LivingEntity le && le != this) {
                if (!isBaby() && shoveCooldown <= 0 && distanceToSqr(le) < 12.0D * 12.0D) {
                    shoveTarget = le;
                    duel = false;
                } else {
                    startFleeing(le, 100);
                }
            } else {
                startFleeing(null, 60);
            }
        }
        return hurt;
    }

    // ------------------------------------------------------------------ shove (called by ShoveGoal)
    public void beginShove(LivingEntity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        setYRot(yaw);
        this.yBodyRot = yaw;
        setYHeadRot(yaw);
        setAction(Action.SHOVE);
    }

    public void doShoveImpact(LivingEntity target) {
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, getSoundSource(), 1.0F, 0.8F);
        if (!duel) {
            if (target instanceof Player p && isBlockedByShield(p)) {
                level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SHIELD_BLOCK, p.getSoundSource(), 1.0F, 1.0F);
                if (this.random.nextFloat() < HORN_SNAP_CHANCE) snapHorn();
            } else {
                Vec3 away = target.position().subtract(position());
                Vec3 push = new Vec3(away.x, 0.0D, away.z);
                push = push.lengthSqr() > 1.0E-4D ? push.normalize().scale(SHOVE_PUSH) : Vec3.ZERO;
                target.setDeltaMovement(push.x, SHOVE_UP, push.z);
                target.hurtMarked = true;   // syncs the new velocity to players
                target.hasImpulse = true;
            }
        }
        // anyone who sees it runs away
        for (MullEntity m : level().getEntitiesOfClass(MullEntity.class, getBoundingBox().inflate(WITNESS_RADIUS), m -> m != this && m.hasLineOfSight(this))) {
            m.startFleeing(this, 80);
        }
    }

    public void finishShove(LivingEntity target) {
        setAction(Action.NONE);
        shoveCooldown = duel ? 20 * 30 : 20 * 10;
        shoveTarget = null;
        duel = false;
        startFleeing(target, 100);
    }

    public void abortShove(@Nullable LivingEntity from) {
        setAction(Action.NONE);
        shoveTarget = null;
        duel = false;
        if (from != null) startFleeing(from, 100);
    }

    /** Same geometry as vanilla: the shield only works if the attacker is in front of the player. */
    private boolean isBlockedByShield(Player p) {
        if (!p.isBlocking()) return false;
        Vec3 view = p.getViewVector(1.0F);
        Vec3 view2d = new Vec3(view.x, 0.0D, view.z);
        Vec3 toMull = position().subtract(p.position());
        Vec3 toMull2d = new Vec3(toMull.x, 0.0D, toMull.z);
        if (view2d.lengthSqr() < 1.0E-6D || toMull2d.lengthSqr() < 1.0E-6D) return true;
        return toMull2d.normalize().dot(view2d.normalize()) > 0.0D;
    }

    private void snapHorn() {
        int mask = this.entityData.get(DATA_HORNS);
        if (mask == 0) return;
        int bit;
        if (mask == 3) bit = this.random.nextBoolean() ? 1 : 2;
        else bit = mask;
        this.entityData.set(DATA_HORNS, mask & ~bit);
        hornRegrow = 0;
        playSound(SoundEvents.GOAT_RAM_IMPACT, 1.0F, 1.0F);
        ItemEntityHelper.dropHorn(this);
    }

    /** tiny helper so the drop code stays out of the way */
    private static final class ItemEntityHelper {
        static void dropHorn(MullEntity mull) {
            var item = mull.spawnAtLocation(new ItemStack(ModItems.MULL_HORN.get()), mull.getBbHeight() * 0.8F);
            if (item != null) item.setDeltaMovement(item.getDeltaMovement().add((mull.getRandom().nextFloat() - 0.5F) * 0.2F, 0.15D, (mull.getRandom().nextFloat() - 0.5F) * 0.2F));
        }
    }

    /** Called by the eating goal: lambs grow up faster, like sheep. */
    public void ate() {
        if (isBaby()) ageUp(60);
    }

    // ------------------------------------------------------------------ sounds
    @Nullable @Override protected SoundEvent getAmbientSound() { return ModSounds.MULL_IDLE.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource src) { return ModSounds.MULL_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.MULL_DEATH.get(); }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(ModSounds.MULL_STEP.get(), 0.15F, 1.0F); }

    // ------------------------------------------------------------------ breeding
    @Override public boolean isFood(ItemStack stack) { return stack.is(FOOD_TAG); }

    @Nullable @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return ModEntities.MULL.get().create(level);
    }

    // ------------------------------------------------------------------ GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, this::predicate));
    }

    private PlayState predicate(AnimationState<MullEntity> state) {
        switch (getAction()) {
            case SHOVE: return state.setAndContinue(ANIM_SHOVE);
            case EAT:
            case DRINK: return state.setAndContinue(ANIM_EAT);
            default: break;
        }
        return state.setAndContinue(state.isMoving() ? ANIM_WALK : ANIM_IDLE);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
