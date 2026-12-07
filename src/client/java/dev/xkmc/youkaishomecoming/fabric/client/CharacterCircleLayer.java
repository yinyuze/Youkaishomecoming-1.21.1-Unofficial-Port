package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.xkmc.youkaishomecoming.fabric.CirnoEntity;
import dev.xkmc.youkaishomecoming.fabric.FairyAndMystiaEntity;
import dev.xkmc.youkaishomecoming.fabric.RumiaEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

import java.util.Map;
import java.util.WeakHashMap;

final class CharacterCircleLayer<T extends Mob, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final int EXPAND_TICKS = 20;
    private static final int RED = 0xffff0000;
    private static final Stroke SMALL_SQUARE = new Stroke(4, 1, 8, 1, 0, 0xffffffff);
    private static final Stroke[] LARGE_RING = {
            new Stroke(64, 1, 48, 8, 1, RED), new Stroke(7, 2, 44, 1, 0, RED),
            new Stroke(32, 1, 22, 1, 0, RED), new Stroke(7, 2, 21, 1, 0, RED)
    };
    private static final Stroke[] SATELLITE = {new Stroke(28, 1, 9, 1, 0, RED), new Stroke(7, 3, 8, 1, 0, RED)};
    private static final Map<Mob, Integer> STARTED = new WeakHashMap<>();

    CharacterCircleLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poses, MultiBufferSource buffers, int light, T entity,
                       float swing, float amplitude, float partial, float age, float yaw, float pitch) {
        renderCircle(poses, buffers, entity, partial, age, false);
    }

    static void renderCircle(PoseStack poses, MultiBufferSource buffers, Mob entity, float partial, float age, boolean upright) {
        if (!entity.isAggressive() || entity.isInvisible()
                || entity instanceof RumiaEntity rumia && (rumia.isBlocked() || rumia.isCharged())) {
            STARTED.remove(entity);
            return;
        }

        boolean small = switch (entity) {
            case RumiaEntity rumia -> !rumia.isEx();
            case CirnoEntity ignored -> true;
            case FairyAndMystiaEntity fairy -> fairy.character() != FairyAndMystiaEntity.Character.MYSTIA;
            default -> false;
        };
        int firstTick = STARTED.computeIfAbsent(entity, mob -> mob.tickCount);
        float scale = Mth.clamp((entity.tickCount - firstTick + partial) / EXPAND_TICKS, 0, 1) / 16;
        if (scale == 0) return;

        // The entity model's Y axis points down, and +Z is behind its body.
        poses.pushPose();
        poses.translate(0, entity.getBbHeight() / 2, entity.getBbWidth());
        float xyScale = upright ? -scale : scale;
        poses.scale(xyScale, xyScale, scale);
        var vertices = buffers.getBuffer(DanmakuRenderLayers.SPELL_CIRCLE);
        if (small) {
            square(poses, vertices, age * 5, 16, 0);
            square(poses, vertices, age * 5 + 30, 24, age * -10);
        } else {
            poses.mulPose(Axis.ZP.rotationDegrees(age));
            draw(poses, vertices, LARGE_RING);
            for (int index = 0; index < 7; index++) {
                poses.pushPose();
                poses.mulPose(Axis.ZP.rotationDegrees(index * (360F / 7)));
                poses.translate(32, 0, 0.01F);
                poses.mulPose(Axis.ZP.rotationDegrees(age * 2));
                draw(poses, vertices, SATELLITE);
                poses.popPose();
            }
        }
        poses.popPose();
    }

    private static void square(PoseStack pose, VertexConsumer vertices, float orbit, float radius, float rotation) {
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(orbit));
        pose.translate(radius, 0, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(rotation));
        SMALL_SQUARE.render(pose.last(), vertices);
        pose.popPose();
    }

    private static void draw(PoseStack pose, VertexConsumer vertices, Stroke[] strokes) {
        for (var stroke : strokes) stroke.render(pose.last(), vertices);
    }

    private record Stroke(int corners, int step, float radius, float width, int rune, int color) {
        private void render(PoseStack.Pose pose, VertexConsumer vertices) {
            float angle = Mth.TWO_PI * step / corners;
            float halfWidth = width / (2 * Mth.cos(angle / 2));
            float inner = radius - halfWidth;
            float outer = radius + halfWidth;
            float height = (rune == 0 ? 1 : 8) / 128F;
            float v = rune == 0 ? 0 : (rune - 1) * height;
            float length = (int) (Mth.TWO_PI * radius * step / width * 8) / 8F / corners * height;
            for (int index = 0; index < corners; index++) {
                float a = index * angle;
                float u = index * length;
                vertex(pose, vertices, a, inner, u, v);
                vertex(pose, vertices, a, outer, u, v + height);
                vertex(pose, vertices, a + angle, outer, u + length, v + height);
                vertex(pose, vertices, a + angle, inner, u + length, v);
            }
        }

        private void vertex(PoseStack.Pose pose, VertexConsumer vertices, float angle, float radius, float u, float v) {
            vertices.addVertex(pose, radius * Mth.cos(angle), radius * Mth.sin(angle), 0)
                    .setUv(u, v).setColor(color);
        }
    }
}
