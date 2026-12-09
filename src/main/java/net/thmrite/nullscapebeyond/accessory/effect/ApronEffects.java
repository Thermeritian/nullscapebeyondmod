package net.thmrite.nullscapebeyond.accessory.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.accessory.AccessoryTuning;
import net.thmrite.nullscapebeyond.accessory.AccessoryUtil;
import net.thmrite.nullscapebeyond.registry.ModItems;
import net.thmrite.nullscapebeyond.registry.ModTags;

/** Apron: cooked food gives extra saturation; furnace, blast furnace and smoker XP is multiplied. */
@EventBusSubscriber(modid = NullscapeBeyond.MODID)
public final class ApronEffects {
    private static final String MARKER = "nscapebeyond_apron_orb";

    @SubscribeEvent
    public static void onFinishEating(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getItem().is(ModTags.COOKED_FOODS)) return;
        if (!AccessoryUtil.isWorn(player, ModItems.APRON.get())) return;
        FoodData food = player.getFoodData();
        food.setSaturation(Math.min(food.getFoodLevel(), food.getSaturationLevel() + AccessoryTuning.APRON_EXTRA_SATURATION));
    }

    /**
     * Taking the result out of a furnace pops its XP orbs at the player's feet while the furnace screen is open.
     * That is how they are told apart from other orbs: each such orb is replaced by one worth more.
     */
    @SubscribeEvent
    public static void onOrbJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ExperienceOrb orb)) return;
        if (orb.getTags().contains(MARKER)) return;

        Player player = event.getLevel().getNearestPlayer(orb, 2.5);
        if (player == null || !(player.containerMenu instanceof AbstractFurnaceMenu)
                || !AccessoryUtil.isWorn(player, ModItems.APRON.get())) return;

        event.setCanceled(true);
        ExperienceOrb bigger = new ExperienceOrb(event.getLevel(), orb.getX(), orb.getY(), orb.getZ(),
                orb.getValue() * AccessoryTuning.APRON_FURNACE_XP_MULTIPLIER);
        bigger.setDeltaMovement(orb.getDeltaMovement());
        bigger.addTag(MARKER);
        event.getLevel().addFreshEntity(bigger);
    }

    private ApronEffects() {}
}
