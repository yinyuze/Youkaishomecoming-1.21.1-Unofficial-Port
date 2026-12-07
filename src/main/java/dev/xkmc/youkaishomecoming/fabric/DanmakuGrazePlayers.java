package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.WeakHashMap;

final class DanmakuGrazePlayers {
    private static final WeakHashMap<ServerLevel, Snapshot> TRACKED = new WeakHashMap<>();

    private DanmakuGrazePlayers() {
    }

    static List<Entry> in(ServerLevel level) {
        long tick = level.getGameTime();
        Snapshot cached = TRACKED.get(level);
        if (cached != null && cached.tick == tick) return cached.players;

        List<Entry> players = level.players().stream().filter(DanmakuGraze::canGraze)
                .map(player -> new Entry(player, player.getBoundingBox().inflate(2))).toList();
        TRACKED.put(level, new Snapshot(tick, players));
        return players;
    }

    static void clear() {
        TRACKED.clear();
    }

    record Entry(ServerPlayer player, AABB nearby) {
    }

    private record Snapshot(long tick, List<Entry> players) {
    }
}
