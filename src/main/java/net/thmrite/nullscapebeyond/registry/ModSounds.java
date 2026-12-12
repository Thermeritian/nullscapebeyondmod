package net.thmrite.nullscapebeyond.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.thmrite.nullscapebeyond.NullscapeBeyond;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, NullscapeBeyond.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> SOUNDTRACK_MENU = register("soundtrack.menu");


    //MENU
    public static final DeferredHolder<SoundEvent, SoundEvent> MENU_HOVER = register("menu.hover");
    public static final DeferredHolder<SoundEvent, SoundEvent> MENU_CLICK = register("menu.click");
    public static final DeferredHolder<SoundEvent, SoundEvent> MENU_RETURN = register("menu.return");

    //GENERIC MOVEMENT
    public static final DeferredHolder<SoundEvent, SoundEvent> GENERIC_JUMP = register("generic_jump");
    public static final DeferredHolder<SoundEvent, SoundEvent> GENERIC_AIRJUMP  = register("generic_extrajump");
    public static final DeferredHolder<SoundEvent, SoundEvent> GENERIC_LAND   = register("generic_land");


    // // CLASS // //
    //DIVER
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVER_DIVE  = register("diver_dive");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVER_JUMP  = register("diver_jump");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVER_SLIDE = register("diver_slide");   // looping, see DiverSlideSound


    //CHARGER
    public static final DeferredHolder<SoundEvent, SoundEvent> CHARGER_CHARGE = register("charger_charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHARGER_BRAKE  = register("charger_brake");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHARGER_BONK   = register("charger_bonk");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHIELD_BASH    = register("shield_bash");


    //GLIDER
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIDER_BONK  = register("glider_bonk");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIDER_CLOSE = register("glider_close");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIDER_JUMP  = register("glider_jump");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIDER_OPEN  = register("glider_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIDER_WARN  = register("glider_warn");   // loop

    //Bell
    public static final DeferredHolder<SoundEvent, SoundEvent> POCKET_BELL_RING = register("pocket_bell_ring");


    //ENTITIES
    //MART
    public static final DeferredHolder<SoundEvent, SoundEvent> MART_MERGE = register("entity.mart.merge");
    public static final DeferredHolder<SoundEvent, SoundEvent> MART_DEATH = register("entity.mart.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> MART_SHOOT = register("entity.mart.shoot");   // 3 variants in sounds.json

    //INFESTOR
    public static final DeferredHolder<SoundEvent, SoundEvent> INFESTOR_HISS = register("entity.infestor.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> INFESTOR_STEP = register("entity.infestor.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> INFESTOR_DEATH = register("entity.infestor.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> INFESTOR_CORRUPT = register("entity.infestor.corrupt");
    public static final DeferredHolder<SoundEvent, SoundEvent> INFESTOR_EXITS = register("entity.infestor.exits");
    public static final DeferredHolder<SoundEvent, SoundEvent> INFESTOR_LEAP = register("entity.infestor.leap");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOIDBOUND_IDLE = register("effect.voidbound.idle");

    //RAZORBLOOM
    public static final DeferredHolder<SoundEvent, SoundEvent> RAZORBLOOM_DEATH = register("entity.razorbloom.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAZORBLOOM_HURT  = register("entity.razorbloom.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAZORBLOOM_FLAP  = register("entity.razorbloom.flap");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAZORBLOOM_YELL  = register("entity.razorbloom.yell");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAZORBLOOM_SING  = register("entity.razorbloom.sing");

    //CHIRPER
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIRPER_DEATH = register("entity.chirper.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIRPER_HURT  = register("entity.chirper.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIRPER_IDLE  = register("entity.chirper.idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIRPER_STEP  = register("entity.chirper.step");

    //Mull
    public static final DeferredHolder<SoundEvent, SoundEvent> MULL_DEATH = register("entity.mull.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> MULL_HURT  = register("entity.mull.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MULL_IDLE  = register("entity.mull.idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> MULL_STEP  = register("entity.mull.step");

    //PROJECTILES
    // WATER JOLT
    public static final DeferredHolder<SoundEvent, SoundEvent> WATER_JOLT_HIT = register("entity.water_jolt.hit");

    //BEACON
    public static final DeferredHolder<SoundEvent, SoundEvent> BEACON_ENTER = register("entity.beacon.enter");
    public static final DeferredHolder<SoundEvent, SoundEvent> BEACON_IDLE = register("entity.beacon.idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> BEACON_SPAWN = register("entity.beacon.spawn");


    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, name)));
    }
}