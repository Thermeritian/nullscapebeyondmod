package net.thmrite.nullscapebeyond.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.thmrite.nullscapebeyond.NullscapeBeyond;

public final class ModTags {
    public static final TagKey<Block> CHARGER_PASSABLE = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "charger_passable")
    );
    public static final TagKey<Item> COOKED_FOODS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "cooked_foods"));
    public static final TagKey<Item> HOARDING_STACKABLE = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "hoarding_bag_stackable"));

    private ModTags() {}
}
