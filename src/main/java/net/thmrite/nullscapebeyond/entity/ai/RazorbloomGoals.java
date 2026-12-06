package net.thmrite.nullscapebeyond.entity.ai;

import java.util.EnumSet;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.thmrite.nullscapebeyond.entity.RazorbloomEntity;

public final class RazorbloomGoals {
    private RazorbloomGoals() { }

    public static class PerchOnPlayerGoal extends Goal {
        private static final TargetingConditions CONDITIONS = TargetingConditions.forNonCombat().range(16.0D);
        private static final int STILL_TICKS_REQUIRED = 30; // 1.5 s without the player moving
        private final RazorbloomEntity bird;
        private Player target;
        private int stillTicks;
        private int giveUp;

        public PerchOnPlayerGoal(RazorbloomEntity bird) {
            this.bird = bird;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (bird.isTame() || bird.isPassenger() || bird.isInWater() || bird.getPerchCooldown() > 0
                    || bird.getStage() != RazorbloomEntity.Stage.NONE) return false;
            if (bird.getRandom().nextInt(100) != 0) return false;
            Player p = bird.level().getNearestPlayer(CONDITIONS, bird);
            if (p == null || !bird.canPerchOn(p)) return false;
            target = p;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && target.isAlive() && giveUp > 0 && !bird.isPassenger()
                    && bird.getStage() == RazorbloomEntity.Stage.NONE && bird.canPerchOn(target);
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() { stillTicks = 0; giveUp = 400; }

        @Override
        public void stop() {
            if (!bird.isPassenger()) bird.setPerchCooldown(300 + bird.getRandom().nextInt(300));
            target = null;
        }

        @Override
        public void tick() {
            giveUp--;
            double moved = target.position().distanceToSqr(target.xo, target.yo, target.zo);
            stillTicks = moved < 0.0004D ? stillTicks + 1 : 0;

            Vec3 head = new Vec3(target.getX(), target.getY() + target.getBbHeight() + 0.1D, target.getZ());
            bird.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (bird.position().distanceToSqr(head) > 25.0D) {
                bird.getNavigation().moveTo(target, 1.0D);
            } else {
                bird.getNavigation().stop();
                bird.getMoveControl().setWantedPosition(head.x, head.y, head.z, 0.9D);
                if (stillTicks >= STILL_TICKS_REQUIRED && bird.position().distanceToSqr(head) < 1.0D) {
                    bird.landOn(target);
                }
            }
        }
    }

    public static class LandOnOwnersHeadGoal extends Goal {
        private final RazorbloomEntity bird;
        private ServerPlayer owner;

        public LandOnOwnersHeadGoal(RazorbloomEntity bird) {
            this.bird = bird;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!bird.isTame() || bird.isOrderedToSit() || bird.isPassenger() || bird.isLeashed()
                    || bird.getOwnerLandCooldown() > 0) return false;
            if (!(bird.getOwner() instanceof ServerPlayer p) || p.level() != bird.level() || !bird.canLandOnOwner(p)) return false;
            if (bird.distanceToSqr(p) > 144.0D) return false;
            owner = p;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return owner != null && bird.isTame() && !bird.isOrderedToSit() && !bird.isPassenger()
                    && bird.getOwnerLandCooldown() <= 0 && bird.canLandOnOwner(owner) && bird.distanceToSqr(owner) < 400.0D;
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            Vec3 head = new Vec3(owner.getX(), owner.getY() + owner.getBbHeight() + 0.1D, owner.getZ());
            bird.getMoveControl().setWantedPosition(head.x, head.y, head.z, 1.2D);
            if (bird.position().distanceToSqr(head) < 1.2D) bird.landOn(owner);
        }
    }

    public static class FlyToPointGoal extends Goal {
        private final RazorbloomEntity bird;

        public FlyToPointGoal(RazorbloomEntity bird) {
            this.bird = bird;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override public boolean canUse() { return bird.getFleeTicks() > 0 && bird.getFleeTarget() != null && !bird.isPassenger(); }
        @Override public boolean canContinueToUse() { return canUse(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            bird.tickFlee();
            Vec3 t = bird.getFleeTarget();
            if (t != null) bird.getMoveControl().setWantedPosition(t.x, t.y, t.z, 1.4D);
        }
    }

    public static class LookAtNearbyEntityGoal extends Goal {
        private final RazorbloomEntity bird;
        private final float range;
        private LivingEntity target;
        private int lookTime;

        public LookAtNearbyEntityGoal(RazorbloomEntity bird, float range) {
            this.bird = bird;
            this.range = range;
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (bird.getRandom().nextFloat() >= 0.05F) return false;
            Entity vehicle = bird.getVehicle();
            double best = Double.MAX_VALUE;
            target = null;
            for (LivingEntity e : bird.level().getEntitiesOfClass(LivingEntity.class, bird.getBoundingBox().inflate(range),
                    e -> e != bird && e != vehicle && e.isAlive() && !e.isInvisible()
                            && !(e instanceof ArmorStand) && !(e instanceof RazorbloomEntity))) {
                double d = e.distanceToSqr(bird) * (e instanceof Player ? 0.25D : 1.0D);
                if (d < best && bird.hasLineOfSight(e)) { best = d; target = e; }
            }
            return target != null;
        }

        @Override public boolean canContinueToUse() {
            return target != null && target.isAlive() && lookTime > 0 && bird.distanceToSqr(target) <= range * range;
        }
        @Override public void start() { lookTime = 40 + bird.getRandom().nextInt(40); }
        @Override public void stop() { target = null; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            lookTime--;
            bird.getLookControl().setLookAt(target.getX(), target.getEyeY(), target.getZ());
        }
    }

    public static class ScaredByScreamGoal extends Goal {
        private static final double RADIUS_SQR = 16.0D * 16.0D;
        private final PathfinderMob mob;
        private RazorbloomEntity screamer;
        private int checkDelay;

        public ScaredByScreamGoal(PathfinderMob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--checkDelay > 0) return false;
            checkDelay = 5 + mob.getRandom().nextInt(5);
            if (mob.isLeashed() || mob.isPassenger() || mob.isSleeping()) return false;
            double best = Double.MAX_VALUE;
            screamer = null;
            for (RazorbloomEntity b : RazorbloomEntity.activeScreamers()) {
                if (b.level() != mob.level()) continue;
                double d = b.distanceToSqr(mob);
                if (d < RADIUS_SQR && d < best && b.scaresMob(mob)) { best = d; screamer = b; }
            }
            return screamer != null && flee();
        }

        private boolean flee() {
            Vec3 p = DefaultRandomPos.getPosAway(mob, 16, 7, screamer.position());
            return p != null && mob.getNavigation().moveTo(p.x, p.y, p.z, 1.5D);
        }

        @Override
        public boolean canContinueToUse() {
            return screamer != null && screamer.isAlive() && screamer.isScreaming() && screamer.scaresMob(mob)
                    && mob.distanceToSqr(screamer) < 24.0D * 24.0D;
        }

        @Override
        public void tick() {
            if (mob.getNavigation().isDone()) flee();
        }

        @Override
        public void stop() { mob.getNavigation().stop(); screamer = null; }
    }
}
