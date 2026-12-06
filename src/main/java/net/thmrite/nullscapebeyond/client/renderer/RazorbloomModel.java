package net.thmrite.nullscapebeyond.client.renderer;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.entity.RazorbloomEntity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;

public class RazorbloomModel extends GeoModel<RazorbloomEntity> {
    private static final ResourceLocation MODEL = ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "geo/entity/razorbloom.geo.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "textures/entity/razorbloom.png");
    private static final ResourceLocation ANIMATION = ResourceLocation.fromNamespaceAndPath(NullscapeBeyond.MODID, "animations/entity/razorbloom.animation.json");

    @Override public ResourceLocation getModelResource(RazorbloomEntity a) { return MODEL; }
    @Override public ResourceLocation getTextureResource(RazorbloomEntity a) { return TEXTURE; }
    @Override public ResourceLocation getAnimationResource(RazorbloomEntity a) { return ANIMATION; }

    @Override
    public void setCustomAnimations(RazorbloomEntity animatable, long instanceId, AnimationState<RazorbloomEntity> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        if (animatable.isScreaming()) return;
        var neck = getAnimationProcessor().getBone("Neck");
        if (neck == null) return;
        var data = state.getData(DataTickets.ENTITY_MODEL_DATA);
        float yaw = Mth.clamp(data.netHeadYaw(), -70.0F, 70.0F);
        float pitch = Mth.clamp(data.headPitch(), -45.0F, 45.0F);
        neck.setRotX(neck.getRotX() + pitch * Mth.DEG_TO_RAD);
        neck.setRotY(neck.getRotY() + yaw * Mth.DEG_TO_RAD);
    }
}
