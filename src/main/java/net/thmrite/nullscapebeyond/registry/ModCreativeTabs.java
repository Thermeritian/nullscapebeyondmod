package net.thmrite.nullscapebeyond.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.thmrite.nullscapebeyond.NullscapeBeyond;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NullscapeBeyond.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ACCESSORIES =
            TABS.register("accessories", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nscapebeyond.accessories"))
                    .icon(() -> new ItemStack(ModItems.ORB.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.DIVER_HELMET.get());
                        output.accept(ModItems.CHARGER_BOOTS.get());
                        output.accept(ModItems.GLIDER_KIT.get());
                        output.accept(ModItems.ORB.get());
                        output.accept(ModItems.PROPELLER_HAT.get());
                        output.accept(ModItems.HOARDING_BAG.get());
                        output.accept(ModItems.RESERVE_CANTEEN.get());
                        output.accept(ModItems.AVIATOR_GLASSES.get());
                        output.accept(ModItems.SHADOW_CLOAK.get());
                        output.accept(ModItems.POCKET_BELL.get());
                        output.accept(ModItems.MONOCLE.get());
                        output.accept(ModItems.APRON.get());
                        output.accept(ModItems.FLOWER_CROWN.get());
                        output.accept(ModItems.SHARK_TAIL.get());
                        output.accept(ModItems.NINJA_BELT.get());

                    })
                    .build());
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TOOLS =
            TABS.register("tools", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nscapebeyond.tools"))
                    .icon(() -> new ItemStack(ModItems.MART_BUCKET.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.MART_BUCKET.get());
                        output.accept(ModFluids.NULQUA.bucket().get());
                        output.accept(ModBlocks.NULLFLAME_TORCH_ITEM.get());
                        output.accept(ModBoats.AZURE.boatItem().get());
                        output.accept(ModBoats.AZURE.chestBoatItem().get());
                        output.accept(ModBoats.VIRIDIAN.boatItem().get());
                        output.accept(ModBoats.VIRIDIAN.chestBoatItem().get());
                    })
                    .build());
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MATERIALS =
            TABS.register("materials", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nscapebeyond.materials"))
                    .icon(() -> new ItemStack(ModFluids.NULQUA.bottle().get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.VIRIDIAN_RESIN.get());
                        output.accept(ModFluids.NULQUA.bottle().get());
                        output.accept(ModItems.NULLFLAME_BOTTLE.get());
                        output.accept(ModItems.BLIGHTED_ASH.get());
                        output.accept(ModItems.BLIGHTED_BRICK.get());
                        output.accept(ModItems.BLIGHTED_VIAL.get());
                        output.accept(ModItems.STILLCLAY_SHARD.get());
                        output.accept(ModItems.PALE_SALT.get());
                        output.accept(ModItems.LINEN.get());
                        output.accept(ModItems.LINEN_SEEDS.get());
                        output.accept(ModItems.EMBERQUILL.get());
                        output.accept(ModItems.MULL_HORN.get());
                    })
                    .build());
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FOOD =
            TABS.register("Food", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nscapebeyond.food"))
                    .icon(() -> new ItemStack(ModItems.NULLAPPLE.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.NULLAPPLE.get());
                        output.accept(ModItems.DEEPONION_COOKED.get());
                        output.accept(ModItems.ROSSA_KALE.get());
                        output.accept(ModItems.GILDED_MUSHROOM_COOKED.get());
                        output.accept(ModItems.RAW_HAM.get());
                        output.accept(ModItems.COOKED_HAM.get());
                        output.accept(ModItems.RAW_MULL_BEEF.get());
                        output.accept(ModItems.MULL_SKEWER.get());
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SPAWN_EGGS =
            TABS.register("spawn_eggs", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nscapebeyond.spawn_eggs"))
                    .icon(() -> new ItemStack(ModItems.MART_SPAWN_EGG.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.MART_SPAWN_EGG.get());
                        output.accept(ModItems.INFESTOR_SPAWN_EGG.get());
                        output.accept(ModItems.RAZORBLOOM_SPAWN_EGG.get());
                        output.accept(ModItems.CHIRPER_SPAWN_EGG.get());
                        output.accept(ModItems.MULL_SPAWN_EGG.get());
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BLOCKS =
            TABS.register("blocks", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nscapebeyond.blocks"))
                    .icon(() -> new ItemStack(ModBlocks.TILE.get()))
                    .displayItems((params, output) -> {
                        //level blocks
                        output.accept(ModBlocks.NULLSTONE.get());
                        output.accept(ModBlocks.NULLSTONE_SLAB.get());
                        output.accept(ModBlocks.NULLSTONE_STAIRS.get());
                        output.accept(ModBlocks.TILE.get());
                        output.accept(ModBlocks.TILE_SLAB.get());
                        output.accept(ModBlocks.TILE_STAIRS.get());
                        output.accept(ModBlocks.SPAWN.get());
                        //terrain
                        ModBlocks.AZURE.acceptItems(output::accept);
                        ModBlocks.VIRIDIAN.acceptItems(output::accept);
                        output.accept(ModBlocks.AZURE_LEAVES_HANGING_ITEM.get());
                        ModBlocks.TERRAIN_ITEMS.forEach(s -> output.accept(s.get()));
                        ModBlocks.FLORA_ITEMS.forEach(s -> output.accept(s.get()));

                    })
                    .build());
}
