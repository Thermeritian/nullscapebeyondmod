package net.thmrite.nullscapebeyond.accessory.effect;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.accessory.AccessoryTuning;
import net.thmrite.nullscapebeyond.accessory.AccessoryUtil;
import net.thmrite.nullscapebeyond.registry.ModItems;

/**
 * Reserve Canteen: exhaustion caused by sprinting, jumping and swimming is reduced. There is no event for exhaustion, so
 * each tick's increase is measured and, while the player is doing one of those, part of it is taken back.
 */
@EventBusSubscriber(modid = NullscapeBeyond.MODID)
public final class ReserveCanteenEffects {
    private static final Map<UUID, Float> LAST = new HashMap<>();
    private static final float MAX_STEP = 0.5f; // bigger jumps are other sources (damage, mining...), left alone

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        FoodData food = player.getFoodData();
        float now = food.getExhaustionLevel();
        Float last = LAST.put(player.getUUID(), now);
        if (last == null || !AccessoryUtil.isWorn(player, ModItems.RESERVE_CANTEEN.get())) return;

        float delta = now - last;
        if (delta <= 0f || delta > MAX_STEP) return; // negative: the food bar just ticked down
        boolean moving = player.isSprinting() || player.isSwimming() || (!player.onGround() && player.getDeltaMovement().y > 0);
        if (!moving) return;

        float reduced = last + delta * (1.0f - AccessoryTuning.CANTEEN_EXHAUSTION_REDUCTION);
        food.setExhaustion(reduced);
        LAST.put(player.getUUID(), reduced);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }

    private ReserveCanteenEffects() {}
}
