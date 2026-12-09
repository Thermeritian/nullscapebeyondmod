package net.thmrite.nullscapebeyond.registry;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.thmrite.nullscapebeyond.NullscapeBeyond;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, NullscapeBeyond.MODID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MART_DROP =
            PARTICLES.register("mart_drop", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VIRIDIAN_RESIN_DRIP =
            PARTICLES.register("viridian_resin_drip", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RAZORFEATHER =
            PARTICLES.register("razorfeather", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLOWER_PETAL =
            PARTICLES.register("flower_crown_petal", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CLOAK_PART =
            PARTICLES.register("shadow_cloak_part", () -> new SimpleParticleType(false));

    private ModParticles() {}
}