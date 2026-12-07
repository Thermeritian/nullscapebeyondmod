package net.thmrite.nullscapebeyond.entity.ai;

import java.util.EnumSet;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.thmrite.nullscapebeyond.entity.ChirperEntity;

public final class ChirperGoals {
    private ChirperGoals() { }

    /** Finds a water-tagged block with open air above it; returns the AIR block above (where the chirper floats). */
    @Nullable
    static BlockPos findWaterSurface(ChirperEntity c, int rangeXZ, int rangeY, int tries, boolean nearest) {
        Level level = c.level();
        BlockPos origin = c.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < tries; i++) {
            BlockPos p = origin.offset(c.getRandom().nextInt(rangeXZ * 2 + 1) - rangeXZ,
                    c.getRandom().nextInt(rangeY * 2 + 1) - rangeY,
                    c.getRandom().nextInt(rangeXZ * 2 + 1) - rangeXZ);
            if (!ChirperEntity.isWaterFluid(level.getFluidState(p))) continue;
            BlockPos above = p.above();
            if (!level.getBlockState(above).isAir()) continue;
            if (!nearest) return above;
            double d = p.distSqr(origin);
            if (d < bestDist) { bestDist = d; best = above; }
        }
        return best;
    }

    /** Nearest dry, standable cell (air, solid floor, no fluid) around the chirper; null if none within range. */
    @Nullable
    static BlockPos findShore(ChirperEntity c, int range) {
        Level level = c.level();
        BlockPos origin = c.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                for (int dy = -2; dy <= 2; dy++) {
                    q.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!level.getFluidState(q).isEmpty()) continue;
                    if (!level.getBlockState(q).getCollisionShape(level, q).isEmpty()) continue;
                    BlockPos below = q.below();
                    if (!level.getFluidState(below).isEmpty()) continue;
                    if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) continue;
                    double d = q.distSqr(origin);
                    if (d < bestDist) { bestDist = d; best = q.immutable(); }
                }
            }
        }
        return best;
    }

    /** Direct steering through the move control: in water we don't depend on the ground pathfinder at all. */
    static void steer(ChirperEntity c, Vec3 target) {
        c.getMoveControl().setWantedPosition(target.x, target.y, target.z, 1.0D);
        c.getLookControl().setLookAt(target.x, target.y, target.z);
    }

    static double horizontalDistSqr(ChirperEntity c, Vec3 t) {
        double dx = t.x - c.getX();
        double dz = t.z - c.getZ();
        return dx * dx + dz * dz;
    }

    /** Occasionally walks to the nearest pond/lake and hops in. */
    public static class GoToWaterGoal extends Goal {
        private final ChirperEntity chirper;
        private BlockPos target;

        public GoToWaterGoal(ChirperEntity chirper) {
            this.chirper = chirper;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (chirper.isFloating() || chirper.isPassenger() || chirper.getWaterCooldown() > 0
                    || chirper.isInLove() || chirper.getRandom().nextInt(200) != 0) return false;
            target = findWaterSurface(chirper, 14, 4, 50, true);
            return target != null;
        }

        @Override
        public void start() {
            chirper.getNavigation().moveTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, 1.0D);
        }

        @Override
        public boolean canContinueToUse() {
            return !chirper.isFloating() && !chirper.getNavigation().isDone();
        }
    }

    public static class SwimAroundGoal extends Goal {
        private final ChirperEntity chirper;
        private Vec3 target;
        private int timeout;

        public SwimAroundGoal(ChirperEntity chirper) {
            this.chirper = chirper;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!chirper.isFloating() || chirper.getSwimTicksLeft() <= 0 || chirper.getRandom().nextInt(60) != 0) return false;
            BlockPos p = findWaterSurface(chirper, 6, 3, 20, false);
            if (p == null) return false;
            target = new Vec3(p.getX() + 0.5D, p.getY(), p.getZ() + 0.5D);
            return true;
        }

        @Override public void start() { timeout = 100; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public boolean canContinueToUse() {
            return chirper.isFloating() && chirper.getSwimTicksLeft() > 0 && timeout > 0 && horizontalDistSqr(chirper, target) > 0.4D;
        }

        @Override
        public void tick() {
            timeout--;
            steer(chirper, target);
        }
    }

    /** When the swim timer runs out, paddle straight to the nearest bank and hop out. */
    public static class LeaveWaterGoal extends Goal {
        private final ChirperEntity chirper;
        private Vec3 target;
        private int timeout;

        public LeaveWaterGoal(ChirperEntity chirper) {
            this.chirper = chirper;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!chirper.isFloating() || chirper.getSwimTicksLeft() > 0 || chirper.isInLove()) return false;
            BlockPos shore = findShore(chirper, 12);
            if (shore == null) {
                chirper.setSwimTicksLeft(100); // no bank in range, keep paddling and look again later
                return false;
            }
            target = new Vec3(shore.getX() + 0.5D, shore.getY(), shore.getZ() + 0.5D);
            return true;
        }

        @Override public void start() { timeout = 20 * 20; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public boolean canContinueToUse() {
            return chirper.isFloating() && timeout > 0;
        }

        @Override
        public void tick() {
            timeout--;
            steer(chirper, target);
        }
    }
}
