package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.youkaishomecoming.fabric.IronPotEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.Random;

final class IronPotRenderer implements BlockEntityRenderer<IronPotEntity> {
    private final net.minecraft.client.renderer.entity.ItemRenderer items;

    IronPotRenderer(BlockEntityRendererProvider.Context context) { items = context.getItemRenderer(); }

    @Override
    public void render(IronPotEntity pot, float ticks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var level = pot.getLevel();
        if (level == null) return;
        float surface = pot.surfaceHeight();
        float edge = surface > 0.5F ? 3F / 16 : surface > 0.2F ? 4F / 16 : 5F / 16;
        float radius = surface > 0.5F ? 1F / 8 : surface > 0.2F ? 1F / 16 : 1F / 32;
        var soup = pot.soup(ticks);
        float progress = soup.progress();
        if (soup.next() != null) {
            drawSurface(soup.next(), Math.min(1, progress * 2), edge + 0.001F, surface - 0.001F, pose, buffers, light, overlay);
        }
        drawSurface(soup.current(), Math.min(1, 2 - progress * 2), edge, surface, pose, buffers, light, overlay);
        double total = soup.toppings().stream().mapToDouble(IronPotEntity.Topping::amount).sum();
        if (total < 0.01) return;
        float time = (ticks + level.getGameTime() % 80) / 80;
        int seed = (int) pot.getBlockPos().asLong();
        var random = new Random(new Random(seed).nextLong());
        float height = surface + 1F / 16 + (float) Math.sin(time / 80 * 2 * Math.PI) / 32F;
        float step = 0;
        for (int i = 0; i < soup.toppings().size(); i++) {
            var topping = soup.toppings().get(i);
            float swing = (float) Math.sin(time * 2 * Math.PI + random.nextFloat());
            float radialSwing = (float) Math.cos((time + random.nextFloat()) * 2 * Math.PI);
            float angle = (float) (360 * step / total + random.nextFloat() * 10 * swing);
            float distance = radius * (1 + random.nextFloat() * 0.25F + 0.25F * radialSwing);
            step += topping.amount();
            pose.pushPose();
            pose.translate(0.5F, height - (1 - topping.amount()) / 8, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(angle));
            pose.mulPose(Axis.XP.rotationDegrees(70));
            pose.translate(-distance, -distance, 0);
            pose.scale(0.375F, 0.375F, 0.375F);
            items.renderStatic(topping.item(), ItemDisplayContext.FIXED, light, overlay, pose, buffers, level, seed + i);
            pose.popPose();
        }
    }

    private static void drawSurface(IronPotEntity.SoupLayer layer, float opacity, float edge, float surface, PoseStack pose,
                                    MultiBufferSource buffers, int light, int overlay) {
        var sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(layer.sprite());
        var quad = buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
        var current = pose.last();
        float high = 1 - edge;
        int color = layer.colorWithAlpha(opacity);
        quad.addVertex(current, edge, surface, edge).setColor(color).setUv(sprite.getU0(), sprite.getV0()).setOverlay(overlay).setLight(light).setNormal(current, 0, 1, 0);
        quad.addVertex(current, edge, surface, high).setColor(color).setUv(sprite.getU0(), sprite.getV1()).setOverlay(overlay).setLight(light).setNormal(current, 0, 1, 0);
        quad.addVertex(current, high, surface, high).setColor(color).setUv(sprite.getU1(), sprite.getV1()).setOverlay(overlay).setLight(light).setNormal(current, 0, 1, 0);
        quad.addVertex(current, high, surface, edge).setColor(color).setUv(sprite.getU1(), sprite.getV0()).setOverlay(overlay).setLight(light).setNormal(current, 0, 1, 0);
    }
}
