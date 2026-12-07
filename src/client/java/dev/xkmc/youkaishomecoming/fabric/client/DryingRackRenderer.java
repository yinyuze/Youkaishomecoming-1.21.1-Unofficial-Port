package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.youkaishomecoming.fabric.DryingRackEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class DryingRackRenderer implements BlockEntityRenderer<DryingRackEntity> {
    private final ItemRenderer renderer;

    DryingRackRenderer(BlockEntityRendererProvider.Context context) {
        renderer = context.getItemRenderer();
    }

    @Override
    public void render(DryingRackEntity rack, float tickDelta, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        var direction = rack.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        int seed = (int) rack.getBlockPos().asLong();
        for (int slot = 0; slot < DryingRackEntity.SLOT_COUNT; slot++) {
            var stack = rack.stackInSlot(slot);
            if (stack.isEmpty()) continue;
            pose.pushPose();
            pose.translate(0.5, 1.2 / 16, 0.5);
            var rotation = Direction.from2DDataValue((slot + direction.get2DDataValue()) % 4);
            pose.mulPose(Axis.YP.rotationDegrees(-rotation.toYRot()));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.translate(-3.0 / 16, -3.0 / 16, 0);
            pose.scale(0.375F, 0.375F, 0.375F);
            renderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffer, rack.getLevel(), seed + slot);
            pose.popPose();
        }
    }
}
