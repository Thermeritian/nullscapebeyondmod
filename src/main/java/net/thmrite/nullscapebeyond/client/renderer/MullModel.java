package net.thmrite.nullscapebeyond.client.renderer;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.entity.MullEntity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;

public class MullModel extends GeoModel<MullEntity> {
    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "geo/entity/mull.geo.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "textures/entity/mull.png");
    private static final ResourceLocation ANIMATION = ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "animations/entity/mull.animation.json");

    // head tracking limits (degrees) and direction signs: flip a sign to -1.0F if that axis looks inverted
    private static final float YAW_LIMIT = 45.0F;
    private static final float PITCH_LIMIT = 20.0F;
    private static final float YAW_SIGN = 1.0F;
    private static final float PITCH_SIGN = 1.0F;

    // per-instance memory of what we added to the neck last frame: {writtenX, writtenY, deltaX, deltaY}
    private final Map<Long, float[]> lastAdded = new HashMap<>();

    @Override public ResourceLocation getModelResource(MullEntity a) { return MODEL; }
    @Override public ResourceLocation getTextureResource(MullEntity a) { return TEXTURE; }
    @Override public ResourceLocation getAnimationResource(MullEntity a) { return ANIMATION; }

    @Override
    public void setCustomAnimations(MullEntity animatable, long instanceId, AnimationState<MullEntity> state) {
        super.setCustomAnimations(animatable, instanceId, state);

        // snapped-off horns disappear (and come back when they regrow)
        var left = getAnimationProcessor().getBone("Left_Horn");
        if (left != null) { left.setHidden(!animatable.hasLeftHorn()); left.setChildrenHidden(!animatable.hasLeftHorn()); }
        var right = getAnimationProcessor().getBone("Right_Horn");
        if (right != null) { right.setHidden(!animatable.hasRightHorn()); right.setChildrenHidden(!animatable.hasRightHorn()); }

        // neck follows what the mull looks at, except while shoving/eating/drinking (those animations own the neck)
        var neck = getAnimationProcessor().getBone("Neck");
        if (neck == null) return;
        if (lastAdded.size() > 256) lastAdded.clear();
        float[] s = lastAdded.computeIfAbsent(instanceId, k -> new float[] { Float.NaN, Float.NaN, 0.0F, 0.0F });

        float baseX = neck.getRotX();
        float baseY = neck.getRotY();
        if (baseX == s[0]) baseX -= s[2];   // animation didn't overwrite this frame -> remove our previous offset
        if (baseY == s[1]) baseY -= s[3];

        float dx = 0.0F;
        float dy = 0.0F;
        if (animatable.getAction() == MullEntity.Action.NONE) {
            var data = state.getData(DataTickets.ENTITY_MODEL_DATA);
            dy = Mth.clamp(data.netHeadYaw(), -YAW_LIMIT, YAW_LIMIT) * Mth.DEG_TO_RAD * YAW_SIGN;
            dx = Mth.clamp(data.headPitch(), -PITCH_LIMIT, PITCH_LIMIT) * Mth.DEG_TO_RAD * PITCH_SIGN;
        }
        float nx = baseX + dx;
        float ny = baseY + dy;
        neck.setRotX(nx);
        neck.setRotY(ny);
        s[0] = nx; s[1] = ny; s[2] = dx; s[3] = dy;
    }
}
