package dev.xkmc.youkaishomecoming.compat.touhoulittlemaid;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

final class MaidDanmakuMemory {
    private static final int TIMEOUT_TICKS = 60 * 20;
    private static final Map<MinecraftServer, Map<Target, Long>> PERMISSIONS = new WeakHashMap<>();

    private MaidDanmakuMemory() {
    }

    static void recordAttack(ServerLevel level, UUID owner, ResourceLocation type) {
        PERMISSIONS.computeIfAbsent(level.getServer(), server -> new HashMap<>())
                .put(new Target(owner, type), level.getGameTime() + TIMEOUT_TICKS);
    }

    static boolean canAttack(ServerLevel level, UUID owner, ResourceLocation type) {
        var permissions = PERMISSIONS.get(level.getServer());
        return permissions != null && permissions.getOrDefault(new Target(owner, type), 0L) > level.getGameTime();
    }

    static void keepEngaged(ServerLevel level, UUID owner, ResourceLocation type) {
        var permissions = PERMISSIONS.get(level.getServer());
        if (permissions == null) return;
        long now = level.getGameTime();
        permissions.computeIfPresent(new Target(owner, type),
                (target, expiry) -> expiry > now ? now + TIMEOUT_TICKS : null);
    }

    static void prune(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        if (now % TIMEOUT_TICKS != 0) return;
        var permissions = PERMISSIONS.get(server);
        if (permissions != null) permissions.values().removeIf(expiry -> expiry <= now);
    }

    private record Target(UUID owner, ResourceLocation type) {}
}
