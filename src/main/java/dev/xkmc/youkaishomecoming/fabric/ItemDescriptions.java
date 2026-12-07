package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;

import java.util.List;
import java.util.function.Supplier;

public final class ItemDescriptions {
    private static Supplier<Player> viewer = () -> null;

    private ItemDescriptions() {}

    public static void setViewer(Supplier<Player> supplier) {
        viewer = supplier;
    }

    static Player viewer() {
        return viewer.get();
    }

    static boolean canSeeDetails(Player player) {
        return player != null && (player.isCreative() || player.hasEffect(FleshFoods.YOUKAIFYING)
                || player.hasEffect(DanmakuGraze.YOUKAIFIED) || player.hasEffect(DanmakuGraze.FAIRY));
    }

    static MutableComponent text(String key, Object... arguments) {
        return Component.translatable("youkaishomecoming." + key, arguments).withStyle(ChatFormatting.GRAY);
    }

    static Component effectName(Holder<MobEffect> effect) {
        return Component.translatable(effect.value().getDescriptionId());
    }

    static Component transformationText(String key) {
        return text(key, effectName(FleshFoods.YOUKAIFYING), effectName(DanmakuGraze.YOUKAIFIED));
    }

    static MutableComponent source(Component description) {
        return text("item.obtain").append(description);
    }

    static Component constantEffect(Holder<MobEffect> effect) {
        return text("constant_effect", effectName(effect));
    }

    static Component noConsumption(DyeColor color) {
        return text("no_consume_1", colorName(color));
    }

    static Component noConsumption(DyeColor first, DyeColor second) {
        return text("no_consume_2", colorName(first), colorName(second));
    }

    private static Component colorName(DyeColor color) {
        return Component.translatable("youkaishomecoming.custom_spell.color." + color.getName());
    }

    static boolean showDetails(List<Component> tooltip) {
        if (canSeeDetails(viewer())) return true;
        tooltip.add(text("item.unknown"));
        return false;
    }

    static void addFleshTaste(List<Component> tooltip) {
        Player player = viewer();
        if (player == null) return;
        String taste = player.hasEffect(DanmakuGraze.YOUKAIFIED) ? "youkai"
                : player.hasEffect(FleshFoods.YOUKAIFYING) ? "half_youkai" : "human";
        tooltip.add(text("flesh.taste_" + taste));
    }
}
