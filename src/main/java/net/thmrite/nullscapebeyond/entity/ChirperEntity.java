package net.thmrite.nullscapebeyond.entity;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.entity.ai.ChirperGoals;
import net.thmrite.nullscapebeyond.registry.ModEntities;
import net.thmrite.nullscapebeyond.registry.ModSounds;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ChirperEntity extends Animal implements GeoEntity {

    // ------------------------------------------------------------------ tuning
    /** How far the hitbox's feet sit below the water surface while floating (the "swim_" animations sink the model a further 4px). */
    private static final double FLOAT_DEPTH = 0.1D;
    /** Horizontal paddling strength while floating (terminal speed is roughly 2 blocks/s). */
    private static final float SWIM_ACCEL = 0.1F;
    private static final double SWIM_DRAG = 0.8D;

    private static final TagKey<Fluid> C_WATER = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "water"));
    public static final TagKey<Item> FOOD_TAG = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "chirper_food"));

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ANIM_FALL = RawAnimation.begin().thenLoop("fall");
    private static final RawAnimation ANIM_SWIM_IDLE = RawAnimation.begin().thenLoop("swim_idle");
    private static final RawAnimation ANIM_SWIM_MOVE = RawAnimation.begin().thenLoop("swim_move");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private boolean floating;
    private boolean wasFloating;
    private int swimTicksLeft;
    private int waterCooldown;

    public ChirperEntity(EntityType<? extends ChirperEntity> type, Level level) {
        super(type, level);
        // water is a normal place to walk for a Chirper
        this.setPathfindingMalus(PathType.WATER, 0.0F);
        this.setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        this.waterCooldown = this.random.nextInt(600);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        ChirperNavigation nav = new ChirperNavigation(this, level);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        // NOTE: no FloatGoal on purpose - floating is handled by travel() below
        this.goalSelector.addGoal(0, new PanicGoal(this, 1.4D));
        this.goalSelector.addGoal(1, new BreedGoal(this, 1.0D));
        this.goalSelector.addGoal(2, new TemptGoal(this, 1.0D, this::isFood, false));
        this.goalSelector.addGoal(3, new FollowParentGoal(this, 1.1D));
        this.goalSelector.addGoal(3, new ChirperGoals.LeaveWaterGoal(this));
        this.goalSelector.addGoal(4, new ChirperGoals.SwimAroundGoal(this));
        this.goalSelector.addGoal(5, new ChirperGoals.GoToWaterGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D) {
            // this goal drags mobs out of water, so keep it quiet while floating
            @Override public boolean canUse() { return !ChirperEntity.this.isFloating() && super.canUse(); }
        });
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    // ------------------------------------------------------------------ water helpers
    public static boolean isWaterFluid(FluidState fs) {
        return !fs.isEmpty() && (fs.is(FluidTags.WATER) || fs.is(C_WATER));
    }

    public boolean isFloating() { return floating; }
    public int getSwimTicksLeft() { return swimTicksLeft; }
    public void setSwimTicksLeft(int v) { swimTicksLeft = v; }
    public int getWaterCooldown() { return waterCooldown; }

    private boolean computeFloating() {
        if (isPassenger()) return false;
        BlockPos p = BlockPos.containing(getX(), getY() + 0.05D, getZ());
        FluidState fs = level().getFluidState(p);
        return isWaterFluid(fs) && p.getY() + fs.getHeight(level(), p) > getY() + 0.02D;
    }

    /** World Y of the water surface above this chirper (follows stacked water blocks upward). */
    private double findSurfaceY() {
        BlockPos.MutableBlockPos m = BlockPos.containing(getX(), getY() + 0.05D, getZ()).mutable();
        FluidState fs = level().getFluidState(m);
        for (int i = 0; i < 8; i++) {
            FluidState up = level().getFluidState(m.above());
            if (!isWaterFluid(up)) break;
            m.move(0, 1, 0);
            fs = up;
        }
        return m.getY() + fs.getHeight(level(), m);
    }

    // ------------------------------------------------------------------ behaviour
    @Override
    public void aiStep() {
        this.floating = computeFloating();
        if (!level().isClientSide) {
            if (waterCooldown > 0) waterCooldown--;
            if (floating && !wasFloating) swimTicksLeft = 20 * 20 + this.random.nextInt(20 * 40);
            if (floating && swimTicksLeft > 0) swimTicksLeft--;
            if (!floating && wasFloating) waterCooldown = 20 * 30 + this.random.nextInt(20 * 60);
            wasFloating = floating;
        }
        super.aiStep();
    }

    /**
     * Floating swim: paddle horizontally, and let a damped spring hold the body at the surface so it neither bobs
     * nor sinks. Anything outside water uses the normal ground travel.
     */
    @Override
    public void travel(Vec3 input) {
        if (!floating) {
            super.travel(input);
            return;
        }
        double oldY = getY();
        moveRelative(SWIM_ACCEL, input);
        move(MoverType.SELF, getDeltaMovement());
        Vec3 dm = getDeltaMovement();
        double vx = dm.x * SWIM_DRAG;
        double vz = dm.z * SWIM_DRAG;
        double vy;
        if (this.horizontalCollision && level().noCollision(this, getBoundingBox().move(dm.x, dm.y + 0.6D - getY() + oldY, dm.z))) {
            vy = 0.3D; // hop out onto the bank (same trick vanilla swimmers use)
        } else {
            double target = findSurfaceY() - FLOAT_DEPTH;
            vy = Mth.clamp(dm.y * 0.5D + (target - getY()) * 0.15D, -0.12D, 0.12D);
        }
        setDeltaMovement(vx, vy, vz);
        calculateEntityAnimation(false);
    }

    // ------------------------------------------------------------------ sounds (water sounds are vanilla's generic swim/splash)
    @Nullable @Override protected SoundEvent getAmbientSound() { return ModSounds.CHIRPER_IDLE.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource src) { return ModSounds.CHIRPER_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return ModSounds.CHIRPER_DEATH.get(); }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(ModSounds.CHIRPER_STEP.get(), 0.15F, 1.0F); }

    // ------------------------------------------------------------------ breeding
    @Override public boolean isFood(ItemStack stack) { return stack.is(FOOD_TAG); }

    @Nullable @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return ModEntities.CHIRPER.get().create(level);
    }

    // ------------------------------------------------------------------ GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, this::predicate));
    }

    private PlayState predicate(AnimationState<ChirperEntity> state) {
        if (floating) {
            double dx = getX() - this.xo;
            double dz = getZ() - this.zo;
            return state.setAndContinue(dx * dx + dz * dz > 1.0E-4D ? ANIM_SWIM_MOVE : ANIM_SWIM_IDLE);
        }
        if (!onGround() && !isInWater() && (getY() - this.yo) < -0.08D) return state.setAndContinue(ANIM_FALL);
        if (state.isMoving()) return state.setAndContinue(ANIM_WALK);
        return state.setAndContinue(ANIM_IDLE);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    // ------------------------------------------------------------------ navigation that understands any water-tagged fluid
    public static class ChirperNavigation extends GroundPathNavigation {
        public ChirperNavigation(Mob mob, Level level) { super(mob, level); }

        /** Vanilla only looks for Blocks.WATER when floating; this treats every water-tagged fluid as the surface. */
        @Override
        protected Vec3 getTempMobPos() {
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(mob.getX(), mob.getY() + 0.05D, mob.getZ());
            if (!canFloat() || !ChirperEntity.isWaterFluid(level.getFluidState(m))) {
                return new Vec3(mob.getX(), Mth.floor(mob.getY() + 0.5D), mob.getZ());
            }
            for (int i = 0; i < 16 && ChirperEntity.isWaterFluid(level.getFluidState(m)); i++) m.move(0, 1, 0);
            return new Vec3(mob.getX(), m.getY(), mob.getZ());
        }
    }
}
