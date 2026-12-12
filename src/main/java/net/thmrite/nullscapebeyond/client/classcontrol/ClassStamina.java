package net.thmrite.nullscapebeyond.client.classcontrol;

public final class ClassStamina {
    public static boolean isActive() {
        if (ChargerController.hasClass) return ChargerController.isActive();
        if (GliderController.hasClass) return GliderController.isStaminaActive();
        return DiverController.isStaminaActive();
    }

    public static float value() {
        if (ChargerController.hasClass) return ChargerController.stamina;
        if (GliderController.hasClass) return GliderController.stamina;
        return DiverController.stamina;
    }

    public static float max() {
        if (ChargerController.hasClass) return ChargerController.maxStamina;
        if (GliderController.hasClass) return GliderController.maxStamina;
        return DiverController.maxStamina;
    }

    /** True while the class is spending stamina (the bar is white), false while it recovers (yellow). */
    public static boolean using() {
        if (ChargerController.hasClass) return ChargerController.charging;
        if (GliderController.hasClass) return GliderController.gliding;
        return DiverController.diving || DiverController.sliding;
    }

    private ClassStamina() {}
}
