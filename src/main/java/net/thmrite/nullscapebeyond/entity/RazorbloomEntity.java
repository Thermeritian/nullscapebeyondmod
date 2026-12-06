package net.thmrite.nullscapebeyond.entity;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.EventHooks;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.client.entity.RazorbloomClient;
import net.thmrite.nullscapebeyond.entity.ai.RazorbloomGoals;
import net.thmrite.nullscapebeyond.registry.ModParticles;
import net.thmrite.nullscapebeyond.registry.ModSounds;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;


public class RazorbloomEntity extends TamableAnimal implements GeoEntity, FlyingAnimal {

    public enum Stage { NONE, PERCHING, AGITATED, SCREAMING }

    //stats
    public static final int AGITATED_TICKS = 100;            // 5 s shaking wings before screaming
    public static final int SCREAM_TICKS = 300;              // 15 s (same length as razorbloom_yell.ogg)
    private static final float SCREAM_CHANCE = 0.5F;         // wild: chance to scream instead of just leaving
    private static final int PERCH_MIN_TICKS = 20 * 30;
    private static final int PERCH_MAX_TICKS = 20 * 90;
    private static final int NAUSEA_FIRST_AT = 100;          // ticks into the scream
    private static final int NAUSEA_REPEAT_AT = 200;
    private static final int NAUSEA_DURATION = 120;
    private static final double ALERT_RADIUS = 32.0D;
    private static final double ALARM_RADIUS = 24.0D;
    private static final int JUMPS_TO_DISLODGE = 8;
    private static final int JUMP_WINDOW = 80;
    public static final float KNOCKBACK_TO_DISLODGE = 0.6F;  // vanilla melee = 0.4, sprint hit ~0.9
    private static final float SAVE_MIN_FALL = 4.0F;        // blocks fallen before the emergency flap
    private static final double SAVE_GROUND_DIST = 8.0D;     // flap only when ground is this close below
    private static final int SAVE_COOLDOWN = 20 * 1;
    private static final float LOW_HEALTH = 4.0F;            // 2 hearts (or 20% of max health, whichever is higher)
    private static final int WARNING_COOLDOWN = 20 * 60;
    private static final float HEAD_SINK = 0.05F;            // positive = bird sits lower on the head

    //stats 2
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0D)
                .add(Attributes.FLYING_SPEED, 0.9)
                .add(Attributes.MOVEMENT_SPEED, 0.3D);
    }

    public static final TagKey<Item> FOOD_TAG = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "razorbloom_food"));

    private static final EntityDataAccessor<Integer> DATA_STAGE = SynchedEntityData.defineId(RazorbloomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_WARNING = SynchedEntityData.defineId(RazorbloomEntity.class, EntityDataSerializers.BOOLEAN);

    /** Server-side registry of birds currently screaming (cheap lookup for the scare goal). */
    private static final Set<RazorbloomEntity> ACTIVE_SCREAMERS = ConcurrentHashMap.newKeySet();

    public static Set<RazorbloomEntity> activeScreamers() {
        ACTIVE_SCREAMERS.removeIf(Entity::isRemoved);
        return ACTIVE_SCREAMERS;
    }

    // ------------------------------------------------------------------ animations (names must match the keys in razorbloom.animation.json)
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ANIM_FLY = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation ANIM_GLIDE = RawAnimation.begin().thenLoop("glide");
    private static final RawAnimation ANIM_SCREAM = RawAnimation.begin().thenLoop("scream");
    private static final RawAnimation ANIM_SIT = RawAnimation.begin().thenLoop("sit");        // ONLY for a tamed bird told to sit
    private static final RawAnimation ANIM_WARNING = RawAnimation.begin().thenLoop("warning"); // agitated: "about to scream" tell
    private static final RawAnimation ANIM_SAVE = RawAnimation.begin().thenPlay("save");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // ------------------------------------------------------------------ state
    private int stageTicks;           // both sides
    private int perchTicksLeft;
    private int perchCooldown = 200;
    private int ownerLandCooldown;
    private int saveCooldown;
    private int saveProtectTicks;
    private int saveFlaps;
    private int warningCooldown;
    private int alarmImmunity;
    private int jumpCount;
    private int jumpWindow;
    private int flapTimer;
    private int fleeTicks;
    @Nullable private Vec3 fleeTarget;
    @Nullable private ServerPlayer lastCarrier;

    public RazorbloomEntity(EntityType<? extends RazorbloomEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 10, false);
        this.setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
        this.setPathfindingMalus(PathType.DAMAGE_FIRE, -1.0F);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new RazorbloomGoals.FlyToPointGoal(this));
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new RazorbloomGoals.LandOnOwnersHeadGoal(this));
        this.goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.0D, 5.0F, 1.0F));
        this.goalSelector.addGoal(4, new RazorbloomGoals.PerchOnPlayerGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0D) {
            @Override public boolean canUse() { return !RazorbloomEntity.this.isPassenger() && super.canUse(); }
        });
        this.goalSelector.addGoal(6, new RazorbloomGoals.LookAtNearbyEntityGoal(this, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STAGE, 0);
        builder.define(DATA_WARNING, false);
    }

    // ------------------------------------------------------------------ stage helpers
    public Stage getStage() { return Stage.values()[Mth.clamp(this.entityData.get(DATA_STAGE), 0, 3)]; }
    public boolean isScreaming() { return getStage() == Stage.SCREAMING; }
    public boolean isWarningScream() { return this.entityData.get(DATA_WARNING); }

    private void setStage(Stage stage) {
        this.entityData.set(DATA_STAGE, stage.ordinal());
        this.stageTicks = 0;
        if (stage == Stage.SCREAMING) ACTIVE_SCREAMERS.add(this); else ACTIVE_SCREAMERS.remove(this);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STAGE.equals(key)) {
            this.stageTicks = 0;
            if (this.level().isClientSide && getStage() == Stage.SCREAMING) {
                RazorbloomClient.startYell(this); // client only, follows the bird until it stops screaming
            }
        }
    }

    /** Animation speed: scream (and agitation) get progressively faster. */
    public double getAnimSpeed() {
        return switch (getStage()) {
            case SCREAMING -> 1.0D + 1.6D * Math.min(1.0D, this.stageTicks / (double) SCREAM_TICKS);
            default -> 1.0D;
        };
    }

    // getters for the goals
    public int getPerchCooldown() { return perchCooldown; }
    public void setPerchCooldown(int v) { perchCooldown = v; }
    public int getOwnerLandCooldown() { return ownerLandCooldown; }
    public int getFleeTicks() { return fleeTicks; }
    public void tickFlee() { if (fleeTicks > 0) fleeTicks--; }
    @Nullable public Vec3 getFleeTarget() { return fleeTarget; }

    @Override
    public boolean isFlying() { return !this.isPassenger() && !this.onGround(); }

    // ------------------------------------------------------------------ fluids (any modded fluid under these tags counts)
    private static final TagKey<Fluid> C_WATER = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "water"));
    private static final TagKey<Fluid> C_LAVA = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "lava"));

    public static boolean isWaterLike(FluidState fs) {
        return fs.is(FluidTags.WATER) || fs.is(C_WATER);
    }

    public static boolean isLiquid(FluidState fs) {
        return !fs.isEmpty() && (isWaterLike(fs) || fs.is(FluidTags.LAVA) || fs.is(C_LAVA));
    }

    /** True if the entity's feet, body or eyes are inside a fluid tagged minecraft:water, c:water, minecraft:lava or c:lava. */
    public static boolean isInAnyLiquid(Entity e) {
        if (e.isInWater() || e.isInLava()) return true;   // vanilla fast path
        Level level = e.level();
        double[] heights = { 0.05D, e.getBbHeight() * 0.5D, e.getEyeHeight() };
        for (double h : heights) {
            BlockPos pos = BlockPos.containing(e.getX(), e.getY() + h, e.getZ());
            FluidState fs = level.getFluidState(pos);
            if (isLiquid(fs) && pos.getY() + fs.getHeight(level, pos) >= e.getY() + h) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ tick
    @Override
    public void tick() {
        super.tick();
        this.stageTicks++;
        if (!this.level().isClientSide) serverTick();
    }

    private void serverTick() {
        if (perchCooldown > 0) perchCooldown--;
        if (ownerLandCooldown > 0) ownerLandCooldown--;
        if (saveCooldown > 0) saveCooldown--;
        if (warningCooldown > 0) warningCooldown--;
        if (alarmImmunity > 0) alarmImmunity--;
        if (jumpWindow > 0 && --jumpWindow == 0) jumpCount = 0;
        if (saveFlaps > 0 && this.tickCount % 4 == 0) { playFlap(1.3F); saveFlaps--; }

        if (getVehicle() instanceof Player carrier) tickPerched(carrier); else tickFree();
        syncCarrier();

        if (isTame() && getOwner() instanceof ServerPlayer owner && owner.level() == this.level()) tickOwnerSupport(owner);

        tickFlapSound();
    }

    /**
     * Vanilla never sends a player the passenger list of THEMSELVES (a player's own tracker only broadcasts to
     * other players), so the carrier's client would not know the bird is riding it: the bird froze in place and played
     * the flying animation. We send the packet to the carrier ourselves whenever it changes (and periodically as a safety net).
     */
    private void syncCarrier() {
        ServerPlayer current = getVehicle() instanceof ServerPlayer sp ? sp : null;
        if (current != lastCarrier) {
            if (lastCarrier != null && !lastCarrier.hasDisconnected()) lastCarrier.connection.send(new ClientboundSetPassengersPacket(lastCarrier));
            if (current != null) current.connection.send(new ClientboundSetPassengersPacket(current));
            lastCarrier = current;
        } else if (current != null && this.tickCount % 40 == 0) {
            current.connection.send(new ClientboundSetPassengersPacket(current));
        }
    }

    private void tickFree() {
        switch (getStage()) {
            case PERCHING -> setStage(Stage.NONE);   // lost the carrier
            case AGITATED -> {                        // alarmed while flying around: no scream, just nervous
                if (this.stageTicks % 25 == 0) warningSing();
                if (this.stageTicks >= AGITATED_TICKS) setStage(Stage.NONE);
            }
            case SCREAMING -> { if (!isWarningScream()) setStage(Stage.NONE); }
            default -> { }
        }
    }

    private void tickPerched(Player carrier) {
        boolean mine = isTame() && isOwnedBy(carrier);
        if (isTame() && !mine) { stopRiding(); return; }

        if (!carrier.isAlive() || carrier.isSpectator() || isInAnyLiquid(carrier) || carrier.isFallFlying()
                || carrier.isSleeping() || (mine && isOrderedToSit())) {
            if (mine) { stopRiding(); ownerLandCooldown = 60; } else flyAway();
            return;
        }
        if (getStage() == Stage.NONE) beginPerch();

        if (mine) {
            // tamed birds stay on the head indefinitely
            if (getStage() == Stage.AGITATED || (getStage() == Stage.SCREAMING && !isWarningScream())) setStage(Stage.PERCHING);
            return;
        }
        switch (getStage()) {
            case PERCHING -> {
                if (--perchTicksLeft <= 0) {
                    if (this.random.nextFloat() < SCREAM_CHANCE) setStage(Stage.AGITATED); else flyAway();
                }
            }
            case AGITATED -> {
                if (this.stageTicks % 25 == 0) warningSing();
                if (this.stageTicks >= AGITATED_TICKS) startScream();
            }
            case SCREAMING -> tickWildScream(carrier);
            default -> beginPerch();
        }
    }

    private void beginPerch() {
        setStage(Stage.PERCHING);
        perchTicksLeft = PERCH_MIN_TICKS + this.random.nextInt(PERCH_MAX_TICKS - PERCH_MIN_TICKS);
    }

    public boolean landOn(Player player) {
        if (!this.startRiding(player, true)) return false;
        beginPerch();
        playFlap(0.8F);
        return true;
    }

    // ------------------------------------------------------------------ wild scream
    private void startScream() {
        setStage(Stage.SCREAMING);
        featherBurst(28);
        alarmNearbyRazorblooms();
    }

    private void tickWildScream(Player carrier) {
        if (this.stageTicks % 20 == 0) { alertHostiles(carrier); alarmNearbyRazorblooms(); }
        if (this.stageTicks % 40 == 0) featherBurst(5);
        if (this.stageTicks == NAUSEA_FIRST_AT || this.stageTicks == NAUSEA_REPEAT_AT) {
            // 1.21.1 mojmap name; renamed to NAUSEA in later versions
            carrier.addEffect(new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_DURATION, 0, false, false, true));
        }
        if (this.stageTicks >= SCREAM_TICKS) flyAway();
    }

    private void alertHostiles(Player target) {
        if (target.isCreative() || target.isSpectator()) return;
        for (Mob m : this.level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(ALERT_RADIUS),
                e -> e instanceof Enemy && e.isAlive())) {
            if (m.getTarget() != target && m.canAttack(target)) m.setTarget(target);
            if (m.distanceToSqr(target) > 16.0D) m.getNavigation().moveTo(target.getX(), target.getY(), target.getZ(), 1.0D);
        }
    }

    private void alarmNearbyRazorblooms() {
        for (RazorbloomEntity other : this.level().getEntitiesOfClass(RazorbloomEntity.class, getBoundingBox().inflate(ALARM_RADIUS), e -> e != this)) {
            other.hearAlarm();
        }
    }

    /** Called by a screaming neighbour. Perched birds become agitated (and will scream too); free ones just get nervous. */
    public void hearAlarm() {
        if (this.level().isClientSide || isTame() || alarmImmunity > 0) return;
        if (isPassenger() && getStage() == Stage.PERCHING) { setStage(Stage.AGITATED); alarmImmunity = 600; }
        else if (!isPassenger() && getStage() == Stage.NONE) { setStage(Stage.AGITATED); alarmImmunity = 600; }
    }

    public boolean scaresMob(Mob mob) {
        if (mob == this || mob instanceof RazorbloomEntity || mob.getType().is(Tags.EntityTypes.BOSSES)) return false;
        if (mob instanceof TamableAnimal pet && pet.isTame() && getOwner() != null && pet.isOwnedBy(getOwner())) return false;
        if (isWarningScream()) return true;      // tamed warning: EVERY mob runs from the owner
        return !(mob instanceof Enemy);          // wild scream: only passive mobs panic (hostiles get alerted instead)
    }

    // ------------------------------------------------------------------ dislodging / leaving
    public void flyAway() { flyAway(null); }

    /** Wild bird leaves its perch / the scene. If {@code from} is given it flees directly away from it, farther and for longer. */
    public void flyAway(@Nullable Entity from) {
        stopRiding();
        setStage(Stage.NONE);
        this.entityData.set(DATA_WARNING, false);
        perchCooldown = 20 * 60 + this.random.nextInt(20 * 60);
        startFleeing(from, from != null ? 22.0D : 12.0D, from != null ? 100 : 60);
    }

    /** Picks a point away from {@code from} (random direction if null), a few blocks up, and gives the bird a take-off kick. */
    private void startFleeing(@Nullable Entity from, double distance, int ticks) {
        Vec3 dir = null;
        if (from != null) {
            Vec3 d = position().subtract(from.position());
            d = new Vec3(d.x, 0.0D, d.z);
            if (d.lengthSqr() > 1.0E-4D) {
                float jitter = (this.random.nextFloat() - 0.5F) * 1.0F;   // about +-30 degrees so it doesn't flee in a perfect line
                dir = d.normalize().yRot(jitter);
            }
        }
        if (dir == null) {
            float ang = this.random.nextFloat() * Mth.TWO_PI;
            dir = new Vec3(Mth.cos(ang), 0.0D, Mth.sin(ang));
        }
        fleeTarget = position().add(dir.scale(distance)).add(0.0D, 6 + this.random.nextInt(4), 0.0D);
        fleeTicks = ticks;
        setDeltaMovement(dir.x * 0.3D, 0.5D, dir.z * 0.3D);
        this.hasImpulse = true;
        playFlap(1.0F);
    }

    public void onCarrierJump() {
        if (isTame() || getStage() == Stage.NONE) return;
        jumpCount++;
        jumpWindow = JUMP_WINDOW;
        if (jumpCount >= JUMPS_TO_DISLODGE) { jumpCount = 0; flyAway(); }
    }

    public void onCarrierKnockback(float strength) {
        if (!isTame() && strength >= KNOCKBACK_TO_DISLODGE) flyAway();
    }

    public void onCarrierExploded() {
        if (!isTame()) flyAway();
    }

    // ------------------------------------------------------------------ tamed support
    private void tickOwnerSupport(ServerPlayer owner) {
        if (getVehicle() == owner) checkEmergencySave(owner);

        if (saveProtectTicks > 0) {
            saveProtectTicks--;
            owner.fallDistance = 0.0F;
            fleeTarget = owner.position().add(0.0D, 2.5D, 0.0D); // hover above the owner while they glide down
            fleeTicks = Math.max(fleeTicks, 2);
        }

        if (isWarningScream()) {
            tickWarning(owner);
        } else if (warningCooldown <= 0 && owner.isAlive() && !owner.isCreative() && !owner.isSpectator()
                && owner.getHealth() <= Math.max(LOW_HEALTH, owner.getMaxHealth() * 0.2F)
                && distanceToSqr(owner) < 32.0D * 32.0D) {
            startWarning();
        }
    }

    private void checkEmergencySave(ServerPlayer owner) {
        if (saveCooldown > 0 || owner.fallDistance < SAVE_MIN_FALL) return;
        if (owner.getAbilities().flying || owner.isFallFlying() || isInAnyLiquid(owner) || owner.hasEffect(MobEffects.SLOW_FALLING)) return;
        Vec3 from = owner.position();
        BlockHitResult hit = this.level().clip(new ClipContext(from, from.add(0.0D, -SAVE_GROUND_DIST, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, owner));
        if (hit.getType() != HitResult.Type.BLOCK) return;                                  // ground still too far
        if (isWaterLike(this.level().getFluidState(hit.getBlockPos()))) return;             // landing in water is safe (lava is not)
        performSave(owner);
    }

    private void performSave(ServerPlayer owner) {
        stopRiding();
        saveCooldown = SAVE_COOLDOWN;
        ownerLandCooldown = 100;
        saveFlaps = 5;
        saveProtectTicks = 80;
        triggerAnim("action", "save");
        Vec3 dm = owner.getDeltaMovement();
        owner.setDeltaMovement(dm.x * 0.4D, 0.45D, dm.z * 0.4D);   // the powerful flap: kills the fall speed
        owner.hurtMarked = true;
        owner.fallDistance = 0.0F;
        owner.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, false, true));
        setDeltaMovement(0.0D, 0.4D, 0.0D);
        this.hasImpulse = true;
        playFlap(1.4F);
    }

    private void startWarning() {
        this.entityData.set(DATA_WARNING, true);
        setStage(Stage.SCREAMING);
        featherBurst(28);
    }

    private void tickWarning(ServerPlayer owner) {
        if (this.stageTicks % 10 == 0) {
            for (Mob m : this.level().getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(ALERT_RADIUS), e -> e != this)) {
                if (m.getTarget() == owner) m.setTarget(null);
            }
        }
        if (this.stageTicks % 40 == 0) featherBurst(5);
        int interval = Math.max(3, Mth.floor(9.0D / getAnimSpeed()));   // flaps accompany the warning, faster over time
        if (this.stageTicks % interval == 0) playFlap(1.0F);
        if (this.stageTicks >= SCREAM_TICKS || !owner.isAlive()) {
            this.entityData.set(DATA_WARNING, false);
            setStage(isPassenger() ? Stage.PERCHING : Stage.NONE);
            warningCooldown = WARNING_COOLDOWN;
        }
    }

    public boolean canLandOnOwner(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && !p.getAbilities().flying && !isInAnyLiquid(p) && !p.isInPowderSnow
                && !p.isFallFlying() && !p.isSleeping() && p.getPassengers().isEmpty();
    }

    public boolean canPerchOn(Player p) {
        if (!p.isAlive() || p.isSpectator() || p.isSprinting() || isInAnyLiquid(p) || p.isFallFlying() || p.isSleeping()) return false;
        if (!p.getPassengers().isEmpty()) return false;
        return !(getLastHurtByMob() == p && this.tickCount - getLastHurtByMobTimestamp() < 1200);
    }

    // ------------------------------------------------------------------ sounds / particles
    private void playFlap(float volume) {
        playSound(ModSounds.RAZORBLOOM_FLAP.get(), volume, 0.9F + this.random.nextFloat() * 0.2F);
    }

    private void warningSing() {
        playSound(ModSounds.RAZORBLOOM_SING.get(), 1.1F, 1.2F + this.random.nextFloat() * 0.3F);
    }

    private void tickFlapSound() {
        if (isPassenger() || this.onGround() || this.isInWater() || getDeltaMovement().y < -0.1D) { flapTimer = 0; return; }
        if (--flapTimer <= 0) { playFlap(0.6F); flapTimer = 7 + this.random.nextInt(4); }
    }

    private void featherBurst(int count) {
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ModParticles.RAZORFEATHER.get(), getX(), getY() + getBbHeight() * 0.6D, getZ(),
                    count, 0.25D, 0.25D, 0.25D, 0.25D);
        }
    }

    @Nullable @Override
    protected SoundEvent getAmbientSound() {
        if (getStage() != Stage.NONE || (isPassenger() && !isTame())) return null;
        return ModSounds.RAZORBLOOM_SING.get();
    }
    @Override protected SoundEvent getHurtSound(DamageSource src) { return ModSounds.RAZORBLOOM_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.RAZORBLOOM_DEATH.get(); }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { }

    // ------------------------------------------------------------------ damage / riding
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) return false;
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && isAlive()) {
            featherBurst(8);
            Entity attacker = source.getEntity();
            if (attacker instanceof Player) perchCooldown = 2400;
            if (!isTame()) {
                flyAway(attacker);                       // wild: runs from ANY attacker, players included
            } else if (!(attacker instanceof LivingEntity le && isOwnedBy(le))) {
                setOrderedToSit(false);                  // tamed: runs from everything except its owner, then comes back
                stopRiding();
                ownerLandCooldown = 100;
                startFleeing(attacker, 10.0D, 50);
            }
        }
        return hurt;
    }

    @Override
    public void rideTick() {
        super.rideTick();
        if (getVehicle() instanceof LivingEntity v) {
            this.setYRot(v.yBodyRot);
            this.yRotO = v.yBodyRotO;
            this.yBodyRot = v.yBodyRot;
            this.yBodyRotO = v.yBodyRotO;
            this.yHeadRot = this.yBodyRot + Mth.clamp(Mth.wrapDegrees(this.yHeadRot - this.yBodyRot), -75.0F, 75.0F);
        }
    }

    @Override
    public Vec3 getVehicleAttachmentPoint(Entity vehicle) {
        return new Vec3(0.0D, HEAD_SINK, 0.0D);
    }

    @Override public boolean causeFallDamage(float dist, float mult, DamageSource src) { return false; }
    @Override protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) { }

    // ------------------------------------------------------------------ taming / interaction
    @Override public boolean isFood(ItemStack stack) { return stack.is(FOOD_TAG); }
    @Override public boolean canMate(Animal other) { return false; }
    @Override public boolean canFallInLove() { return false; }
    @Nullable @Override public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) { return null; }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isTame() && isFood(held)) {
            if (!this.level().isClientSide) {
                held.consume(1, player);
                if (this.random.nextInt(4) == 0 && !EventHooks.onAnimalTame(this, player)) {
                    tame(player);
                    this.level().broadcastEntityEvent(this, (byte) 7);
                } else {
                    this.level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (isTame() && isOwnedBy(player)) {
            if (getVehicle() == player && player.isShiftKeyDown()) {
                // shift + right click on the bird sitting on your head: take it off and make it sit
                if (!this.level().isClientSide) {
                    stopRiding();
                    setOrderedToSit(true);
                    this.jumping = false;
                    this.navigation.stop();
                    setTarget(null);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
            if (isFood(held) && getHealth() < getMaxHealth()) {
                if (!this.level().isClientSide) { held.consume(1, player); heal(2.0F); }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
            if (getVehicle() == player) return InteractionResult.PASS; // on the head: only shift + right click does something
            if (!this.level().isClientSide) {
                setOrderedToSit(!isOrderedToSit());
                this.jumping = false;
                this.navigation.stop();
                setTarget(null);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    // ------------------------------------------------------------------ GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, this::mainPredicate)
                .setAnimationSpeedHandler(RazorbloomEntity::getAnimSpeed));
        controllers.add(new AnimationController<>(this, "action", 0, state -> PlayState.STOP)
                .triggerableAnim("save", ANIM_SAVE));
    }

    private PlayState mainPredicate(AnimationState<RazorbloomEntity> state) {
        Stage st = getStage();
        if (st == Stage.SCREAMING) return state.setAndContinue(ANIM_SCREAM);
        if (st == Stage.AGITATED && !isFlying()) return state.setAndContinue(ANIM_WARNING);
        if (isTame() && isInSittingPose() && !isPassenger() && !isFlying()) return state.setAndContinue(ANIM_SIT);
        if (isFlying()) return state.setAndContinue((getY() - this.yo) < -0.04D ? ANIM_GLIDE : ANIM_FLY);
        if (state.isMoving() && !isPassenger()) return state.setAndContinue(ANIM_WALK);
        return state.setAndContinue(ANIM_IDLE);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
