package net.thmrite.nullscapebeyond.client.classcontrol;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.thmrite.nullscapebeyond.registry.ModSounds;

public class GliderLoopSound extends AbstractTickableSoundInstance {
    public enum Kind { WIND, WARN }

    private final Kind kind;

    public GliderLoopSound(Kind kind) {
        super(kind == Kind.WIND ? SoundEvents.ELYTRA_FLYING : ModSounds.GLIDER_WARN.get(),
                SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.kind = kind;
        this.looping = true;
        this.delay = 0;
        this.volume = kind == Kind.WIND ? 0.1f : 1.0f;
        this.pitch = 1.0f;
    }

    @Override
    public void tick() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !p.isAlive() || !GliderController.gliding
                || (kind == Kind.WARN && !GliderController.staminaCritical())) {
            stop();
            return;
        }
        this.x = p.getX();
        this.y = p.getY();
        this.z = p.getZ();
        if (kind == Kind.WIND) {
            float s = GliderController.speed; // blocks per tick
            this.volume = Mth.clamp((s - 0.1f) / 1.2f, 0.05f, 1.0f);
            this.pitch = 0.6f + Mth.clamp(s / 2.5f, 0f, 1f) * 0.9f;
        }
    }
}
