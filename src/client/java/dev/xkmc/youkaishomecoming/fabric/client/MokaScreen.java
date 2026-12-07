package dev.xkmc.youkaishomecoming.fabric.client;

import dev.xkmc.youkaishomecoming.fabric.KitchenEmiPlugin;
import dev.xkmc.youkaishomecoming.fabric.MokaEntity;
import dev.xkmc.youkaishomecoming.fabric.MokaMenu;
import dev.xkmc.youkaishomecoming.fabric.MokaPot;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;
import org.joml.Matrix4f;

public final class MokaScreen extends AbstractContainerScreen<MokaMenu> {
    private static final net.minecraft.resources.ResourceLocation BACKGROUND = YoukaisHomecoming.id("textures/gui/moka.png");
    private static final net.minecraft.resources.ResourceLocation BOTTLE =
            YoukaisHomecoming.id("textures/item/empty_container_slot_bottle.png");
    private static final String TIP = "container.farmersdelight.cooking_pot.";

    MokaScreen(MokaMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        titleLabelX = 8;
        inventoryLabelY = imageHeight - 94;
    }

    static void registerTooltips() {
        TooltipComponentCallback.EVENT.register(component ->
                component instanceof MokaPot.ServingTooltip serving ? new ServingImage(serving) : null);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(44, 57, 17, 15, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable(TIP + (menu.heated() ? "heated" : "not_heated")), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isHovering(89, 25, 24, 17, mouseX, mouseY)
                && FabricLoader.getInstance().isModLoaded("emi") && KitchenEmiPlugin.openMokaRecipes()) return true;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (menu.getCarried().isEmpty() && hoveredSlot == menu.getSlot(MokaEntity.MEAL_SLOT) && hoveredSlot.hasItem()) {
            var meal = hoveredSlot.getItem();
            var container = menu.servingContainer();
            var name = container.isEmpty() ? Component.empty() : container.getHoverName();
            graphics.renderComponentTooltip(font, List.of(meal.getHoverName().copy().withStyle(meal.getRarity().color()),
                    Component.translatable(TIP + "served_on", name).withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        } else {
            super.renderTooltip(graphics, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.heated()) graphics.blit(BACKGROUND, leftPos + 44, topPos + 57, 176, 0, 17, 15);
        graphics.blit(BACKGROUND, leftPos + 74, topPos + 28, 176, 15, (int) (menu.cookProgress() * 38) + 1, 17);
        if (!menu.getSlot(MokaEntity.CONTAINER_SLOT).hasItem()) {
            graphics.blit(BOTTLE, leftPos + 89, topPos + 54, 0, 0, 16, 16, 16, 16);
        }
    }

    private record ServingImage(MokaPot.ServingTooltip serving) implements ClientTooltipComponent {
        private Component countLabel() {
            String key = "farmersdelight.tooltip.cooking_pot.";
            int count = serving.meal().getCount();
            if (count == 0) return Component.translatable(key + "empty");
            if (count == 1) return Component.translatable(key + "single_serving");
            return Component.translatable(key + "many_servings", count);
        }

        @Override
        public int getHeight() { return serving.meal().isEmpty() ? 10 : 26; }

        @Override
        public int getWidth(Font font) {
            int label = font.width(countLabel());
            return serving.meal().isEmpty() ? label : Math.max(label, 20 + font.width(serving.meal().getHoverName()));
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            if (!serving.meal().isEmpty()) graphics.renderItem(serving.meal(), x, y + 10, 0);
        }

        @Override
        public void renderText(Font font, int x, int y, Matrix4f matrix, MultiBufferSource.BufferSource buffers) {
            font.drawInBatch(countLabel(), x, y, ChatFormatting.GRAY.getColor(), true, matrix, buffers,
                    Font.DisplayMode.NORMAL, 0, 0xf000f0);
            if (!serving.meal().isEmpty()) {
                font.drawInBatch(serving.meal().getHoverName(), x + 20, y + 14, -1, true, matrix, buffers,
                        Font.DisplayMode.NORMAL, 0, 0xf000f0);
            }
        }
    }
}

