package dev.xkmc.youkaishomecoming.fabric.test.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.ladysnake.cca.api.v3.component.ComponentProvider;
import org.ladysnake.cca.api.v3.component.sync.ComponentPacketWriter;
import org.ladysnake.cca.api.v3.component.sync.PlayerSyncPredicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "org.ladysnake.cca.api.v3.component.ComponentKey", remap = false)
abstract class MockPlayerComponentSyncMixin {
    @Inject(method = "syncWith(Lnet/minecraft/server/level/ServerPlayer;Lorg/ladysnake/cca/api/v3/component/ComponentProvider;Lorg/ladysnake/cca/api/v3/component/sync/ComponentPacketWriter;Lorg/ladysnake/cca/api/v3/component/sync/PlayerSyncPredicate;)V",
            at = @At("HEAD"), cancellable = true)
    private void youkaishomecoming$skipSyncToHeadlessGameTestPlayer(ServerPlayer receiver, ComponentProvider provider,
                                                                   ComponentPacketWriter writer, PlayerSyncPredicate predicate,
                                                                   CallbackInfo ci) {
        // GameTestHelper's fake client does not negotiate any component channels.
        if (receiver.getGameProfile().getName().equals("test-mock-player")) ci.cancel();
    }
}
