package net.thmrite.nullscapebeyond.accessory.effect;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.accessory.AccessoryTuning;
import net.thmrite.nullscapebeyond.accessory.AccessoryUtil;
import net.thmrite.nullscapebeyond.registry.ModItems;
import net.thmrite.nullscapebeyond.registry.ModSounds;

/** Pocket Bell: rings by itself and cleanses every harmful effect, then cools down. */
@EventBusSubscriber(modid = NullscapeBeyond.MODID)
public final class PocketBellEffects {
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 5 != 0) return;
        Item bell = ModItems.POCKET_BELL.get();
        if (player.getCooldowns().isOnCooldown(bell) || !AccessoryUtil.isWorn(player, bell)) return;

        List<Holder<MobEffect>> harmful = player.getActiveEffects().stream()
                .map(MobEffectInstance::getEffect)
                .filter(effect -> effect.value().getCategory() == MobEffectCategory.HARMFUL)
                .toList();
        if (harmful.isEmpty()) return;

        harmful.forEach(player::removeEffect);
        player.getCooldowns().addCooldown(bell, AccessoryTuning.BELL_COOLDOWN);

        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), ModSounds.POCKET_BELL_RING.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, player.getX(), player.getY() + 1.0, player.getZ(), 1, 0, 0, 0, 0);
    }

    private PocketBellEffects() {}
}
