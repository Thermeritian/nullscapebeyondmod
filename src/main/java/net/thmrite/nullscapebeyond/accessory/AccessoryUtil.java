package net.thmrite.nullscapebeyond.accessory;

import io.wispforest.accessories.api.AccessoriesCapability;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class AccessoryUtil {
    public static boolean isWorn(LivingEntity entity, Item item) {
        AccessoriesCapability cap = AccessoriesCapability.get(entity);
        return cap != null && cap.isEquipped(item);
    }

    /** How many copies of the item are worn (several Extra slots can each hold one). */
    public static int countWorn(LivingEntity entity, Item item) {
        AccessoriesCapability cap = AccessoriesCapability.get(entity);
        if (cap == null) return 0;
        int count = 0;
        for (var container : cap.getContainers().values()) {
            var items = container.getAccessories();
            for (int i = 0; i < items.getContainerSize(); i++) {
                ItemStack stack = items.getItem(i);
                if (stack.is(item)) count++;
            }
        }
        return count;
    }

    private AccessoryUtil() {}
}
