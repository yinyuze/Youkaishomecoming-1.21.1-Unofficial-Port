package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.xkmc.youkaishomecoming.fabric.BambooMeals;
import dev.xkmc.youkaishomecoming.fabric.SteamerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.BlockItem;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.material.Fluids;

final class SteamerRenderer implements BlockEntityRenderer<SteamerEntity> {
    private final ItemRenderer renderer;

    SteamerRenderer(BlockEntityRendererProvider.Context context) {
        renderer = context.getItemRenderer();
    }

    @Override
    public void render(SteamerEntity steamer, float tickDelta, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        if (steamer.hasWater()) renderWater(steamer, pose.last(), buffer, light, overlay);
        int layer = steamer.rackCount() - 1;
        if (layer < 0) return;
        var meal = steamer.item(layer, 0);
        if (meal.getItem() instanceof BlockItem item && BambooMeals.usesWholeRack(meal)) {
            var client = Minecraft.getInstance();
            var state = item.getBlock().defaultBlockState();
            var renderer = client.getBlockRenderer();
            pose.pushPose();
            pose.translate(0.5, (steamer.height() * 4 - 3) / 16F, 0.5);
            pose.scale(2F / 3, 2F / 3, 2F / 3);
            pose.translate(-0.5, 0, -0.5);
            renderer.getModelRenderer().renderModel(pose.last(), buffer.getBuffer(RenderType.cutout()), state,
                    renderer.getBlockModel(state), 1, 1, 1, light, overlay);
            pose.popPose();
            return;
        }
        int seed = (int) steamer.getBlockPos().asLong();
        for (int slot = 0; slot < SteamerEntity.SLOTS_PER_RACK; slot++) {
            var stack = steamer.item(layer, slot);
            if (stack.isEmpty()) continue;
            pose.pushPose();
            pose.translate(0.5, (steamer.height() * 4 - 2.8) / 16, 0.5);
            var rotation = Direction.from2DDataValue(slot);
            pose.mulPose(Axis.YP.rotationDegrees(-rotation.toYRot()));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.translate(-2.0 / 16, -2.0 / 16, 0);
            pose.scale(5F / 16, 5F / 16, 5F / 16);
            renderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffer, steamer.getLevel(), seed + slot);
            pose.popPose();
        }
    }

    private static void renderWater(SteamerEntity steamer, PoseStack.Pose pose, MultiBufferSource buffers, int light, int overlay) {
        var level = steamer.getLevel();
        if (level == null) return;
        var fluid = Fluids.WATER.defaultFluidState();
        var pos = steamer.getBlockPos();
        var handler = FluidRenderHandlerRegistry.INSTANCE.get(Fluids.WATER);
        var sprite = handler.getFluidSprites(level, pos, fluid)[0];
        int color = 0xaa000000 | (handler.getFluidColor(level, pos, fluid) & 0xffffff);
        var buffer = buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
        waterVertex(buffer, pose, 0.25F, 0.25F, sprite.getU0(), sprite.getV0(), color, light, overlay);
        waterVertex(buffer, pose, 0.25F, 0.75F, sprite.getU0(), sprite.getV1(), color, light, overlay);
        waterVertex(buffer, pose, 0.75F, 0.75F, sprite.getU1(), sprite.getV1(), color, light, overlay);
        waterVertex(buffer, pose, 0.75F, 0.25F, sprite.getU1(), sprite.getV0(), color, light, overlay);
    }

    private static void waterVertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float z, float u, float v,
                                    int color, int light, int overlay) {
        buffer.addVertex(pose, x, 7F / 16, z).setColor(color).setUv(u, v)
                .setOverlay(overlay).setLight(light).setNormal(pose, 0, 1, 0);
    }
}
