package net.thmrite.nullscapebeyond.accessory.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownExperienceBottle;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.accessory.AccessoryTuning;
import net.thmrite.nullscapebeyond.accessory.AccessoryUtil;
import net.thmrite.nullscapebeyond.registry.ModItems;

/**
 * Aviator Glasses: projectiles the wearer shoots or throws fly closer to where they were aimed. There is no hook into the
 * shooting itself, so when the projectile enters the world its direction is pulled back toward the exact aim.
 */
@EventBusSubscriber(modid = NullscapeBeyond.MODID)
public final class AviatorGlassesEffects {
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Projectile projectile) || projectile.tickCount > 0) return;
        if (!(projectile.getOwner() instanceof ServerPlayer shooter)
                || !AccessoryUtil.isWorn(shooter, ModItems.AVIATOR_GLASSES.get())) return;

        // Vanilla adds the shooter's own movement on top of the shot; take it off to look at the shot alone
        Vec3 pv = shooter.getDeltaMovement();
        Vec3 momentum = new Vec3(pv.x, shooter.onGround() ? 0 : pv.y, pv.z);
        Vec3 shot = projectile.getDeltaMovement().subtract(momentum);
        double speed = shot.length();
        if (speed < 1.0E-4) return;

        Vec3 current = shot.scale(1.0 / speed);
        Vec3 ideal = aimDirection(projectile, shooter);
        double deviation = Math.toDegrees(Math.acos(Mth.clamp(current.dot(ideal), -1.0, 1.0)));
        if (deviation > AccessoryTuning.AVIATOR_MAX_DEVIATION_DEG) return; // deliberate spread (multishot...), not inaccuracy

        Vec3 fixed = current.lerp(ideal, AccessoryTuning.AVIATOR_REDUCTION).normalize().scale(speed).add(momentum);
        projectile.setDeltaMovement(fixed);
        double horizontal = Math.hypot(fixed.x, fixed.z);
        projectile.setYRot((float) (Mth.atan2(fixed.x, fixed.z) * Mth.RAD_TO_DEG));
        projectile.setXRot((float) (Mth.atan2(fixed.y, horizontal) * Mth.RAD_TO_DEG));
        projectile.yRotO = projectile.getYRot();
        projectile.xRotO = projectile.getXRot();
    }

    /** Where Projectile.shootFromRotation would send it with zero inaccuracy (potions and bottles are thrown 20 degrees higher). */
    private static Vec3 aimDirection(Projectile projectile, ServerPlayer shooter) {
        float offset = (projectile instanceof ThrownPotion || projectile instanceof ThrownExperienceBottle) ? -20.0f : 0.0f;
        float x = shooter.getXRot();
        float y = shooter.getYRot();
        return new Vec3(
                -Mth.sin(y * Mth.DEG_TO_RAD) * Mth.cos(x * Mth.DEG_TO_RAD),
                -Mth.sin((x + offset) * Mth.DEG_TO_RAD),
                Mth.cos(y * Mth.DEG_TO_RAD) * Mth.cos(x * Mth.DEG_TO_RAD)).normalize();
    }

    private AviatorGlassesEffects() {}
}
