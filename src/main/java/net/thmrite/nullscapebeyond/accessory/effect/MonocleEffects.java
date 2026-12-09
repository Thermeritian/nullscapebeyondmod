package net.thmrite.nullscapebeyond.accessory.effect;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.thmrite.nullscapebeyond.NullscapeBeyond;
import net.thmrite.nullscapebeyond.accessory.AccessoryUtil;
import net.thmrite.nullscapebeyond.registry.ModItems;

@EventBusSubscriber(modid = NullscapeBeyond.MODID, value = Dist.CLIENT)
public final class MonocleEffects {
    private static final int MAX_STEPS = 120;

    private static boolean worn;

    private record Shot(double speed, float pitchOffset, double gravity, double drag) {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        worn = player != null && AccessoryUtil.isWorn(player, ModItems.MONOCLE.get());
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (!worn || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        Shot shot = currentShot(player);
        if (shot == null) return;

        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        List<Vec3> path = new ArrayList<>();
        boolean hitEntity = simulate(mc.level, player, shot, pt, path);
        draw(event, mc, path, hitEntity);
    }

    /** What the player is currently aiming, if anything. */
    private static Shot currentShot(LocalPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            boolean using = player.isUsingItem() && player.getUsedItemHand() == hand;

            if (stack.getItem() instanceof BowItem) {
                if (using) {
                    float power = BowItem.getPowerForTime(player.getTicksUsingItem());
                    if (power >= 0.1f) return new Shot(power * 3.0, 0f, 0.05, 0.99);
                }
            } else if (stack.getItem() instanceof CrossbowItem) {
                if (CrossbowItem.isCharged(stack)) {
                    boolean rocket = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)
                            .contains(Items.FIREWORK_ROCKET);
                    return rocket ? new Shot(1.6, 0f, 0.0, 1.0) : new Shot(3.15, 0f, 0.05, 0.99);
                }
            } else if (stack.getItem() instanceof TridentItem) {
                if (using && player.getTicksUsingItem() >= 10) return new Shot(2.5, 0f, 0.05, 0.99);
            } else if (stack.is(Items.SNOWBALL) || stack.is(Items.EGG) || stack.is(Items.ENDER_PEARL)) {
                return new Shot(1.5, 0f, 0.03, 0.99);
            } else if (stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
                return new Shot(0.5, -20f, 0.05, 0.99);
            } else if (stack.is(Items.EXPERIENCE_BOTTLE)) {
                return new Shot(0.7, -20f, 0.07, 0.99);
            } else if (stack.is(Items.WIND_CHARGE)) {
                return new Shot(1.5, 0f, 0.0, 1.0);
            }
        }
        return null;
    }

    /** Fills the path with points; returns true if it ends on an entity. */
    private static boolean simulate(Level level, LocalPlayer player, Shot shot, float pt, List<Vec3> path) {
        float x = player.getViewXRot(pt);
        float y = player.getViewYRot(pt);
        // Same direction maths as Projectile.shootFromRotation
        Vec3 dir = new Vec3(
                -Mth.sin(y * Mth.DEG_TO_RAD) * Mth.cos(x * Mth.DEG_TO_RAD),
                -Mth.sin((x + shot.pitchOffset()) * Mth.DEG_TO_RAD),
                Mth.cos(y * Mth.DEG_TO_RAD) * Mth.cos(x * Mth.DEG_TO_RAD));
        Vec3 momentum = player.getDeltaMovement();
        Vec3 vel = dir.scale(shot.speed()).add(momentum.x, player.onGround() ? 0 : momentum.y, momentum.z);

        Vec3 pos = player.getEyePosition(pt).subtract(0, 0.1, 0); // projectiles leave from just below the eyes
        path.add(pos);
        for (int i = 0; i < MAX_STEPS; i++) {
            Vec3 next = pos.add(vel);
            BlockHitResult block = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            boolean blockHit = block.getType() != HitResult.Type.MISS;
            Vec3 end = blockHit ? block.getLocation() : next;

            EntityHitResult entity = ProjectileUtil.getEntityHitResult(level, player, pos, end,
                    new AABB(pos, end).inflate(1.0), e -> !e.isSpectator() && e.isPickable() && e != player);
            if (entity != null) {
                path.add(entity.getLocation());
                return true;
            }
            path.add(end);
            if (blockHit) return false;

            pos = next;
            vel = vel.scale(shot.drag()).add(0, -shot.gravity(), 0);
        }
        return false;
    }

    private static void draw(RenderLevelStageEvent event, Minecraft mc, List<Vec3> path, boolean hitEntity) {
        if (path.size() < 2) return;
        Vec3 cam = event.getCamera().getPosition();
        PoseStack.Pose pose = event.getPoseStack().last();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());

        int r = 235, g = 245, b = 255;
        for (int i = 0; i < path.size() - 1; i++) {
            if (i % 3 == 2) continue; // dashed
            line(lines, pose, path.get(i).subtract(cam), path.get(i + 1).subtract(cam), r, g, b, 200);
        }

        // A small cross where it lands (red on an entity)
        Vec3 end = path.get(path.size() - 1).subtract(cam);
        int er = hitEntity ? 255 : 120, eg = hitEntity ? 80 : 255, eb = hitEntity ? 80 : 200;
        double s = 0.15;
        line(lines, pose, end.add(-s, 0, 0), end.add(s, 0, 0), er, eg, eb, 255);
        line(lines, pose, end.add(0, -s, 0), end.add(0, s, 0), er, eg, eb, 255);
        line(lines, pose, end.add(0, 0, -s), end.add(0, 0, s), er, eg, eb, 255);

        buffers.endBatch(RenderType.lines());
    }

    private static void line(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, int r, int g, int bl, int alpha) {
        Vec3 n = b.subtract(a);
        double len = n.length();
        if (len < 1.0E-6) return;
        n = n.scale(1.0 / len);
        vc.addVertex(pose, (float) a.x, (float) a.y, (float) a.z).setColor(r, g, bl, alpha).setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
        vc.addVertex(pose, (float) b.x, (float) b.y, (float) b.z).setColor(r, g, bl, alpha).setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
    }

    private MonocleEffects() {}
}
