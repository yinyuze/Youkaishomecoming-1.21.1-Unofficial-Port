package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.youkaishomecoming.fabric.AlcoholDrinks;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public final class DrunkView {
    private static float previousTilt;
    private static float tilt;

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            previousTilt = tilt;
            var effect = client.getCameraEntity() instanceof Player player ? player.getEffect(AlcoholDrinks.DRUNK) : null;
            tilt = Mth.lerp(0.03F, tilt, effect == null ? 0 : Mth.clamp((effect.getAmplifier() + 1) * 0.2F, 0, 1));
        });
    }

    public static void adjustCamera(PoseStack pose, float ticks) {
        var client = Minecraft.getInstance();
        if (!(client.getCameraEntity() instanceof Player player)) return;
        float amount = Mth.lerp(ticks, previousTilt, tilt);
        if (amount < 0.01F) return;
        float angle = amount * amount * 45 * wave(player.tickCount + ticks);
        pose.mulPose(Axis.ZP.rotationDegrees(angle * client.options.fovEffectScale().get().floatValue()));
    }

    public static void adjustInput(Input input) {
        var client = Minecraft.getInstance();
        if (previousTilt <= 0.01F || client.player == null) return;
        float movement = previousTilt * previousTilt * wave(client.player.tickCount);
        float option = client.options.fovEffectScale().get().floatValue();
        float scale = Math.abs(input.forwardImpulse) + 0.3F;
        input.leftImpulse = Mth.clamp(input.leftImpulse + (1.5F - option) * movement * scale * 2, -1, 1);
    }

    private static float wave(float ticks) {
        return Mth.sin((float) (ticks * Math.PI / 30));
    }
}
