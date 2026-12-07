package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.youkaishomecoming.fabric.CondimentFlasks;
import dev.xkmc.youkaishomecoming.fabric.KitchenRacks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class KitchenRackRenderer implements BlockEntityRenderer<KitchenRacks.Rack> {
    private static final int[] TOP_COUNTS = {0, 1, 2, 4, 6, 9, 13, 18, 24, 32};
    private static final int[] BOTTOM_COUNTS = {0, 1, 2, 3, 4, 6, 8, 10, 12, 16, 20, 24, 32, 40, 48, 56, 64};

    KitchenRackRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(KitchenRacks.Rack rack, float ticks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var client = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-rack.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
        if (rack.bottles()) {
            var renderer = client.getBlockRenderer();
            for (int slot = 0; slot < 3; slot++) {
                if (!(CondimentFlasks.displayItem(rack.item(slot)) instanceof BlockItem item)) continue;
                pose.pushPose();
                pose.translate((slot - 1) * 5F / 16, 1F / 16, -5F / 16);
                pose.mulPose(Axis.YP.rotationDegrees(180));
                pose.translate(-0.5, 0, -0.5);
                var state = item.getBlock().defaultBlockState();
                renderer.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()), state,
                        renderer.getBlockModel(state), 1, 1, 1, light, overlay);
                pose.popPose();
            }
        } else {
            for (int slot = 0; slot < 6; slot++) {
                var stack = rack.item(slot);
                if (stack.isEmpty()) continue;
                boolean half = rack.half(slot);
                int[] counts = half ? TOP_COUNTS : BOTTOM_COUNTS;
                int models = 0;
                while (models < counts.length - 1 && stack.getCount() > counts[models]) models++;
                var random = RandomSource.create(stack.getItem().hashCode() + stack.getCount() + slot * 64L);
                pose.pushPose();
                pose.translate((slot % 3 - 1) / 4F, -(slot / 3) / 2F + 0.75F, -5.5F / 16);
                for (int index = 0; index < models; index++) {
                    pose.pushPose();
                    pose.translate((random.nextFloat() * 2 - 1) * 0.03, -0.05 - index * 0.003,
                            -0.05 + index * (half ? 0.04 : 0.05));
                    pose.mulPose(Axis.XP.rotationDegrees(-20 - index * 2F));
                    pose.scale(0.25F, 0.25F, 0.25F);
                    client.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, rack.getLevel(), slot);
                    pose.popPose();
                }
                pose.popPose();
            }
        }
        pose.popPose();
    }
}
