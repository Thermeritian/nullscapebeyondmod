package net.thmrite.nullscapebeyond.accessory.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.accessory.AccessoryTuning;
import net.thmrite.nullscapebeyond.accessory.AccessoryUtil;
import net.thmrite.nullscapebeyond.registry.ModItems;
import net.thmrite.nullscapebeyond.registry.ModParticles;

/** Flower Crown: stronger natural regeneration, and one survival at half a heart (long cooldown). */
@EventBusSubscriber(modid = NullscapeBeyond.MODID)
public final class FlowerCrownEffects {
    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !AccessoryUtil.isWorn(player, ModItems.FLOWER_CROWN.get())) return;
        float amount = event.getAmount();
        // NeoForge has no "this heal is natural regeneration" flag. Natural regeneration heals at most one heart at a
        // time, so heals up to that size count (instant health and other big heals do not), except while the
        // Regeneration effect runs, which heals in the same sized steps.
        if (amount <= 1.0f && !player.hasEffect(MobEffects.REGENERATION)) {
            event.setAmount(amount * (1.0f + AccessoryTuning.CROWN_REGEN_BONUS));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return; // /kill, the void: nothing saves you
        Item crown = ModItems.FLOWER_CROWN.get();
        if (!AccessoryUtil.isWorn(player, crown) || player.getCooldowns().isOnCooldown(crown)) return;

        event.setCanceled(true);
        player.setHealth(AccessoryTuning.CROWN_SURVIVE_HEALTH);
        player.getCooldowns().addCooldown(crown, AccessoryTuning.CROWN_SURVIVE_COOLDOWN);

        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.PINK_PETALS_BREAK, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.sendParticles(ModParticles.FLOWER_PETAL.get(), player.getX(), player.getY() + 1.0, player.getZ(),
                45, 0.5, 0.6, 0.5, 0.2);
    }

    private FlowerCrownEffects() {}
}
