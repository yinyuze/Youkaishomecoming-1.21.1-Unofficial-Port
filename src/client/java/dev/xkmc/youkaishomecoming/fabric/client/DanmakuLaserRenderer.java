package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xkmc.youkaishomecoming.fabric.DanmakuLaser;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

final class DanmakuLaserRenderer extends EntityRenderer<DanmakuLaser> {
    private static final ResourceLocation CORE = YoukaisHomecoming.id("textures/entities/laser_inner.png");
    private static final ResourceLocation HALO = YoukaisHomecoming.id("textures/entities/laser_outer.png");
    private static final DanmakuVisuals SETTINGS = DanmakuVisuals.SETTINGS;

    DanmakuLaserRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(DanmakuLaser laser, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(laser.getBoundingBoxForCulling());
    }

    @Override
    public void render(DanmakuLaser laser, float yaw, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        if (!laser.visible(partialTick)) return;
        double length = laser.renderLength(partialTick);
        if (length < 1.0E-5) return;

        Vec3 direction = laser.direction();
        Vec3 segment = direction.scale(length);
        Vec3 axis = Math.abs(direction.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side = direction.cross(axis).normalize();
        Vec3 up = direction.cross(side).normalize();
        float opening = laser.opening(partialTick);
        double width = laser.getBbWidth() * opening;
        int color = laser.color().getFireworkColor();
        double opacity = SETTINGS.laserOpacity(laser, entityRenderDispatcher.camera);
        if (opacity <= 0) return;
        double outerOpacity = opacity * SETTINGS.laserTransparency();
        int inner = (int) (255 * opacity) << 24 | 0xffffff;
        int outer = (int) (255 * outerOpacity) << 24 | color;
        var pose = poses.last();
        var core = buffers.getBuffer(DanmakuRenderLayers.laser(CORE, false));
        drawLayer(core, pose, laser.pencil(), segment, side, up, width, inner, true, false);
        if (SETTINGS.laserInvert() || !SETTINGS.laserAdditive()) {
            drawLayer(core, pose, laser.pencil(), segment, side, up, width, outer, false, SETTINGS.laserInvert());
        }
        if (SETTINGS.laserAdditive()) {
            int glow = 0xff000000 | (int) ((color >> 16 & 255) * outerOpacity) << 16
                    | (int) ((color >> 8 & 255) * outerOpacity) << 8 | (int) ((color & 255) * outerOpacity);
            drawLayer(buffers.getBuffer(DanmakuRenderLayers.laser(HALO, true)), pose,
                    laser.pencil(), segment, side, up, width, glow, false, false);
        }
    }

    private static void drawLayer(VertexConsumer vertices, PoseStack.Pose pose, boolean pencil, Vec3 end, Vec3 side, Vec3 up,
                                  double width, int tint, boolean core, boolean inverted) {
        if (!pencil) {
            double radius = width * (core ? 0.167 : 0.5);
            belt(vertices, pose, side, up, Vec3.ZERO, end, radius, radius, tint, inverted);
            return;
        }
        double middle = width * (core ? 1.0 / 6 : 1.0 / 3);
        double shoulder = width * (core ? 1.0 / 8 : 1.0 / 4);
        double tip = core ? 0 : 0.375;
        Vec3 a = end.scale(0.25);
        Vec3 b = end.scale(0.5);
        Vec3 c = end.scale(0.75);
        belt(vertices, pose, side, up, end.scale(-tip), a, 0, shoulder, tint, inverted);
        belt(vertices, pose, side, up, a, b, shoulder, middle, tint, inverted);
        belt(vertices, pose, side, up, b, c, middle, shoulder, tint, inverted);
        belt(vertices, pose, side, up, c, end.scale(1 + tip), shoulder, 0, tint, inverted);
    }

    private static void belt(VertexConsumer vertices, PoseStack.Pose pose, Vec3 side, Vec3 up,
                             Vec3 start, Vec3 end, double startRadius, double endRadius, int tint, boolean inverted) {
        Vec3[] corners = {side.add(up), up.subtract(side), side.add(up).scale(-1), side.subtract(up)};
        for (int i = 0; i < corners.length; i++) {
            Vec3 a = corners[inverted ? i : (i + 1) % 4];
            Vec3 b = corners[inverted ? (i + 1) % 4 : i];
            vertex(vertices, pose, start.add(a.scale(startRadius)), 0, 1, tint);
            vertex(vertices, pose, end.add(a.scale(endRadius)), 0, 0, tint);
            vertex(vertices, pose, end.add(b.scale(endRadius)), 1, 0, tint);
            vertex(vertices, pose, start.add(b.scale(startRadius)), 1, 1, tint);
        }
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, Vec3 point, float u, float v, int tint) {
        vertices.addVertex(pose, (float) point.x, (float) point.y, (float) point.z).setUv(u, v).setColor(tint);
    }

    @Override
    public ResourceLocation getTextureLocation(DanmakuLaser laser) {
        return CORE;
    }
}
