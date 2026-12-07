package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.youkaishomecoming.fabric.WoodBasinEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.Random;

final class WoodBasinRenderer implements BlockEntityRenderer<WoodBasinEntity> {
    private final ItemRenderer renderer;

    WoodBasinRenderer(BlockEntityRendererProvider.Context context) {
        renderer = context.getItemRenderer();
    }

    @Override
    public void render(WoodBasinEntity basin, float ticks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var level = basin.getLevel();
        if (level == null) return;
        var tank = basin.tank();
        float height = 6F / 16 * tank.getAmount() / WoodBasinEntity.CAPACITY;
        FermentationTankRenderer.renderSurface(tank, basin, pose, buffers, light, overlay,
                1F / 16 + height, 1F / 16, 15F / 16);
        var stack = basin.inventory().getItem(0);
        int count = Math.min(8, stack.getCount());
        if (count == 0) return;
        int seed = (int) basin.getBlockPos().asLong();
        var random = new Random(new Random(seed).nextLong());
        double time = (ticks + level.getGameTime() % 80L) / 80;
        float itemHeight = Math.max(height, 1F / 16) + 2F / 16;
        boolean floating = itemHeight >= 0.25F;
        if (floating) itemHeight += (float) Math.sin(time / 80 * 2 * Math.PI) / 32;
        for (int i = 0; i < count; i++) {
            float yaw = (float) Math.sin(time * 2 * Math.PI + random.nextFloat());
            float sway = (float) Math.cos(time * 2 * Math.PI + random.nextFloat() * 2 * Math.PI);
            pose.pushPose();
            pose.translate(0.5, itemHeight, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(i * 45 + random.nextFloat() * 10 * (floating ? yaw : 1)));
            pose.mulPose(Axis.XP.rotationDegrees(70));
            float offset = (2 + random.nextFloat() * 0.75F + 0.25F * (floating ? sway : random.nextFloat())) / 16;
            pose.translate(-offset, -offset, 0);
            pose.scale(0.375F, 0.375F, 0.375F);
            renderer.renderStatic(stack.copyWithCount(stack.getCount() / count), ItemDisplayContext.FIXED,
                    light, overlay, pose, buffers, level, seed + i);
            pose.popPose();
        }
    }
}
