package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.xkmc.youkaishomecoming.fabric.DanmakuBullet;
import dev.xkmc.youkaishomecoming.fabric.DanmakuShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class DanmakuBulletRenderer extends EntityRenderer<DanmakuBullet> {
    DanmakuBulletRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(DanmakuBullet bullet, Frustum frustum, double x, double y, double z) {
        return bullet.shouldRender(x, y, z) && frustum.isVisible(bullet.getBoundingBoxForCulling().inflate(0.5));
    }

    @Override
    public Vec3 getRenderOffset(DanmakuBullet bullet, float partialTick) {
        return new Vec3(0, bullet.getBbHeight() * 0.5, 0);
    }

    @Override
    public void render(DanmakuBullet bullet, float yaw, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        DanmakuShape shape = bullet.shape();
        double opacity = DanmakuVisuals.SETTINGS.bulletOpacity(bullet, entityRenderDispatcher.camera);
        if (opacity <= 0) return;
        boolean additive = shape == DanmakuShape.BUBBLE;
        int fade = (int) (opacity * 255);
        int tint = additive ? 0xff000000 | fade * 0x010101 : fade << 24 | 0xffffff;

        poses.pushPose();
        if (shape == DanmakuShape.DAGGER) {
            orientAlongFlight(poses, bullet, partialTick);
            poses.mulPose(Axis.XP.rotationDegrees(90));
            var stack = new ItemStack(BuiltInRegistries.ITEM.get(shape.itemId(bullet.color())));
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, 0xf000f0,
                    OverlayTexture.NO_OVERLAY, poses, buffers, bullet.level(), 0);
            poses.popPose();
            return;
        }
        float radius = shape.renderRadius();
        var sprite = DanmakuBulletAtlas.sprite(shape.sprite(bullet.color()));
        var source = buffers == Minecraft.getInstance().renderBuffers().bufferSource()
                ? DanmakuBulletAtlas.buffers() : buffers;
        var vertices = source.getBuffer(DanmakuRenderLayers.bullet(additive));
        float age = bullet.tickCount + partialTick;
        if (shape == DanmakuShape.BUTTERFLY) {
            orientAlongFlight(poses, bullet, partialTick);
            float flap = (Math.abs(age / 20 % 1 * 4 - 2) - 1) * 60;
            wing(poses, vertices, sprite, radius, flap, false, tint);
            wing(poses, vertices, sprite, radius, -flap, true, tint);
        } else if (shape == DanmakuShape.CARD) {
            orientAlongFlight(poses, bullet, partialTick);
            poses.mulPose(Axis.ZP.rotationDegrees(age * 6F));
            var pose = poses.last();
            vertex(vertices, sprite, pose, radius, 0, radius, 1, 0, tint);
            vertex(vertices, sprite, pose, radius, 0, -radius, 1, 1, tint);
            vertex(vertices, sprite, pose, -radius, 0, -radius, 0, 1, tint);
            vertex(vertices, sprite, pose, -radius, 0, radius, 0, 0, tint);
        } else {
            poses.mulPose(entityRenderDispatcher.cameraOrientation());
            if (shape == DanmakuShape.SPARK || shape == DanmakuShape.STAR) {
                poses.mulPose(Axis.ZP.rotationDegrees(age * (shape == DanmakuShape.STAR ? 9 : 18)));
            }
            var pose = poses.last();
            vertex(vertices, sprite, pose, radius, radius, 0, 1, 0, tint);
            vertex(vertices, sprite, pose, radius, -radius, 0, 1, 1, tint);
            vertex(vertices, sprite, pose, -radius, -radius, 0, 0, 1, tint);
            vertex(vertices, sprite, pose, -radius, radius, 0, 0, 0, tint);
        }
        poses.popPose();
    }

    private static void orientAlongFlight(PoseStack poses, DanmakuBullet bullet, float partialTick) {
        poses.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, bullet.yRotO, bullet.getYRot())));
        poses.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, bullet.xRotO, bullet.getXRot())));
    }

    @Override
    public ResourceLocation getTextureLocation(DanmakuBullet bullet) {
        return DanmakuBulletAtlas.TEXTURE;
    }

    private static void wing(PoseStack poses, VertexConsumer vertices, TextureAtlasSprite sprite, float radius, float angle, boolean right, int tint) {
        poses.pushPose();
        poses.mulPose(Axis.ZP.rotationDegrees(angle));
        float x0 = right ? 0 : -radius;
        float x1 = right ? radius : 0;
        float u0 = right ? 0.5F : 0;
        float u1 = u0 + 0.5F;
        var pose = poses.last();
        vertex(vertices, sprite, pose, x1, 0, radius, u1, 0, tint);
        vertex(vertices, sprite, pose, x1, 0, -radius, u1, 1, tint);
        vertex(vertices, sprite, pose, x0, 0, -radius, u0, 1, tint);
        vertex(vertices, sprite, pose, x0, 0, radius, u0, 0, tint);
        poses.popPose();
    }

    private static void vertex(VertexConsumer vertices, TextureAtlasSprite sprite, PoseStack.Pose pose, float x, float y, float z,
                               float u, float v, int tint) {
        // Some vertex consumers return their delegate from addVertex. Supply atlas UVs directly.
        vertices.addVertex(pose, x, y, z).setUv(sprite.getU(u), sprite.getV(v)).setColor(tint);
    }
}
