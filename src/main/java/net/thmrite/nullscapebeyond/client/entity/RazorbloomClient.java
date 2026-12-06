package net.thmrite.nullscapebeyond.client.entity;

import net.minecraft.client.Minecraft;
import net.thmrite.nullscapebeyond.client.sound.RazorbloomYellSoundInstance;
import net.thmrite.nullscapebeyond.entity.RazorbloomEntity;

public final class RazorbloomClient {
    private RazorbloomClient() { }

    public static void startYell(RazorbloomEntity bird) {
        Minecraft.getInstance().getSoundManager().play(new RazorbloomYellSoundInstance(bird));
    }
}
