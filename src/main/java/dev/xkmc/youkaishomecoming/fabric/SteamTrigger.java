package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

final class SteamTrigger extends SimpleCriterionTrigger<SteamTrigger.Instance> {
    @Override
    public Codec<Instance> codec() {
        return Instance.CODEC;
    }

    void cooked(ServerPlayer player, ItemStack stack, int layer) {
        trigger(player, criteria -> criteria.rack.matches(layer) && criteria.item.map(item -> item.test(stack)).orElse(true));
    }

    record Instance(Optional<ContextAwarePredicate> player, Optional<ItemPredicate> item,
                    MinMaxBounds.Ints rack) implements SimpleInstance {
        private static final Codec<Instance> CODEC = RecordCodecBuilder.create(codec -> codec.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                ItemPredicate.CODEC.optionalFieldOf("item").forGetter(Instance::item),
                MinMaxBounds.Ints.CODEC.optionalFieldOf("rack", MinMaxBounds.Ints.ANY).forGetter(Instance::rack)
        ).apply(codec, Instance::new));
    }
}
