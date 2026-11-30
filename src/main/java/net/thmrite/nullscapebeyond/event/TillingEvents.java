package net.thmrite.nullscapebeyond.event;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.registry.ModBlocks;


@EventBusSubscriber(modid = NullscapeBeyond.MODID)
public final class TillingEvents {
    public static final TagKey<Block> TILLABLE = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "tillable"));

    private TillingEvents() {
    }

    @SubscribeEvent
    public static void onTill(BlockEvent.BlockToolModificationEvent event) {
        if (event.getItemAbility() != ItemAbilities.HOE_TILL || !event.getState().is(TILLABLE)) return;
        if (event.getContext().getClickedFace() == Direction.DOWN) return;
        if (!event.getLevel().getBlockState(event.getPos().above()).isAir()) return;
        event.setFinalState(ModBlocks.NULLSOIL_FARMLAND.get().defaultBlockState());
    }
}
