package dev.xkmc.youkaishomecoming.fabric.client;

import dev.xkmc.youkaishomecoming.fabric.KitchenFluid;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;

final class KitchenFluidRendering {
    static void register() {
        for (var fluid : BuiltInRegistries.FLUID) {
            if (fluid instanceof KitchenFluid drink) {
                FluidRenderHandlerRegistry.INSTANCE.register(fluid,
                        new SimpleFluidRenderHandler(drink.still(), drink.flow(), drink.color()));
            }
        }
    }

    static void draw(GuiGraphics graphics, FluidVariant fluid, long amount, int x, int y) {
        var sprite = FluidVariantRendering.getSprite(fluid);
        if (sprite == null || amount <= 0) return;
        int color = FluidVariantRendering.getColor(fluid);
        int height = Math.clamp((int) Math.ceil(16.0 * amount / FluidConstants.BUCKET), 1, 16);
        graphics.blit(x, y + 16 - height, 0, 16, height, sprite,
                (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
    }
}
