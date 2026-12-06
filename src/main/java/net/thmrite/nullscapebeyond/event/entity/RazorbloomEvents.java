package net.thmrite.nullscapebeyond.event.entity;

import java.util.function.Consumer;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.entity.RazorbloomEntity;
import net.thmrite.nullscapebeyond.entity.ai.RazorbloomGoals;
import net.thmrite.nullscapebeyond.registry.ModEntities;

public class RazorbloomEvents {

    private static void forWildBirds(Player carrier, Consumer<RazorbloomEntity> action) {
        for (Entity e : carrier.getPassengers()) {
            if (e instanceof RazorbloomEntity b && !b.isTame()) action.accept(b);
        }
    }

    @EventBusSubscriber(modid = NullscapeBeyond.MODID)
    public static class ModBus {
        @SubscribeEvent
        public static void attributes(EntityAttributeCreationEvent event) {
            event.put(ModEntities.RAZORBLOOM.get(), RazorbloomEntity.createAttributes().build());
        }
    }

    @EventBusSubscriber(modid = NullscapeBeyond.MODID)
    public static class GameBus {
        @SubscribeEvent
        public static void onJoin(EntityJoinLevelEvent event) {
            if (!event.getLevel().isClientSide() && event.getEntity() instanceof PathfinderMob mob && !(mob instanceof RazorbloomEntity)) {
                mob.goalSelector.addGoal(0, new RazorbloomGoals.ScaredByScreamGoal(mob));
            }
        }

        @SubscribeEvent
        public static void onAttack(AttackEntityEvent event) {
            if (event.getTarget() instanceof RazorbloomEntity b && b.getVehicle() == event.getEntity()) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onIncomingDamage(LivingIncomingDamageEvent event) {
            if (event.getEntity() instanceof RazorbloomEntity b && b.getVehicle() != null
                    && b.getVehicle() == event.getSource().getEntity()) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onJump(LivingEvent.LivingJumpEvent event) {
            if (event.getEntity() instanceof Player p && !p.level().isClientSide) forWildBirds(p, RazorbloomEntity::onCarrierJump);
        }

        @SubscribeEvent
        public static void onKnockback(LivingKnockBackEvent event) {
            if (event.getEntity() instanceof Player p && !p.level().isClientSide) {
                float strength = (float) event.getStrength();
                forWildBirds(p, b -> b.onCarrierKnockback(strength));
            }
        }

        @SubscribeEvent
        public static void onDamage(LivingDamageEvent.Post event) {
            if (event.getEntity() instanceof Player p && !p.level().isClientSide && event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
                forWildBirds(p, RazorbloomEntity::onCarrierExploded);
            }
        }
    }
}
