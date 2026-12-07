package net.thmrite.nullscapebeyond.event.entity;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.entity.ChirperEntity;
import net.thmrite.nullscapebeyond.registry.ModEntities;

@EventBusSubscriber(modid = NullscapeBeyond.MODID)
public class ChirperEvents {
    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.CHIRPER.get(), ChirperEntity.createAttributes().build());
    }
}
