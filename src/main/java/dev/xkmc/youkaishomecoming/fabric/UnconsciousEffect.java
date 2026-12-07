package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.player.Player;

public final class UnconsciousEffect extends MobEffect {
    public static final Holder<MobEffect> EFFECT = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            YoukaisHomecoming.id("unconscious"), new UnconsciousEffect());

    private UnconsciousEffect() {
        super(MobEffectCategory.BENEFICIAL, -5522492);
    }

    static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((target, source, amount) -> {
            if (source.getEntity() instanceof Player player) KoishiHatItem.reveal(player);
            return true;
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!level.isClientSide && player.hasEffect(EFFECT)) {
                var pos = hit.getBlockPos();
                var type = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getNamespace();
                if (type.equals("lootr") || level.getBlockEntity(pos) instanceof RandomizableContainer container
                        && container.getLootTable() != null) KoishiHatItem.reveal(player);
            }
            return InteractionResult.PASS;
        });
    }
}
