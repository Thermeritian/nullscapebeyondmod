package net.thmrite.nullscapebeyond.accessory;

/** Every balance number of the normal accessories in one place. (Plain constants: turn into attributes if you want to tweak them in-game.) */
public final class AccessoryTuning {
    // Flower Crown
    public static final float CROWN_REGEN_BONUS = 0.5f;          // natural regeneration heals 50% more
    public static final int CROWN_SURVIVE_COOLDOWN = 20 * 300;   // ticks (5 minutes)
    public static final float CROWN_SURVIVE_HEALTH = 1.0f;       // half a heart

    // Aviator Glasses
    public static final double AVIATOR_REDUCTION = 0.8;          // removes 80% of the random deviation
    public static final double AVIATOR_MAX_DEVIATION_DEG = 6.0;  // wider deviations (multishot, deliberate spread) are left alone

    // Apron
    public static final float APRON_EXTRA_SATURATION = 3.0f;
    public static final int APRON_FURNACE_XP_MULTIPLIER = 4;

    // Reserve Canteen
    public static final float CANTEEN_EXHAUSTION_REDUCTION = 0.35f;

    // Shadow Cloak
    public static final int CLOAK_CHARGE_TICKS = 20 * 8;
    public static final float CLOAK_DAMAGE_MULTIPLIER = 0.5f;

    // Pocket Bell
    public static final int BELL_COOLDOWN = 20 * 30;

    // Hoarding Bag
    public static final int BAG_LOOTING_PER_BAG = 1;
    public static final int BAG_STACK_SIZE = 32;

    private AccessoryTuning() {}
}
