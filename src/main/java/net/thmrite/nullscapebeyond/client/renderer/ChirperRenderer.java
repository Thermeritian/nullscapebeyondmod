package net.thmrite.nullscapebeyond.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.thmrite.nullscapebeyond.entity.ChirperEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ChirperRenderer extends GeoEntityRenderer<ChirperEntity> {
    public ChirperRenderer(EntityRendererProvider.Context context) {
        super(context, new ChirperModel());
        this.shadowRadius = 0.25F;
    }

    @Override
    public void render(ChirperEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        boolean baby = entity.isBaby();
        this.shadowRadius = baby ? 0.125F : 0.25F;
        poseStack.pushPose();
        if (baby) poseStack.scale(0.5F, 0.5F, 0.5F);
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }
}
