package net.thmrite.nullscapebeyond.accessory.effect;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.accessory.AccessoryTuning;
import net.thmrite.nullscapebeyond.accessory.AccessoryUtil;
import net.thmrite.nullscapebeyond.registry.ModItems;
import net.thmrite.nullscapebeyond.registry.ModParticles;

/**
 * Shadow Cloak: 8 seconds without taking damage "charges" the cloak, and the next hit is halved. The time of the last
 * hit is remembered for every player (worn or not), so taking the cloak off does not skip the timer.
 */
@EventBusSubscriber(modid = NullscapeBeyond.MODID)
public final class ShadowCloakEffects {
    private static final String LAST_DAMAGE = "nscapebeyond_last_damage";

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        long now = player.level().getGameTime();
        CompoundTag data = player.getPersistentData();
        long last = data.getLong(LAST_DAMAGE); // 0 when never hit: charged from the start
        data.putLong(LAST_DAMAGE, now);

        if (now - last < AccessoryTuning.CLOAK_CHARGE_TICKS || !AccessoryUtil.isWorn(player, ModItems.SHADOW_CLOAK.get())) return;

        event.setAmount(event.getAmount() * AccessoryTuning.CLOAK_DAMAGE_MULTIPLIER);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.sendParticles(ModParticles.CLOAK_PART.get(), player.getX(), player.getY() + 1.0, player.getZ(),
                40, 0.5, 0.6, 0.5, 0.2);
    }

    private ShadowCloakEffects() {}
}
