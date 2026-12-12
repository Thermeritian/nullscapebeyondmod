package net.thmrite.nullscapebeyond.server.classnetwork;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Pose;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.accessory.classaccessory.GliderKit;
import net.thmrite.nullscapebeyond.attribute.ClassAttributes;
import net.thmrite.nullscapebeyond.registry.ModSounds;

@EventBusSubscriber(modid = NullscapeBeyond.MODID)
public final class GliderNetwork {
    private static final Set<UUID> POSING = new HashSet<>();

    public static void handle(GliderEventPayload msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp) || !GliderKit.isEquipped(sp)) return;
            switch (msg.kind()) {
                case OPEN -> sound(sp, ModSounds.GLIDER_OPEN.get());
                case CLOSE -> sound(sp, ModSounds.GLIDER_CLOSE.get());
                case JUMP -> sound(sp, ModSounds.GLIDER_JUMP.get());
                case BONK -> {
                    sound(sp, ModSounds.GLIDER_BONK.get());
                    double dmg = ClassAttributes.BONK_DAMAGE.of(sp) * (1.0 - ClassAttributes.BONK_RESISTANCE.of(sp));
                    if (dmg > 0) sp.hurt(sp.damageSources().flyIntoWall(), (float) dmg);
                }
                case POSE_ON -> POSING.add(sp.getUUID());
                case POSE_OFF -> POSING.remove(sp.getUUID());
            }
        });
    }

    /** Plays to everyone except the sender (the sender already played it locally). */
    private static void sound(ServerPlayer sp, SoundEvent event) {
        sp.level().playSound(sp, sp.getX(), sp.getY(), sp.getZ(), event, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer sp) || POSING.isEmpty() || !POSING.contains(sp.getUUID())) return;
        if (!GliderKit.isEquipped(sp)) {
            POSING.remove(sp.getUUID());
            return;
        }
        sp.setPose(Pose.FALL_FLYING); // vanilla recomputes the pose every tick; set it again after that
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        POSING.remove(event.getEntity().getUUID());
    }

    private GliderNetwork() {}
}
