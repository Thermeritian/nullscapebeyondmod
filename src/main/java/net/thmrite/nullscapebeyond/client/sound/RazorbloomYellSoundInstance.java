package net.thmrite.nullscapebeyond.client.sound;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.thmrite.nullscapebeyond.entity.RazorbloomEntity;
import net.thmrite.nullscapebeyond.registry.ModSounds;

/** The 15 s yell, glued to the bird (follows the player's head) and cut short if the scream ends early. */
public class RazorbloomYellSoundInstance extends AbstractTickableSoundInstance {
    private final RazorbloomEntity bird;

    public RazorbloomYellSoundInstance(RazorbloomEntity bird) {
        super(ModSounds.RAZORBLOOM_YELL.get(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.bird = bird;
        this.looping = false;
        this.delay = 0;
        this.volume = 2.0F;   // >1 also extends the audible range
        this.pitch = 1.0F;
        this.x = bird.getX();
        this.y = bird.getY();
        this.z = bird.getZ();
    }

    @Override
    public void tick() {
        if (bird.isRemoved() || !bird.isScreaming()) {
            stop();
            return;
        }
        this.x = bird.getX();
        this.y = bird.getY();
        this.z = bird.getZ();
    }
}
