package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

final class PlayerActionTrigger extends SimpleCriterionTrigger<PlayerActionTrigger.Instance> {
    static PlayerActionTrigger register(String path) {
        return Registry.register(BuiltInRegistries.TRIGGER_TYPES, YoukaisHomecoming.id(path), new PlayerActionTrigger());
    }

    record Instance(Optional<ContextAwarePredicate> player) implements SimpleInstance {
        static final Codec<Instance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player)
        ).apply(instance, Instance::new));
    }

    @Override
    public Codec<Instance> codec() {
        return Instance.CODEC;
    }

    void award(ServerPlayer player) {
        trigger(player, predicate -> true);
    }
}
