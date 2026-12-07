package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.chat.Component;

public record SpellSettingsUpdate(int slot, boolean homing, CustomSpellSettings settings) implements CustomPacketPayload {
    public static final Type<SpellSettingsUpdate> TYPE = new Type<>(YoukaisHomecoming.id("spell_settings_update"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpellSettingsUpdate> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SpellSettingsUpdate::slot, ByteBufCodecs.BOOL, SpellSettingsUpdate::homing,
            ByteBufCodecs.fromCodec(CustomSpellSettings.CODEC), SpellSettingsUpdate::settings, SpellSettingsUpdate::new);

    @Override
    public Type<SpellSettingsUpdate> type() {
        return TYPE;
    }

    static void register() {
        PayloadTypeRegistry.playC2S().register(TYPE, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (update, context) -> {
            var player = context.player();
            if (player.getInventory().selected != update.slot()) return;
            var stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof CustomDanmakuSpellItem spell) || spell.isHoming() != update.homing()) return;
            if (!update.settings().withinEditorLimits()) {
                player.sendSystemMessage(Component.translatable("youkaishomecoming.spell.invalid"));
                return;
            }
            var rules = HomecomingConfig.customSpellRules(false);
            if (!rules.permits(update.settings())) {
                player.sendSystemMessage(Component.translatable("youkaishomecoming.spell.duration_limit", rules.maxDuration()));
                return;
            }
            stack.set(YoukaisHomecoming.SPELL_SETTINGS, update.settings());
        });
    }
}
