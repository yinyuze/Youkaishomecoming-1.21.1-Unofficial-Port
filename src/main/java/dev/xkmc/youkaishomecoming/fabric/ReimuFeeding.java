package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

final class ReimuFeeding extends SimpleCriterionTrigger<ReimuFeeding.Food> {
    private static final ReimuFeeding TRIGGER = new ReimuFeeding();

    static void register() {
        Registry.register(BuiltInRegistries.TRIGGER_TYPES, id("feed_reimu"), TRIGGER);
    }

    static boolean fed(ServerPlayer player, ItemStack food) {
        var advancement = player.server.getAdvancements().get(id("main/feed_reimu"));
        if (advancement == null) {
            TRIGGER.trigger(player, requirement -> requirement.item().test(food));
            return false;
        }
        var progress = player.getAdvancements().getOrStartProgress(advancement);
        var key = BuiltInRegistries.ITEM.getKey(food.getItem()).toString();
        var criterion = progress.getCriterion(key);
        boolean pending = criterion != null && !criterion.isDone();
        TRIGGER.trigger(player, requirement -> requirement.item().test(food));
        return pending && criterion.isDone();
    }

    @Override public Codec<Food> codec() { return Food.CODEC; }

    record Food(Optional<ContextAwarePredicate> player, ItemPredicate item) implements SimpleInstance {
        static final Codec<Food> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ContextAwarePredicate.CODEC.optionalFieldOf("player").forGetter(Food::player),
                ItemPredicate.CODEC.fieldOf("item").forGetter(Food::item)
        ).apply(instance, Food::new));
    }
}
