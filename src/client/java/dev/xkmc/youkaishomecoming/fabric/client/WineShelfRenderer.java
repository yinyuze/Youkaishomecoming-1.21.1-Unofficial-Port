package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.youkaishomecoming.fabric.CondimentFlasks;
import dev.xkmc.youkaishomecoming.fabric.WineShelf;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class WineShelfRenderer implements BlockEntityRenderer<WineShelf.ShelfEntity> {
    WineShelfRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(WineShelf.ShelfEntity shelf, float ticks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var renderer = Minecraft.getInstance().getBlockRenderer();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-shelf.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
        for (int slot = 0; slot < 9; slot++) {
            if (!(CondimentFlasks.displayItem(shelf.item(slot)) instanceof BlockItem bottle)) continue;
            pose.pushPose();
            pose.translate((slot % 3 - 1) * 5F / 16 - 0.5F, -(slot / 3 - 1) * 5F / 16 + 0.5F, -5.5F / 16);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            var state = bottle.getBlock().defaultBlockState();
            renderer.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()), state,
                    renderer.getBlockModel(state), 1, 1, 1, light, overlay);
            pose.popPose();
        }
        pose.popPose();
    }
}
