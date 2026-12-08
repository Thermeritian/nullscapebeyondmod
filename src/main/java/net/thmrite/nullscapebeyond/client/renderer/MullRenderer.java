package net.thmrite.nullscapebeyond.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.thmrite.nullscapebeyond.entity.MullEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MullRenderer extends GeoEntityRenderer<MullEntity> {
    public MullRenderer(EntityRendererProvider.Context context) {
        super(context, new MullModel());
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(MullEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        boolean baby = entity.isBaby();
        this.shadowRadius = baby ? 0.25F : 0.5F;
        poseStack.pushPose();
        if (baby) poseStack.scale(0.5F, 0.5F, 0.5F);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }
}
