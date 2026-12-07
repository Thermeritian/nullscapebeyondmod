package net.thmrite.nullscapebeyond.client.renderer;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.entity.ChirperEntity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;

import java.util.HashMap;
import java.util.Map;

public class ChirperModel extends GeoModel<ChirperEntity> {
    private static final float YAW_LIMIT = 50.0F;
    private static final float PITCH_LIMIT = 25.0F;
    private static final float YAW_SIGN = 1.0F;
    private static final float PITCH_SIGN = 1.0F;

    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "geo/entity/chirper.geo.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "textures/entity/chirper.png");
    private static final ResourceLocation ANIMATION = ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "animations/entity/chirper.animation.json");

    @Override public ResourceLocation getModelResource(ChirperEntity a) { return MODEL; }
    @Override public ResourceLocation getTextureResource(ChirperEntity a) { return TEXTURE; }
    @Override public ResourceLocation getAnimationResource(ChirperEntity a) { return ANIMATION; }

    private final Map<Long, float[]> lastAdded = new HashMap<>();

    @Override
    public void setCustomAnimations(ChirperEntity animatable, long instanceId, AnimationState<ChirperEntity> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        var neck = getAnimationProcessor().getBone("Neck");
        if (neck == null) return;
        if (lastAdded.size() > 256) lastAdded.clear();
        float[] s = lastAdded.computeIfAbsent(instanceId, k -> new float[] { Float.NaN, Float.NaN, 0.0F, 0.0F });

        float baseX = neck.getRotX();
        float baseY = neck.getRotY();
        if (baseX == s[0]) baseX -= s[2];   // not overwritten by the animation this frame -> still holds our old offset
        if (baseY == s[1]) baseY -= s[3];

        var data = state.getData(DataTickets.ENTITY_MODEL_DATA);
        float dy = Mth.clamp(data.netHeadYaw(), -YAW_LIMIT, YAW_LIMIT) * Mth.DEG_TO_RAD * YAW_SIGN;
        float dx = Mth.clamp(data.headPitch(), -PITCH_LIMIT, PITCH_LIMIT) * Mth.DEG_TO_RAD * PITCH_SIGN;

        float nx = baseX + dx;
        float ny = baseY + dy;
        neck.setRotX(nx);
        neck.setRotY(ny);
        s[0] = nx; s[1] = ny; s[2] = dx; s[3] = dy;
    }
}
