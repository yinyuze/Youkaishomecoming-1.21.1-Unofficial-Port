package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;

public final class CrabGrabTrigger {
    private static final PlayerActionTrigger GRAB = new PlayerActionTrigger();

    public static void register() {
        Registry.register(BuiltInRegistries.TRIGGER_TYPES, YoukaisHomecoming.id("crab_grab"), GRAB);
    }

    public static void award(ServerPlayer player) { GRAB.award(player); }
}
