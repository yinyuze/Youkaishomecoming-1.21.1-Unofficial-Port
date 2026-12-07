package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;

import java.util.Locale;

public enum DanmakuShape {
    CIRCLE(1, 4), BALL(1, 4), MENTOS(2, 6), BUBBLE(4, 8),
    BUTTERFLY(1, 4), SPARK(1, 4), STAR(2, 6), CARD(1, 4), DAGGER(1, 6);

    private static final DanmakuShape[] VALUES = values();
    private final String path = name().toLowerCase(Locale.ROOT);
    private final ResourceLocation[] sprites = new ResourceLocation[16];
    final int size;
    final int damage;

    DanmakuShape(int size, int damage) {
        this.size = size;
        this.damage = damage;
        for (DyeColor color : DyeColor.values()) {
            sprites[color.getId()] = YoukaisHomecoming.id("entities/bullet/" + path + "/" + color.getName());
        }
    }

    static DanmakuShape byId(int id) {
        return VALUES[id];
    }

    String itemPath(DyeColor color) {
        return color.getName() + "_" + path + "_danmaku";
    }

    public float renderRadius() {
        return size * 0.5F;
    }

    float hitRadius() {
        return size * 0.1F;
    }

    public ResourceLocation sprite(DyeColor color) {
        return sprites[color.getId()];
    }

    public ResourceLocation itemId(DyeColor color) {
        return YoukaisHomecoming.id(itemPath(color));
    }
}
