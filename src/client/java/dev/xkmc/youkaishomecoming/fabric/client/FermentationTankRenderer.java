package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.youkaishomecoming.fabric.FermentationTankEntity;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class FermentationTankRenderer implements BlockEntityRenderer<FermentationTankEntity> {
    private final ItemRenderer renderer;

    FermentationTankRenderer(BlockEntityRendererProvider.Context context) {
        renderer = context.getItemRenderer();
    }

    @Override
    public void render(FermentationTankEntity vessel, float ticks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!vessel.getBlockState().getValue(BlockStateProperties.OPEN)) return;
        var inventory = vessel.inventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            pose.pushPose();
            pose.translate(0.5, 3F / 16, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(i * 45));
            pose.mulPose(Axis.XP.rotationDegrees(70));
            pose.translate(-2F / 16, -2F / 16, 0);
            pose.scale(0.375F, 0.375F, 0.375F);
            renderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, vessel.getLevel(),
                    (int) vessel.getBlockPos().asLong() + i);
            pose.popPose();
        }
        var tank = vessel.tank();
        float y = 2F / 16 + (12F / 16) * tank.getAmount() / FluidConstants.BUCKET;
        renderSurface(tank, vessel, pose, buffers, light, overlay, y, 3F / 16, 13F / 16);
    }

    static void renderSurface(net.fabricmc.fabric.api.transfer.v1.storage.StorageView<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> tank,
                              net.minecraft.world.level.block.entity.BlockEntity vessel, PoseStack pose, MultiBufferSource buffers,
                              int light, int overlay, float y, float low, float high) {
        if (tank.isResourceBlank()) return;
        var fluid = tank.getResource();
        var sprite = FluidVariantRendering.getSprite(fluid);
        if (sprite == null) return;
        int color = 0xcc000000 | FluidVariantRendering.getColor(fluid, vessel.getLevel(), vessel.getBlockPos()) & 0xffffff;
        var buffer = buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
        var current = pose.last();
        buffer.addVertex(current, low, y, low).setColor(color).setUv(sprite.getU0(), sprite.getV0())
                .setOverlay(overlay).setLight(light).setNormal(current, 0, 1, 0);
        buffer.addVertex(current, low, y, high).setColor(color).setUv(sprite.getU0(), sprite.getV1())
                .setOverlay(overlay).setLight(light).setNormal(current, 0, 1, 0);
        buffer.addVertex(current, high, y, high).setColor(color).setUv(sprite.getU1(), sprite.getV1())
                .setOverlay(overlay).setLight(light).setNormal(current, 0, 1, 0);
        buffer.addVertex(current, high, y, low).setColor(color).setUv(sprite.getU1(), sprite.getV0())
                .setOverlay(overlay).setLight(light).setNormal(current, 0, 1, 0);
    }
}
