package net.thmrite.nullscapebeyond.entity.ai;

import java.util.EnumSet;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.thmrite.nullscapebeyond.entity.MullEntity;

public final class MullGoals {
    private MullGoals() { }

    private static final TagKey<Fluid> C_WATER = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "water"));

    /** Any fluid tagged minecraft:water or c:water, source or flowing. */
    static boolean isWater(FluidState fs) {
        return !fs.isEmpty() && (fs.is(FluidTags.WATER) || fs.is(C_WATER));
    }

    // ------------------------------------------------------------------ flee
    public static class FleeGoal extends Goal {
        private final MullEntity mull;
        private int repath;

        public FleeGoal(MullEntity mull) {
            this.mull = mull;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override public boolean canUse() { return mull.getFleeTicks() > 0 && mull.getAction() != MullEntity.Action.SHOVE && mull.getShoveTarget() == null; }
        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public void start() { repath = 0; }
        @Override public void stop() { mull.getNavigation().stop(); }

        @Override
        public void tick() {
            if (repath-- > 0 && !mull.getNavigation().isDone()) return;
            repath = 15;
            Vec3 p = mull.getFleeFrom() != null
                    ? DefaultRandomPos.getPosAway(mull, 16, 7, mull.getFleeFrom().position())
                    : DefaultRandomPos.getPos(mull, 10, 5);
            if (p != null) mull.getNavigation().moveTo(p.x, p.y, p.z, 1.5D);
        }
    }

    // ------------------------------------------------------------------ shove (aggravated, or a rare duel with another Mull)
    public static class ShoveGoal extends Goal {
        private final MullEntity mull;
        private LivingEntity target;
        private int approachTimeout;
        private int swingTicks;
        private boolean swinging;
        private boolean impactDone;

        public ShoveGoal(MullEntity mull) {
            this.mull = mull;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = mull.getShoveTarget();
            return t != null && t.isAlive() && !mull.isBaby();
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            target = mull.getShoveTarget();
            approachTimeout = 20 * 6;
            swingTicks = 0;
            swinging = false;
            impactDone = false;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && target.isAlive() && mull.getShoveTarget() == target;
        }

        @Override
        public void tick() {
            if (!swinging) {
                mull.getLookControl().setLookAt(target, 40.0F, 40.0F);
                if (--approachTimeout <= 0 || mull.distanceToSqr(target) > 24.0D * 24.0D) {
                    mull.abortShove(target);   // couldn't reach it: just run away
                    return;
                }
                if (mull.getBoundingBox().inflate(1.1D, 0.5D, 1.1D).intersects(target.getBoundingBox())) {
                    mull.getNavigation().stop();
                    mull.beginShove(target);
                    swinging = true;
                } else {
                    mull.getNavigation().moveTo(target, 1.4D);
                }
                return;
            }
            swingTicks++;
            if (!impactDone && swingTicks >= MullEntity.SHOVE_IMPACT_TICK) {
                impactDone = true;
                mull.doShoveImpact(target);
            }
            if (swingTicks >= MullEntity.SHOVE_TICKS) mull.finishShove(target);
        }

        @Override
        public void stop() {
            if (mull.getAction() == MullEntity.Action.SHOVE) mull.setAction(MullEntity.Action.NONE);
            target = null;
        }
    }

    // ------------------------------------------------------------------ eat grass
    public static class EatGrassGoal extends Goal {
        /** block that gets eaten -> block it becomes */
        private static final Map<String, String> EATABLE = Map.of(
                "minecraft:grass_block", "minecraft:dirt",
                "minecraft:mycelium", "minecraft:coarse_dirt",
                "minecraft:podzol", "minecraft:coarse_dirt",
                "nscapebeyond:azure_grass_block", "nscapebeyond:nullsoil",
                "nscapebeyond:scarlet_grass_block", "nscapebeyond:nullsoil",
                "nscapebeyond:viridian_grass_block", "nscapebeyond:nullsoil");

        private final MullEntity mull;
        private int ticks;

        public EatGrassGoal(MullEntity mull) {
            this.mull = mull;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        /** The block under its head: the block it stands on, one step forward. */
        private BlockPos headTarget() {
            return mull.blockPosition().below().relative(mull.getDirection());
        }

        @Nullable
        private Block resultFor(BlockPos pos) {
            Level level = mull.level();
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
            String result = EATABLE.get(id.toString());
            if (result == null) return null;
            if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) return null; // something in the way of the head
            return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(result)).orElse(null);
        }

        @Override
        public boolean canUse() {
            if (mull.getAction() != MullEntity.Action.NONE || mull.getEatCooldown() > 0 || mull.getFleeTicks() > 0
                    || mull.getShoveTarget() != null || mull.isInWater()) return false;
            if (mull.getRandom().nextInt(mull.isBaby() ? 50 : 1000) != 0) return false;
            return resultFor(headTarget()) != null;
        }

        @Override
        public void start() {
            ticks = MullEntity.EAT_TICKS;
            mull.getNavigation().stop();
            mull.setAction(MullEntity.Action.EAT);
        }

        @Override public boolean canContinueToUse() { return ticks > 0 && mull.getFleeTicks() <= 0; }

        @Override
        public void tick() {
            ticks--;
            if (ticks == MullEntity.EAT_TICKS - MullEntity.EAT_BITE_TICK) bite();
        }

        private void bite() {
            Level level = mull.level();
            BlockPos pos = headTarget();
            Block result = resultFor(pos);
            if (result == null || !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
            BlockState old = level.getBlockState(pos);
            level.levelEvent(2001, pos, Block.getId(old));   // break sound of the eaten block's own sound type + break particles
            level.setBlock(pos, result.defaultBlockState(), Block.UPDATE_ALL);
            mull.ate();
        }

        @Override
        public void stop() {
            mull.setAction(MullEntity.Action.NONE);
            mull.setEatCooldown(20 * 60 + mull.getRandom().nextInt(20 * 60));
        }
    }

    // ------------------------------------------------------------------ drink water
    public static class DrinkWaterGoal extends Goal {
        private record Spot(BlockPos stand, Direction face) { }

        private final MullEntity mull;
        private Spot spot;
        private int timeout;
        private int drinkTicks;
        private boolean drinking;

        public DrinkWaterGoal(MullEntity mull) {
            this.mull = mull;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private static boolean standable(Level level, BlockPos stand) {
            if (!level.getFluidState(stand).isEmpty() || !level.getFluidState(stand.above()).isEmpty()) return false;
            if (!level.getBlockState(stand).getCollisionShape(level, stand).isEmpty()) return false;
            if (!level.getBlockState(stand.above()).getCollisionShape(level, stand.above()).isEmpty()) return false;
            BlockPos below = stand.below();
            return level.getFluidState(below).isEmpty() && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
        }

        /** Closest dry cell that touches a water block (any #water / #c:water fluid, source or flowing), plus the direction of the water. */
        @Nullable
        private Spot findSpot(int r) {
            Level level = mull.level();
            BlockPos o = mull.blockPosition();
            Spot best = null;
            double bestDist = Double.MAX_VALUE;
            BlockPos.MutableBlockPos w = new BlockPos.MutableBlockPos();
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    for (int dy = -3; dy <= 1; dy++) {
                        w.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz);
                        if (!isWater(level.getFluidState(w))) continue;
                        for (Direction d : Direction.Plane.HORIZONTAL) {
                            BlockPos base = w.relative(d);
                            BlockPos stand = standable(level, base.above()) ? base.above() : (standable(level, base) ? base : null);
                            if (stand == null) continue;
                            double dist = stand.distSqr(o);
                            if (dist < bestDist) { bestDist = dist; best = new Spot(stand.immutable(), d.getOpposite()); }
                        }
                    }
                }
            }
            return best;
        }

        @Override
        public boolean canUse() {
            if (mull.getAction() != MullEntity.Action.NONE || mull.getDrinkCooldown() > 0 || mull.getFleeTicks() > 0
                    || mull.getShoveTarget() != null || mull.isInWater()) return false;
            if (mull.getRandom().nextInt(mull.isBaby() ? 400 : 900) != 0) return false;
            spot = findSpot(9);
            return spot != null;
        }

        @Override
        public void start() {
            drinking = false;
            timeout = 20 * 15;
            mull.getNavigation().moveTo(spot.stand().getX() + 0.5D, spot.stand().getY(), spot.stand().getZ() + 0.5D, 1.0D);
        }

        @Override public boolean canContinueToUse() { return timeout > 0 && mull.getFleeTicks() <= 0 && (drinking ? drinkTicks > 0 : true); }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        private void faceWater() {
            float yaw = spot.face().toYRot();
            mull.setYRot(yaw);
            mull.yBodyRot = yaw;
            mull.setYHeadRot(yaw);
        }

        @Override
        public void tick() {
            timeout--;
            if (!drinking) {
                double dx = mull.getX() - (spot.stand().getX() + 0.5D);
                double dz = mull.getZ() - (spot.stand().getZ() + 0.5D);
                boolean arrived = dx * dx + dz * dz < 0.35D && Math.abs(mull.getY() - spot.stand().getY()) < 1.2D;
                if (arrived || (mull.getNavigation().isDone() && dx * dx + dz * dz < 2.0D)) {
                    mull.getNavigation().stop();
                    drinking = true;
                    drinkTicks = MullEntity.EAT_TICKS;
                    mull.setAction(MullEntity.Action.DRINK);
                    faceWater();
                } else if (mull.getNavigation().isDone()) {
                    timeout = 0; // can't get there
                }
                return;
            }
            faceWater();
            drinkTicks--;
            int elapsed = MullEntity.EAT_TICKS - drinkTicks;
            // three gulps while the head is down
            if (elapsed == MullEntity.EAT_BITE_TICK || elapsed == MullEntity.EAT_BITE_TICK + 12 || elapsed == MullEntity.EAT_BITE_TICK + 24) {
                mull.level().playSound(null, mull.getX(), mull.getY(), mull.getZ(), SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL,
                        0.6F, 0.9F + mull.getRandom().nextFloat() * 0.3F);
                if (mull.level() instanceof ServerLevel sl) {
                    Vec3 mouth = mull.position().add(Vec3.atLowerCornerOf(spot.face().getNormal()).scale(1.1D));
                    sl.sendParticles(ParticleTypes.SPLASH, mouth.x, mull.getY() + 0.2D, mouth.z, 6, 0.15D, 0.05D, 0.15D, 0.05D);
                }
                if (elapsed == MullEntity.EAT_BITE_TICK + 24) mull.ate();
            }
        }

        @Override
        public void stop() {
            mull.setAction(MullEntity.Action.NONE);
            mull.setDrinkCooldown(20 * 90 + mull.getRandom().nextInt(20 * 90));
            drinking = false;
        }
    }
}
