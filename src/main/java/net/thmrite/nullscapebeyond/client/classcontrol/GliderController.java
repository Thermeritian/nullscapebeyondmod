package net.thmrite.nullscapebeyond.client.classcontrol;

import io.wispforest.accessories.api.AccessoriesCapability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.accessory.classaccessory.GliderKit;
import net.thmrite.nullscapebeyond.attribute.ClassAttributes;
import net.thmrite.nullscapebeyond.client.ModKeybinds;
import net.thmrite.nullscapebeyond.registry.ModItems;
import net.thmrite.nullscapebeyond.registry.ModSounds;
import net.thmrite.nullscapebeyond.server.classnetwork.GliderEventPayload;


@EventBusSubscriber(modid = NullscapeBeyond.MODID, value = Dist.CLIENT)
public final class GliderController {
    // Read-only state for the HUD / debug screen
    public static boolean hasClass, gliding, bonked, hasNinjaBelt, hasSharkTail, boosting;
    public static float speed, stamina, maxStamina = 1f;
    public static int bonkTicks;

    private static Vec3 vel = Vec3.ZERO;        // glide velocity (blocks/tick)
    private static Vec3 lastPos = Vec3.ZERO;
    private static int airTicks, ninjaJumpsUsed, regenDelay;
    private static boolean staminaInit, glideBlocked, prevAbility, prevAlt, prevJump, posing;
    private static float strafeKey, forwardKey; // raw movement keys, captured before the input is locked
    private static float pitch, prevPitch;      // body tilt for rendering, degrees, + = nose up
    private static GliderLoopSound warnSound;

    public static boolean drivesMovement() {
        return hasClass && (gliding || bonked);
    }

    public static boolean staminaCritical() {
        return maxStamina > 0 && stamina / maxStamina <= 0.08f;
    }

    public static boolean isStaminaActive() {
        return hasClass && (gliding || stamina < maxStamina - 0.01f);
    }

    public static float visualPitch(float partialTick) {
        return Mth.lerp(partialTick, prevPitch, pitch);
    }

    @SubscribeEvent
    public static void onPlayerTickPre(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer p)) return;

        hasClass = GliderKit.isEquipped(p);
        if (!hasClass) {
            resetState();
            return;
        }

        AccessoriesCapability cap = AccessoriesCapability.get(p);
        hasNinjaBelt = cap != null && cap.isEquipped(ModItems.NINJA_BELT.get());
        hasSharkTail = cap != null && cap.isEquipped(ModItems.SHARK_TAIL.get());

        maxStamina = (float) ClassAttributes.STAMINA_MAX.of(p);
        if (!staminaInit) {
            stamina = maxStamina;
            staminaInit = true;
        }
        stamina = Math.min(stamina, maxStamina);

        boolean ability = ModKeybinds.ABILITY.isDown();
        boolean alt = ModKeybinds.ALT_ABILITY.isDown();
        boolean jump = Minecraft.getInstance().options.keyJump.isDown();
        boolean altPress = alt && !prevAlt;
        boolean jumpPress = jump && !prevJump;
        prevAbility = ability;
        prevAlt = alt;
        prevJump = jump;

        if (bonked && ++bonkTicks > 5 && p.onGround()) bonked = false;
        airTicks = p.onGround() ? 0 : airTicks + 1;
        if (p.onGround()) ninjaJumpsUsed = 0;
        if (!ability || p.onGround()) glideBlocked = false; // release the key (or land) to try again

        if (!canUse(p)) {
            if (gliding) endGlide(p, true);
            return;
        }

        if (gliding) {
            tickGlide(p, ability, alt, altPress, jumpPress);
        } else {
            regenerate(p);
            // "Hold ABILITY mid-air": it starts once you have been in the air for a moment
            if (ability && !glideBlocked && !bonked && airTicks >= 3
                    && stamina >= ClassAttributes.GLIDE_START_STAMINA.of(p)) {
                startGlide(p);
            }
        }
    }

    /** After vanilla movement: collisions, wall bonk, pose and tilt. */
    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof LocalPlayer p) || !hasClass) return;

        if (gliding) {
            double impact = Math.hypot(vel.x, vel.z);
            if (p.horizontalCollision && impact >= ClassAttributes.BONK_MIN_SPEED.of(p) && isWall(p, vel.x, vel.z)) {
                bonk(p, (float) impact, vel.x, vel.z);
            } else {
                // Take the speed out of whatever the world stopped, so the glide does not push into it
                Vec3 moved = p.position().subtract(lastPos);
                vel = new Vec3(blocked(moved.x, vel.x), blocked(moved.y, vel.y), blocked(moved.z, vel.z));
            }
        }

        float targetPitch = gliding
                ? (float) Math.toDegrees(Math.atan2(vel.y, Math.max(1.0E-4, Math.hypot(vel.x, vel.z))))
                : 0f;
        prevPitch = pitch;
        pitch += (targetPitch - pitch) * 0.5f;

        boolean want = gliding;
        if (want) p.setPose(Pose.FALL_FLYING);
        if (want != posing) {
            posing = want;
            send(want ? GliderEventPayload.Kind.POSE_ON : GliderEventPayload.Kind.POSE_OFF, 0);
        }
    }

    /** Captures the movement keys (they steer the glide), then locks normal movement while gliding or bonked. */
    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        if (!gliding && !bonked) return;
        var in = event.getInput();
        if (gliding) {
            forwardKey = in.forwardImpulse;
            strafeKey = in.leftImpulse;
        }
        in.up = in.down = in.left = in.right = false;
        in.shiftKeyDown = false;
        in.forwardImpulse = 0;
        in.leftImpulse = 0;
        in.jumping = false;
    }

    // ---- Glide ------------------------------------------------------------------------------

    private static boolean canUse(LocalPlayer p) {
        return !p.isPassenger() && !p.isFallFlying() && !p.isSpectator() && !p.getAbilities().flying
                && !p.isInWater() && !p.isInLava();
    }

    private static void startGlide(LocalPlayer p) {
        gliding = true;
        boosting = false;
        vel = p.getDeltaMovement();
        lastPos = p.position();
        forwardKey = strafeKey = 0;
        playLocal(p, ModSounds.GLIDER_OPEN.get());
        send(GliderEventPayload.Kind.OPEN, 0);
        Minecraft.getInstance().getSoundManager().play(new GliderLoopSound(GliderLoopSound.Kind.WIND));
    }

    private static void tickGlide(LocalPlayer p, boolean ability, boolean alt, boolean altPress, boolean jumpPress) {
        if (!ability || p.onGround()) {
            endGlide(p, true);
            return;
        }

        boosting = hasSharkTail && alt;
        stamina -= (float) (ClassAttributes.GLIDE_STAMINA_COST.of(p)
                * (boosting ? ClassAttributes.SHARK_GLIDE_DRAIN.of(p) : 1.0));
        if (stamina <= 0) {
            stamina = 0;
            glideBlocked = true; // out of stamina: fall until the key is released and stamina is back
            endGlide(p, true);
            return;
        }
        if (stamina / maxStamina <= 0.08f && (warnSound == null || warnSound.isStopped())) {
            warnSound = new GliderLoopSound(GliderLoopSound.Kind.WARN);
            Minecraft.getInstance().getSoundManager().play(warnSound);
        }

        Vec3 look = glideDirection(p);

        if (jumpPress) {
            if (!hasNinjaBelt) { // a plain jump cancels the glide
                glideBlocked = true;
                endGlide(p, true);
                return;
            }
            if (ninjaJumpsUsed < (int) ClassAttributes.NINJA_GLIDE_JUMPS.of(p)) {
                ninjaJumpsUsed++;
                double h = Math.hypot(look.x, look.z);
                Vec3 horizontal = h > 1.0E-4 ? new Vec3(look.x / h, 0, look.z / h) : Vec3.ZERO;
                vel = vel.add(horizontal.scale(ClassAttributes.NINJA_GLIDE_BOOST_H.of(p)))
                        .add(0, ClassAttributes.NINJA_GLIDE_BOOST_V.of(p), 0);
                playLocal(p, ModSounds.GLIDER_JUMP.get());
                send(GliderEventPayload.Kind.JUMP, 0);
            }
        }

        // Vanilla elytra physics, with every constant an attribute
        double gravity = ClassAttributes.GLIDE_GRAVITY.of(p);
        double horizontalLook = Math.hypot(look.x, look.z);
        double horizontalSpeed = Math.hypot(vel.x, vel.z);
        double liftFactor = (1.0 - look.y * look.y) * 1.0; // cos(pitch)^2 for a unit look vector
        Vec3 v = vel.add(0, gravity * (-1.0 + liftFactor * ClassAttributes.GLIDE_LIFT.of(p)), 0);
        if (v.y < 0 && horizontalLook > 0) { // losing altitude turns into speed along the glide
            double d = v.y * -ClassAttributes.GLIDE_DIVE_GAIN.of(p) * liftFactor;
            v = v.add(look.x * d / horizontalLook, d, look.z * d / horizontalLook);
        }
        if (look.y > 0 && horizontalLook > 0) { // gaining altitude costs speed
            double d = horizontalSpeed * look.y * ClassAttributes.GLIDE_CLIMB_LOSS.of(p);
            v = v.add(-look.x * d / horizontalLook, d * 3.2, -look.z * d / horizontalLook);
        }
        if (horizontalLook > 0) { // the velocity turns toward where you aim
            v = v.add((look.x / horizontalLook * horizontalSpeed - v.x) * 0.1, 0,
                    (look.z / horizontalLook * horizontalSpeed - v.z) * 0.1);
        }
        double drag = ClassAttributes.GLIDE_DRAG.of(p);
        v = v.multiply(drag, ClassAttributes.GLIDE_DRAG_VERTICAL.of(p), drag);

        double maxSpeed = ClassAttributes.GLIDE_MAX_SPEED.of(p);
        if (boosting) { // Shark Tail: a kick when you press it, then a steady push
            if (altPress) v = v.add(look.scale(ClassAttributes.SHARK_GLIDE_KICK.of(p)));
            v = v.add(look.scale(ClassAttributes.SHARK_GLIDE_BOOST.of(p)));
            maxSpeed *= ClassAttributes.SHARK_GLIDE_SPEED_MULT.of(p);
        }
        double s = v.length();
        if (s > maxSpeed) v = v.scale(maxSpeed / s);

        vel = v;
        speed = (float) s;
        lastPos = p.position();
        p.setDeltaMovement(vel);
        p.resetFallDistance();
    }

    /** The camera's direction. Holding only sideways keys turns it 90 degrees; forward/back plus sideways, 45. */
    private static Vec3 glideDirection(LocalPlayer p) {
        float yaw = p.getYRot();
        if (strafeKey != 0f) yaw -= Math.signum(strafeKey) * (forwardKey == 0f ? 90f : 45f); // left strafe = -90
        return Vec3.directionFromRotation(p.getXRot(), yaw);
    }

    private static void endGlide(LocalPlayer p, boolean sound) {
        gliding = false;
        boosting = false;
        speed = 0;
        regenDelay = (int) ClassAttributes.STAMINA_REGEN_DELAY.of(p);
        if (sound) {
            playLocal(p, ModSounds.GLIDER_CLOSE.get());
            send(GliderEventPayload.Kind.CLOSE, 0);
        }
    }

    private static void regenerate(LocalPlayer p) {
        if (regenDelay > 0) {
            regenDelay--;
            return;
        }
        float missing = 1f - stamina / maxStamina; // the emptier it is, the faster it recovers
        double scale = (p.onGround() ? 1.0 : ClassAttributes.GLIDE_AIR_REGEN_SCALE.of(p))
                * (1.0 + missing * ClassAttributes.GLIDE_LOW_STAMINA_BONUS.of(p));
        stamina = Math.min(maxStamina, stamina + (float) (ClassAttributes.STAMINA_REGEN.of(p) * scale));
    }

    // ---- Bonk ------------------------------------------------------------------------------

    /** A wall: still blocked after hopping up one step (stairs, slabs and small edges are not walls). */
    private static boolean isWall(LocalPlayer p, double dx, double dz) {
        double len = Math.hypot(dx, dz);
        if (len < 1.0E-4) return true;
        AABB probe = p.getBoundingBox().move(dx / len * 0.5, 0.6, dz / len * 0.5);
        return !p.level().noCollision(p, probe);
    }

    /** Same recoil as the Charger and the Diver (shared BONK attributes), with the glider's own sound. */
    private static void bonk(LocalPlayer p, float impact, double dx, double dz) {
        endGlide(p, false);
        glideBlocked = true;
        playLocal(p, ModSounds.GLIDER_BONK.get());
        send(GliderEventPayload.Kind.BONK, impact);

        double res = ClassAttributes.BONK_RESISTANCE.of(p);
        if (res >= 1.0) return;

        double min = Math.max(0.01, ClassAttributes.BONK_MIN_SPEED.of(p));
        double push = ClassAttributes.BONK_KNOCKBACK.of(p) * Math.pow(impact / min, ClassAttributes.BONK_EXPONENT.of(p));
        push = Math.min(push, ClassAttributes.BONK_MAX_KNOCKBACK.of(p)) * (1.0 - res);

        double len = Math.max(1.0E-4, Math.hypot(dx, dz));
        p.setDeltaMovement(-dx / len * push, 0.35, -dz / len * push);
        bonked = true;
        bonkTicks = 0;
    }

    // ---- Helpers ------------------------------------------------------------------------------

    private static double blocked(double moved, double wanted) {
        return Math.abs(moved) < Math.abs(wanted) * 0.5 ? moved : wanted;
    }

    private static void resetState() {
        gliding = bonked = boosting = hasNinjaBelt = hasSharkTail = false;
        speed = 0;
        bonkTicks = airTicks = ninjaJumpsUsed = regenDelay = 0;
        staminaInit = glideBlocked = false;
        prevAbility = prevAlt = prevJump = false;
        pitch = prevPitch = 0;
        if (posing) {
            posing = false;
            send(GliderEventPayload.Kind.POSE_OFF, 0);
        }
    }

    private static void playLocal(LocalPlayer p, SoundEvent sound) {
        p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), sound, SoundSource.PLAYERS, 1.0f, 1.0f, false);
    }

    private static void send(GliderEventPayload.Kind kind, float value) {
        PacketDistributor.sendToServer(new GliderEventPayload(kind, value));
    }

    private GliderController() {}
}
