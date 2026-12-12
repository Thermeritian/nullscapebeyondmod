package net.thmrite.nullscapebeyond.accessory.classaccessory;

import io.wispforest.accessories.api.AccessoriesCapability;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.thmrite.nullscapebeyond.accessory.ClassAccessory;
import net.thmrite.nullscapebeyond.registry.ModItems;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DataTickets;


public class GliderKit extends ClassAccessory {
    private static final RawAnimation IDLE_CLOSE = RawAnimation.begin().thenLoop("idle_close");
    private static final RawAnimation OPEN_THEN_FLY =
            RawAnimation.begin().then("open", Animation.LoopType.PLAY_ONCE).thenLoop("idle_fly");
    private static final RawAnimation CLOSE_THEN_IDLE =
            RawAnimation.begin().then("close", Animation.LoopType.PLAY_ONCE).thenLoop("idle_close");

    public GliderKit(Properties properties) {
        super(properties, "torso", "glider_kit", "glider");
    }

    @Override
    protected String idleAnimation() {
        return null; // registerControllers below drives all four animations
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 2, state -> {
            if (!(hasAnimation("idle_close") && hasAnimation("open") && hasAnimation("idle_fly") && hasAnimation("close"))) {
                return PlayState.STOP; // file or animations missing: stay static instead of throwing
            }
            Entity wearer = state.getData(DataTickets.ENTITY);
            boolean flying = wearer != null && wearer.isVisuallySwimming() && !wearer.isInWater();
            RawAnimation current = state.getController().getCurrentRawAnimation();

            if (flying) return state.setAndContinue(OPEN_THEN_FLY);
            if (current == OPEN_THEN_FLY || current == CLOSE_THEN_IDLE) return state.setAndContinue(CLOSE_THEN_IDLE);
            return state.setAndContinue(IDLE_CLOSE);
        }));
    }

    public static boolean isEquipped(LivingEntity entity) {
        AccessoriesCapability cap = AccessoriesCapability.get(entity);
        return cap != null && cap.isEquipped(ModItems.GLIDER_KIT.get());
    }
}
