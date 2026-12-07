package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

record FlaskVolumeIngredient(Item item, boolean filled) implements CustomIngredient {
    private static final CustomIngredientSerializer<FlaskVolumeIngredient> SERIALIZER = new CustomIngredientSerializer<>() {
        @Override public ResourceLocation getIdentifier() { return YoukaisHomecoming.id("flask_volume"); }

        @Override public MapCodec<FlaskVolumeIngredient> getCodec(boolean allowEmpty) {
            return RecordCodecBuilder.mapCodec(builder -> builder.group(
                    BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(FlaskVolumeIngredient::item),
                    Codec.BOOL.optionalFieldOf("filled", true).forGetter(FlaskVolumeIngredient::filled)
            ).apply(builder, FlaskVolumeIngredient::new));
        }

        @Override public StreamCodec<RegistryFriendlyByteBuf, FlaskVolumeIngredient> getPacketCodec() {
            return StreamCodec.composite(
                    ByteBufCodecs.registry(Registries.ITEM), FlaskVolumeIngredient::item,
                    ByteBufCodecs.BOOL, FlaskVolumeIngredient::filled, FlaskVolumeIngredient::new);
        }
    };

    static void register() { CustomIngredientSerializer.register(SERIALIZER); }

    @Override public boolean test(ItemStack stack) {
        return stack.is(item) && CondimentFlasks.amount(stack) == (filled ? FluidConstants.BUCKET : 0);
    }

    @Override public List<ItemStack> getMatchingStacks() { return List.of(item.getDefaultInstance()); }
    @Override public boolean requiresTesting() { return true; }
    @Override public CustomIngredientSerializer<?> getSerializer() { return SERIALIZER; }
}
