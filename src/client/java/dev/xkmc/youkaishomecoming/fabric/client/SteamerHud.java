package dev.xkmc.youkaishomecoming.fabric.client;

import dev.xkmc.youkaishomecoming.fabric.HomecomingConfig;
import dev.xkmc.youkaishomecoming.fabric.CuisineBoard;
import dev.xkmc.youkaishomecoming.fabric.CuisineBoardEntity;
import dev.xkmc.youkaishomecoming.fabric.FermentationTankEntity;
import dev.xkmc.youkaishomecoming.fabric.IronCookware;
import dev.xkmc.youkaishomecoming.fabric.IronPotEntity;
import dev.xkmc.youkaishomecoming.fabric.KettleEntity;
import dev.xkmc.youkaishomecoming.fabric.KitchenFluid;
import dev.xkmc.youkaishomecoming.fabric.SteamerEntity;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;

import java.util.List;
import java.util.Properties;
import java.util.LinkedHashMap;
import java.util.Arrays;
import net.minecraft.core.BlockPos;

final class SteamerHud {
    private static final int ITEM_BOX_SIZE = 56;
    private static final int SLOT_SIZE = 18;
    private static final int Z = 400;
    private static final int BORDER_TOP = 0x505000ff;
    private static final int BORDER_BOTTOM = 0x5028007f;
    private static BlockPos hintPosition;
    private static int hintTick = -1;
    private static List<ItemStack[]> hints = List.of();
    private static int lookedAt;

    static void register() {
        var defaults = new Properties();
        defaults.setProperty("infoAlpha", "0.5");
        var config = HomecomingConfig.load("client", defaults);
        int alpha = (int) Math.round(HomecomingConfig.number(config, "infoAlpha", 0.5, 0, 1, false) * 255);
        int background = alpha << 24 | 0x100010;
        HudRenderCallback.EVENT.register((graphics, ticks) -> {
            var client = Minecraft.getInstance();
            if (client.player == null || client.level == null || client.screen != null || client.options.hideGui
                    || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
                hintPosition = null;
                return;
            }
            if (!hit.getBlockPos().equals(hintPosition)) hintPosition = null;
            List<ItemStack> items;
            Component text;
            FluidVariant fluid = FluidVariant.blank();
            long amount = 0;
            boolean forceImage = false;
            switch (client.level.getBlockEntity(hit.getBlockPos())) {
                case CuisineBoardEntity board -> {
                    drawHints(graphics, client, hit.getBlockPos(), background, () -> board.hints().stream()
                            .map(ingredient -> ingredient.isEmpty()
                                    ? new ItemStack[]{CuisineBoard.EMPTY_HAND_ICON.getDefaultInstance()} : ingredient.getItems())
                            .toList());
                    return;
                }
                case SteamerEntity steamer -> {
                    String problem = steamer.diagnostic();
                    text = problem == null ? null
                            : Component.translatable("youkaishomecoming.steamer." + problem).withStyle(ChatFormatting.RED);
                    items = steamer.viewedItems(hit, client.player.isShiftKeyDown());
                }
                case KettleEntity kettle -> {
                    text = kettle.status();
                    items = kettle.overlayItems();
                    forceImage = true;
                    var tank = kettle.tank();
                    if (!(tank.getResource().getFluid() instanceof KitchenFluid)) {
                        fluid = tank.getResource();
                        amount = tank.getAmount();
                    }
                }
                case FermentationTankEntity fermentation -> {
                    text = fermentation.status();
                    items = fermentation.overlayItems();
                    forceImage = true;
                    var tank = fermentation.tank();
                    if (!(tank.getResource().getFluid() instanceof KitchenFluid)) {
                        fluid = tank.getResource();
                        amount = tank.getAmount();
                    }
                }
                case IronPotEntity pot -> {
                    text = pot.status();
                    if (text == null) {
                        drawHints(graphics, client, hit.getBlockPos(), background, pot::hints);
                        return;
                    }
                    hintPosition = null;
                    items = List.of();
                }
                case null, default -> {
                    var next = IronCookware.hintedItem(client.level.getBlockState(hit.getBlockPos()));
                    if (next != null) {
                        drawHints(graphics, client, hit.getBlockPos(), background,
                                () -> List.<ItemStack[]>of(new ItemStack[]{next.getDefaultInstance()}));
                    } else {
                        hintPosition = null;
                    }
                    return;
                }
            }
            boolean showItems = forceImage || items.stream().anyMatch(stack -> !stack.isEmpty());
            if (!showItems && text == null) return;

            int x = (int) (graphics.guiWidth() * 0.7);
            int y = graphics.guiHeight() / 2;
            int width = Math.max(showItems ? ITEM_BOX_SIZE : 0, text == null ? 0 : client.font.width(text));
            int height = (showItems ? ITEM_BOX_SIZE : 0) + (text == null ? 0 : 10) - (showItems && text != null ? 0 : 2);
            graphics.drawManaged(() -> drawBackground(graphics, x, y, width, height, background));
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, Z);
            if (text != null) graphics.drawString(client.font, text, x, y + (showItems ? ITEM_BOX_SIZE + 2 : 0), -1);
            int columns = (int) Math.ceil(Math.sqrt(items.size()));
            int displayed = 0;
            for (var stack : items) {
                if (stack.isEmpty()) continue;
                int itemX = x + 2 + displayed % columns * SLOT_SIZE;
                int itemY = y + 2 + displayed / columns * SLOT_SIZE;
                graphics.renderItem(stack, itemX, itemY, 0);
                graphics.renderItemDecorations(client.font, stack, itemX, itemY);
                displayed++;
            }
            if (!fluid.isBlank()) {
                int itemX = x + 2 + displayed % columns * SLOT_SIZE;
                int itemY = y + 2 + displayed / columns * SLOT_SIZE;
                KitchenFluidRendering.draw(graphics, fluid, amount, itemX, itemY);
            }
            graphics.pose().popPose();
        });
    }

    private static void drawHints(GuiGraphics graphics, Minecraft client, BlockPos position, int background,
                                  java.util.function.Supplier<List<ItemStack[]>> supplier) {
        int tick = client.player.tickCount;
        if (!position.equals(hintPosition) || lookedAt > tick) {
            hintPosition = position;
            lookedAt = tick;
            hintTick = -1;
        }
        int delay = tick - lookedAt;
        if (delay < 15) return;
        if (hintTick != tick) {
            hintTick = tick;
            var options = new LinkedHashMap<List<net.minecraft.world.item.Item>, ItemStack[]>();
            for (var variants : supplier.get()) {
                if (variants.length != 0) options.putIfAbsent(Arrays.stream(variants).map(ItemStack::getItem).toList(), variants);
            }
            hints = List.copyOf(options.values());
        }
        if (hints.isEmpty()) return;
        var title = Component.translatable("youkaishomecoming.cuisine_allow").withStyle(ChatFormatting.GRAY);
        int shown = Math.min(12, hints.size());
        var extra = hints.size() > shown
                ? Component.translatable("youkaishomecoming.cuisine_extra", hints.size() - shown).withStyle(ChatFormatting.GRAY) : null;
        int x = (int) (graphics.guiWidth() * 0.7);
        int y = graphics.guiHeight() / 2;
        int columns = Math.min(4, shown);
        int rows = (shown + columns - 1) / columns;
        int width = Math.max(columns * SLOT_SIZE, client.font.width(title));
        if (extra != null) width = Math.max(width, client.font.width(extra));
        int boxX = Math.min(x, graphics.guiWidth() - width - 5);
        int height = rows * SLOT_SIZE + 12 + (extra == null ? 0 : 10);
        int boxY = Math.min(y, graphics.guiHeight() - height - 5);
        int boxWidth = width;
        graphics.drawManaged(() -> drawBackground(graphics, boxX, boxY, boxWidth, height, background));
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, Z);
        graphics.drawString(client.font, title, boxX, boxY, -1);
        for (int i = 0; i < shown; i++) {
            var set = hints.get(i);
            graphics.renderItem(set[delay / 15 % set.length], boxX + 2 + i % columns * SLOT_SIZE,
                    boxY + 12 + i / columns * SLOT_SIZE, 0);
        }
        if (extra != null) graphics.drawString(client.font, extra, boxX, boxY + 12 + rows * SLOT_SIZE, -1);
        graphics.pose().popPose();
    }

    private static void drawBackground(GuiGraphics graphics, int x, int y, int width, int height, int background) {
        int left = x - 3;
        int right = x + width + 3;
        int top = y - 3;
        int bottom = y + height + 3;
        graphics.fill(left, top - 1, right, top, Z, background);
        graphics.fill(left, bottom, right, bottom + 1, Z, background);
        graphics.fill(left, top, right, bottom, Z, background);
        graphics.fill(left - 1, top, left, bottom, Z, background);
        graphics.fill(right, top, right + 1, bottom, Z, background);
        graphics.fillGradient(left, top + 1, left + 1, bottom - 1, BORDER_TOP, BORDER_BOTTOM, Z);
        graphics.fillGradient(right - 1, top + 1, right, bottom - 1, BORDER_TOP, BORDER_BOTTOM, Z);
        graphics.fill(left, top, right, top + 1, Z, BORDER_TOP);
        graphics.fill(left, bottom - 1, right, bottom, Z, BORDER_BOTTOM);
    }
}
