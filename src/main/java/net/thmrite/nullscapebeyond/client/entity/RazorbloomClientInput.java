package net.thmrite.nullscapebeyond.client.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.entity.RazorbloomEntity;

@EventBusSubscriber(modid = NullscapeBeyond.MODID, value = Dist.CLIENT)
public class RazorbloomClientInput {
    @SubscribeEvent
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) return;

        RazorbloomEntity bird = null;
        for (Entity e : player.getPassengers()) {
            if (e instanceof RazorbloomEntity r && r.isTame() && r.isOwnedBy(player)) { bird = r; break; }
        }
        if (bird == null) return;

        HitResult hit = mc.hitResult;
        boolean aimedAtBird = hit instanceof EntityHitResult ehr && ehr.getEntity() == bird;
        boolean nothingTargeted = hit == null || hit.getType() == HitResult.Type.MISS;
        boolean lookingUp = player.getXRot() <= -45.0F;
        if (!(aimedAtBird || nothingTargeted || lookingUp)) return;

        mc.gameMode.interact(player, bird, InteractionHand.MAIN_HAND);
        event.setSwingHand(true);
        event.setCanceled(true);
    }
}
