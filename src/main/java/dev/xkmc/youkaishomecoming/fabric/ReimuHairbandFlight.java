package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

final class ReimuHairbandFlight {
    private static final AttachmentType<Boolean> GRANTED = AttachmentRegistry.<Boolean>builder()
            .persistent(Codec.BOOL).buildAndRegister(YoukaisHomecoming.id("hairband_granted_flight"));

    private ReimuHairbandFlight() {
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                updateFlight(player);
            }
        });
    }

    static void updateFlight(ServerPlayer player) {
        if (player.gameMode.isCreative() || player.gameMode.getGameModeForPlayer() == GameType.SPECTATOR) {
            if (player.hasAttached(GRANTED)) player.removeAttached(GRANTED);
            return;
        }
        var abilities = player.getAbilities();
        boolean wearing = HomecomingConfig.hairbandFlight() && ReimuHairbandItem.isWornBy(player)
                || CirnoWingsItem.isWornBy(player) && player.hasEffect(DanmakuGraze.FAIRY);
        if (wearing && !abilities.mayfly) {
            abilities.mayfly = true;
            player.setAttached(GRANTED, true);
            player.onUpdateAbilities();
        } else if (!wearing && player.getAttachedOrElse(GRANTED, false)) {
            player.removeAttached(GRANTED);
            if (abilities.mayfly || abilities.flying) {
                abilities.mayfly = false;
                abilities.flying = false;
                player.onUpdateAbilities();
            }
        }
    }
}
