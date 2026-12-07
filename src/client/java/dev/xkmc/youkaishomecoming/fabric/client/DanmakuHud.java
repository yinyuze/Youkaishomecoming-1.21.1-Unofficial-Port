package dev.xkmc.youkaishomecoming.fabric.client;

import dev.xkmc.youkaishomecoming.fabric.DanmakuBattle;
import dev.xkmc.youkaishomecoming.fabric.DanmakuGraze;
import dev.xkmc.youkaishomecoming.fabric.HomecomingConfig;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Properties;

final class DanmakuHud {
    private static final int TEXT_COLOR = 0xffffffff;

    static void register() {
        var defaults = new Properties();
        defaults.setProperty("powerInfoXAnchor", "1");
        defaults.setProperty("powerInfoXOffset", "-8");
        defaults.setProperty("powerInfoYAnchor", "0");
        defaults.setProperty("powerInfoYOffset", "0");
        var config = HomecomingConfig.load("client", defaults);
        int xAnchor = (int) HomecomingConfig.number(config, "powerInfoXAnchor", 1, -1, 1, true);
        int yAnchor = (int) HomecomingConfig.number(config, "powerInfoYAnchor", 0, -1, 1, true);
        int xOffset = (int) HomecomingConfig.number(config, "powerInfoXOffset", -8, -1000, 1000, true);
        int yOffset = (int) HomecomingConfig.number(config, "powerInfoYOffset", 0, -1000, 1000, true);
        HudRenderCallback.EVENT.register((graphics, ticks) -> {
            var client = Minecraft.getInstance();
            var player = client.player;
            if (player == null || client.screen != null || client.options.hideGui || !DanmakuGraze.eligible(player)) return;
            var battle = DanmakuBattle.resources(player);
            if (battle == null && !YoukaisHomecoming.isDanmakuItem(player.getMainHandItem())
                    && !YoukaisHomecoming.isDanmakuItem(player.getOffhandItem())) return;

            var rows = new ArrayList<Row>(5);
            if (battle != null) {
                long remaining = battle.protectedUntil() - player.level().getGameTime();
                if (remaining > 0) {
                    int color = (player.tickCount / 5) % 2 == 0 ? 0xffffff55 : TEXT_COLOR;
                    rows.add(new Row(String.format(Locale.ROOT, "%.1f", remaining / 20.0), 0, 0, color));
                }
                rows.add(new Row(String.format(Locale.ROOT, "%.1f", battle.lives()), 0, 10, TEXT_COLOR));
                rows.add(new Row(String.format(Locale.ROOT, "%.1f", battle.bombs()), 0, 0, TEXT_COLOR));
            }
            rows.add(new Row(String.format(Locale.ROOT, "%.2f", DanmakuGraze.power(player) / 100.0), 10, 10, TEXT_COLOR));
            if (battle != null) {
                rows.add(new Row(String.format(Locale.ROOT, "%.2f", battle.overflow() / 100.0), 10, 0, TEXT_COLOR));
            }

            var font = client.font;
            int width = rows.stream().mapToInt(row -> font.width(row.text())).max().orElseThrow() + 14;
            int lineHeight = font.lineHeight + 2;
            int x = xOffset + (xAnchor + 1) * (graphics.guiWidth() - width) / 2;
            int y = yOffset + (yAnchor + 1) * (graphics.guiHeight() - rows.size() * lineHeight) / 2;
            for (var row : rows) {
                graphics.blit(YoukaisHomecoming.id("textures/gui/elements.png"), x, y, row.u(), row.v(), 10, 10, 20, 20);
                graphics.drawString(font, row.text(), x + 14, y, row.color(), false);
                y += lineHeight;
            }
        });
    }

    private record Row(String text, int u, int v, int color) {
    }
}
