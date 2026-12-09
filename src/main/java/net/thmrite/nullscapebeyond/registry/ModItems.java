package net.thmrite.nullscapebeyond.registry;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.WaterFluid;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.accessory.ClassAccessory;
import net.thmrite.nullscapebeyond.accessory.ClassSensitiveAccessory;
import net.thmrite.nullscapebeyond.accessory.GeoAccessoryItem;
import net.thmrite.nullscapebeyond.accessory.NormalAccessory;
import net.minecraft.world.item.ItemNameBlockItem;
import net.thmrite.nullscapebeyond.accessory.classaccessory.*;
import net.thmrite.nullscapebeyond.item.*;

import java.util.List;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NullscapeBeyond.MODID);

    //accessories
    //class accessories
    public static final DeferredItem<ChargerBoots> CHARGER_BOOTS =
            ITEMS.register("charger_boots", () -> new ChargerBoots(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DiverHelmet> DIVER_HELMET =
            ITEMS.register("diver_helmet", () -> new DiverHelmet(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<WantedHat> WANTED_HAT =
            ITEMS.register("wanted_hat", () -> new WantedHat(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<GliderKit> GLIDER_KIT =
            ITEMS.register("glider_kit", () -> new GliderKit(new Item.Properties().stacksTo(1)));

    public static List<ClassAccessory> classAccessories() {
        return List.of(CHARGER_BOOTS.get(), DIVER_HELMET.get(), WANTED_HAT.get(), GLIDER_KIT.get());
    }
    //normal accessories
    public static final DeferredItem<NormalAccessory> ORB =
            ITEMS.register("orb", () -> new NormalAccessory(new Item.Properties().stacksTo(1), "extra", "orb"));
    public static final DeferredItem<ClassSensitiveAccessory> SHARK_TAIL =
            ITEMS.register("shark_tail", () -> new ClassSensitiveAccessory(new Item.Properties().stacksTo(1), "extra", "shark_tail"));
    public static final DeferredItem<ClassSensitiveAccessory> NINJA_BELT =
            ITEMS.register("ninja_belt", () -> new ClassSensitiveAccessory(new Item.Properties().stacksTo(1), "extra", "ninja_belt"));
    public static final DeferredItem<NormalAccessory> PROPELLER_HAT =
            ITEMS.register("propeller_hat", () -> new NormalAccessory(new Item.Properties().stacksTo(1), "head", "propeller_hat"));
    public static final DeferredItem<NormalAccessory> MONOCLE =
            ITEMS.register("monocle", () -> new NormalAccessory(new Item.Properties().stacksTo(1), "head", "monocle"));
    public static final DeferredItem<NormalAccessory> FLOWER_CROWN =
            ITEMS.register("flower_crown", () -> new NormalAccessory(new Item.Properties().stacksTo(1), "head", "flower_crown"));
    public static final DeferredItem<NormalAccessory> AVIATOR_GLASSES =
            ITEMS.register("aviator_glasses", () -> new NormalAccessory(new Item.Properties().stacksTo(1), "head", "aviator_glasses"));
    public static final DeferredItem<NormalAccessory> APRON =
            ITEMS.register("apron", () -> new NormalAccessory(new Item.Properties().stacksTo(1), "torso", "apron"));
    public static final DeferredItem<NormalAccessory> SHADOW_CLOAK =
            ITEMS.register("shadow_cloak", () -> new NormalAccessory(new Item.Properties().stacksTo(1), "torso", "shadow_cloak"));
    public static final DeferredItem<NormalAccessory> RESERVE_CANTEEN =
            ITEMS.register("reserve_canteen", () -> new NormalAccessory(new Item.Properties().stacksTo(1), "extra", "reserve_canteen"));
    public static final DeferredItem<NormalAccessory> POCKET_BELL =
            ITEMS.register("pocket_bell", () -> new NormalAccessory(new Item.Properties().stacksTo(1), "extra", "pocket_bell"));
    public static final DeferredItem<NormalAccessory> HOARDING_BAG =
            ITEMS.register("hoarding_bag", () -> new NormalAccessory(new Item.Properties().stacksTo(1), "extra", "hoarding_bag"));

    //add everything in here
    public static List<GeoAccessoryItem> geoAccessories() {
        return List.of(
                CHARGER_BOOTS.get(), DIVER_HELMET.get(), WANTED_HAT.get(), GLIDER_KIT.get(),
                ORB.get(), SHARK_TAIL.get(), NINJA_BELT.get(), PROPELLER_HAT.get(), MONOCLE.get(),
                FLOWER_CROWN.get(), AVIATOR_GLASSES.get(), APRON.get(), SHADOW_CLOAK.get(),
                RESERVE_CANTEEN.get(), POCKET_BELL.get(), HOARDING_BAG.get());
    }


    //items
    //materials
    public static final DeferredItem<Item> VIRIDIAN_RESIN = ITEMS.registerSimpleItem("viridian_resin");
    public static final DeferredItem<Item> BLIGHTED_ASH = ITEMS.registerSimpleItem("blighted_ash");
    public static final DeferredItem<Item> BLIGHTED_BRICK = ITEMS.registerSimpleItem("blighted_brick");
    public static final DeferredItem<Item> BLIGHTED_VIAL = ITEMS.registerSimpleItem("blighted_vial");
    public static final DeferredItem<Item> STILLCLAY_SHARD = ITEMS.register("stillclay_shard",
            () -> new StillclayShardItem(new Item.Properties()));
    public static final DeferredItem<Item> NULLFLAME_BOTTLE = ITEMS.register("nullflame_bottle",
            () -> new NullflameBottleItem(new Item.Properties()));
    public static final DeferredItem<Item> PALE_SALT = ITEMS.registerSimpleItem("pale_salt");
    public static final DeferredItem<Item> LINEN = ITEMS.registerSimpleItem("linen");
    public static final DeferredItem<Item> EMBERQUILL = ITEMS.register("emberquill", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> MULL_HORN = ITEMS.register("mull_horn", () -> new Item(new Item.Properties()));
    
    //seeds
    public static final DeferredItem<Item> LINEN_SEEDS = ITEMS.register("linen_seeds",
            () -> new ItemNameBlockItem(ModBlocks.LINEN.get(), new Item.Properties()));


    //food
    public static final DeferredItem<Item> NULLAPPLE = ITEMS.registerSimpleItem("nullapple",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> ROSSA_KALE = ITEMS.registerSimpleItem("rossa_kale",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> DEEPONION_COOKED = ITEMS.registerSimpleItem("deeponion_cooked",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build()));
    public static final DeferredItem<Item> GILDED_MUSHROOM_COOKED = ITEMS.registerSimpleItem("gilded_mushroom_cooked",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F)
                    .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 10 * 20), 0.01F).build()));   // 1/100 chance of 10 s of nausea
    public static final DeferredItem<Item> RAW_HAM = ITEMS.register("raw_ham", () -> new Item(new Item.Properties().food(
            new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F)
                    .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 600, 0), 0.3F).build())));
    public static final DeferredItem<Item> COOKED_HAM = ITEMS.register("cooked_ham", () -> new Item(new Item.Properties().food(
            new FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).build())));
    public static final DeferredItem<Item> RAW_MULL_BEEF = ITEMS.register("raw_mull_beef", () -> new Item(new Item.Properties().food(
            new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build())));
    public static final DeferredItem<Item> MULL_SKEWER = ITEMS.register("mull_skewer", () -> new Item(new Item.Properties().food(
            new FoodProperties.Builder().nutrition(8).saturationModifier(0.8F).build())));

    //tools
    public static final DeferredItem<MartBucketItem> MART_BUCKET =
            ITEMS.register("mart_bucket", () -> new MartBucketItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> FLINT_AND_STILLCLAY = ITEMS.register("flint_and_stillclay",
            () -> new FlintAndStillclayItem(new Item.Properties().durability(64)));
    //spawn eggs
    public static final DeferredItem<DeferredSpawnEggItem> MART_SPAWN_EGG =
            ITEMS.register("mart_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.MART, 0x3A7BD5, 0x9BE3FF, new Item.Properties()));
    public static final DeferredItem<Item> INFESTOR_SPAWN_EGG = ITEMS.register("infestor_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.INFESTOR, 0x1B1033, 0xD9C2FF, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> RAZORBLOOM_SPAWN_EGG = ITEMS.register("razorbloom_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.RAZORBLOOM, 0xE0457B, 0x3B2A5C, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> CHIRPER_SPAWN_EGG = ITEMS.register("chirper_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.CHIRPER, 0xFF2400, 0xCC5500, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> MULL_SPAWN_EGG = ITEMS.register("mull_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.MULL, 0x8C6A4A, 0xE8DCC4, new Item.Properties()));

    private ModItems() {}
}
