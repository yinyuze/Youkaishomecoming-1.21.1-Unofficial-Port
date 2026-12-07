package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;

final class YoukaiBossBar {
    private final LivingEntity owner;
    private final ServerBossEvent bar;
    private int lastCombat;

    YoukaiBossBar(LivingEntity owner) {
        this.owner = owner;
        bar = new ServerBossEvent(owner.getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_20);
        bar.setVisible(false);
    }

    void tick(boolean active) {
        if (active) lastCombat = owner.tickCount + 40;
        bar.setVisible(owner.isAlive() && owner.tickCount < lastCombat);
        bar.setName(owner.getDisplayName());
        bar.setProgress(owner.getHealth() / owner.getMaxHealth());
    }

    void add(ServerPlayer player) { bar.addPlayer(player); }

    void remove(ServerPlayer player) { bar.removePlayer(player); }
}
