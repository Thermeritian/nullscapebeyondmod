package net.thmrite.nullscapebeyond.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.thmrite.nullscapebeyond.entity.RazorbloomEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class RazorbloomRenderer extends GeoEntityRenderer<RazorbloomEntity> {
    public RazorbloomRenderer(EntityRendererProvider.Context context) {
        super(context, new RazorbloomModel());
        this.shadowRadius = 0.2F;
    }

    @Override
    public void render(RazorbloomEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.shadowRadius = entity.isPassenger() ? 0.0F : 0.2F; // no ground shadow while sitting on a head
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }
}
