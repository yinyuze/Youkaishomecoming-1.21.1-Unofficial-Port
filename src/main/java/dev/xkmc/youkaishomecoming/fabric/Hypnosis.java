package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class Hypnosis extends MobEffect {
    public static final Holder<MobEffect> EFFECT = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            id("hypnosis"), new Hypnosis());
    public static final Holder<Potion> POTION = potion("hypnosis", 3600);
    public static final Holder<Potion> LONG_POTION = potion("long_hypnosis", 9600);

    private Hypnosis() { super(MobEffectCategory.NEUTRAL, 0xC6B3DF); }

    private static Holder<Potion> potion(String path, int duration) {
        return Registry.registerForHolder(BuiltInRegistries.POTION, id(path),
                new Potion(path, new MobEffectInstance(EFFECT, duration)));
    }

    static void register() {
        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> {
            builder.addMix(Potions.WEAKNESS, BuiltInRegistries.ITEM.get(id("stripped_mandrake_root")), POTION);
            builder.addMix(POTION, Items.REDSTONE, LONG_POTION);
        });
    }
}
