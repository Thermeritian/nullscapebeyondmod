package net.thmrite.nullscapebeyond.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.thmrite.nullscapebeyond.NullscapeBeyond;

import net.thmrite.nullscapebeyond.entity.*;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, NullscapeBeyond.MODID);

    //Beacon
    public static final DeferredHolder<EntityType<?>, EntityType<BeaconEntity>> BEACON =
            ENTITIES.register("beacon", () -> EntityType.Builder
                    .<BeaconEntity>of(BeaconEntity::new, MobCategory.MISC)
                    .sized(2.0f, 0.2f)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .noSave()
                    .fireImmune()
                    .build("beacon"));

    // Charger Platform
    public static final DeferredHolder<EntityType<?>, EntityType<ChargerPlatformEntity>> CHARGER_PLATFORM =
            ENTITIES.register("charger_platform", () -> EntityType.Builder
                    .<ChargerPlatformEntity>of(ChargerPlatformEntity::new, MobCategory.MISC)
                    .sized(2.0f, 0.2f)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .noSave()
                    .fireImmune()
                    .build("charger_platform"));

    // Mart
    public static final DeferredHolder<EntityType<?>, EntityType<MartEntity>> MART =
            ENTITIES.register("mart", () -> EntityType.Builder
                    .<MartEntity>of(MartEntity::new, MobCategory.CREATURE)
                    .sized(0.8f, 0.8f)
                    .eyeHeight(0.5f)
                    .clientTrackingRange(10)
                    .build("mart"));

    // Water Jolt
    public static final DeferredHolder<EntityType<?>, EntityType<WaterJoltEntity>> WATER_JOLT =
            ENTITIES.register("water_jolt", () -> EntityType.Builder
                    .<WaterJoltEntity>of(WaterJoltEntity::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f)
                    .clientTrackingRange(4)
                    .updateInterval(1)
                    .noSave()
                    .fireImmune()
                    .build("water_jolt"));

    // Infestor
    public static final DeferredHolder<EntityType<?>, EntityType<InfestorEntity>> INFESTOR =
            ENTITIES.register("infestor", () -> EntityType.Builder.of(InfestorEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 0.6F)
                    .eyeHeight(0.65F)
                    .clientTrackingRange(8)
                    .build("infestor"));

    //Razorbloom
    public static final DeferredHolder<EntityType<?>, EntityType<RazorbloomEntity>> RAZORBLOOM = ENTITIES.register("razorbloom",
            () -> EntityType.Builder.of(RazorbloomEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 0.5F)
                    .eyeHeight(0.7F)
                    .clientTrackingRange(10)
                    .build(NullscapeBeyond.MODID + ":razorbloom"));

    //Chirper
    public static final DeferredHolder<EntityType<?>, EntityType<ChirperEntity>> CHIRPER = ENTITIES.register("chirper",
            () -> EntityType.Builder.of(ChirperEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.8F)      // ajuste ao tamanho real do modelo
                    .eyeHeight(0.6F)
                    .clientTrackingRange(10)
                    .build(NullscapeBeyond.MODID + ":chirper"));

    //Mull
    public static final DeferredHolder<EntityType<?>, EntityType<MullEntity>> MULL = ENTITIES.register("mull",
            () -> EntityType.Builder.of(MullEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.5F)      // ajuste ao tamanho real do modelo
                    .eyeHeight(1.3F)
                    .clientTrackingRange(10)
                    .build(NullscapeBeyond.MODID + ":mull"));

    private ModEntities() {}
}