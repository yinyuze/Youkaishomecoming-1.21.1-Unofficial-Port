package dev.xkmc.youkaishomecoming.fabric.client;

import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class SpellTargetHighlight {
    private static LivingEntity target;

    private SpellTargetHighlight() {
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var player = client.player;
            target = player == null ? null : YoukaisHomecoming.highlightedSpellTarget(player);
        });
    }

    public static boolean contains(Entity entity) {
        return target != null && entity == target && target.isAlive();
    }
}
