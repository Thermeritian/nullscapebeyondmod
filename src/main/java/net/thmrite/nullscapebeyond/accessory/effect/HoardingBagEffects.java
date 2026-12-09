package net.thmrite.nullscapebeyond.accessory.effect;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.accessory.AccessoryTuning;
import net.thmrite.nullscapebeyond.accessory.AccessoryUtil;
import net.thmrite.nullscapebeyond.registry.ModItems;
import net.thmrite.nullscapebeyond.registry.ModTags;

/**
 * Hoarding Bag:
 *  - Looting: every bag worn adds extra items to stackable drops. (NeoForge 21.1.252 has no looting-level event, so this
 *    mimics looting: each drop gains 0..N extra items, N = bags * BAG_LOOTING_PER_BAG.)
 *  - Stack limit: stacks of items in the tag nscapebeyond:hoarding_bag_stackable that normally hold 16 are patched to hold
 *    BAG_STACK_SIZE while a bag is worn, and are put back (overflow split off) when it is taken off. The limit travels with
 *    the stack through a data component, since vanilla stack sizes cannot depend on who holds the item.
 */
@EventBusSubscriber(modid = NullscapeBeyond.MODID)
public final class HoardingBagEffects {
    private static final Set<UUID> HAD_BAG = new HashSet<>();

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer) || event.getEntity() instanceof Player) return;
        int bags = AccessoryUtil.countWorn(killer, ModItems.HOARDING_BAG.get());
        if (bags <= 0) return;

        int looting = bags * AccessoryTuning.BAG_LOOTING_PER_BAG;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            int max = stack.getMaxStackSize();
            if (max <= 1) continue; // never grow gear and other unstackables
            int extra = Math.min(killer.getRandom().nextInt(looting + 1), max - stack.getCount());
            if (extra > 0) {
                ItemStack grown = stack.copy();
                grown.grow(extra);
                drop.setItem(grown);
            }
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        boolean worn = AccessoryUtil.isWorn(player, ModItems.HOARDING_BAG.get());
        if (worn) {
            HAD_BAG.add(player.getUUID());
            forEachStack(player, stack -> {
                if (isPatchable(stack) && stack.getMaxStackSize() < AccessoryTuning.BAG_STACK_SIZE) {
                    stack.set(DataComponents.MAX_STACK_SIZE, AccessoryTuning.BAG_STACK_SIZE);
                }
            });
        } else if (HAD_BAG.remove(player.getUUID())) {
            restore(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HAD_BAG.remove(event.getEntity().getUUID());
    }

    /** Back to the normal limit; whatever does not fit goes back to the inventory or onto the floor. */
    private static void restore(ServerPlayer player) {
        List<ItemStack> overflow = new ArrayList<>();
        forEachStack(player, stack -> {
            if (!isPatchable(stack)) return;
            int normal = defaultMax(stack);
            if (stack.getMaxStackSize() == normal) return;
            stack.set(DataComponents.MAX_STACK_SIZE, normal); // equal to the item's default: the patch disappears
            if (stack.getCount() > normal) overflow.add(stack.split(stack.getCount() - normal));
        });
        for (ItemStack extra : overflow) {
            if (!player.getInventory().add(extra)) player.drop(extra, false);
        }
    }

    private static boolean isPatchable(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModTags.HOARDING_STACKABLE) && defaultMax(stack) == 16;
    }

    private static int defaultMax(ItemStack stack) {
        Integer value = stack.getItem().components().get(DataComponents.MAX_STACK_SIZE);
        return value == null ? 1 : value;
    }

    private static void forEachStack(Player player, java.util.function.Consumer<ItemStack> action) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) action.accept(inventory.getItem(i));
    }

    private HoardingBagEffects() {}
}
