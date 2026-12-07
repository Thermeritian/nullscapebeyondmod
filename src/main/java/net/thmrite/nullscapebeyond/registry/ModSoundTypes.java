package net.thmrite.nullscapebeyond.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.common.util.DeferredSoundType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.thmrite.nullscapebeyond.NullscapeBeyond;

public final class ModSoundTypes {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, NullscapeBeyond.MODID);

    private static DeferredHolder<SoundEvent, SoundEvent> event(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, name)));
    }

    private static SoundType type(String name) {
        return new DeferredSoundType(1.0F, 1.0F,
                event("block." + name + ".break"),
                event("block." + name + ".step"),
                event("block." + name + ".place"),
                event("block." + name + ".hit"),
                event("block." + name + ".fall"));
    }

    public static final SoundType NULLGRASS = type("nullgrass");
    public static final SoundType NULLSOIL = type("nullsoil");
    public static final SoundType NULLSLATE = type("nullslate");

    private ModSoundTypes() {
    }
}
