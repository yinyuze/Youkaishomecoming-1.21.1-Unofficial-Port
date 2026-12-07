package dev.xkmc.youkaishomecoming.fabric.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

import java.util.stream.Stream;

public final class PathTreePlacement extends PlacementModifier {
    private static final Codec<ResourceKey<NormalNoise.NoiseParameters>> NOISE_KEY = ResourceKey.codec(Registries.NOISE);
    private static final MapCodec<PathTreePlacement> CODEC = RecordCodecBuilder.<PathTreePlacement>mapCodec(instance -> instance.group(
            NOISE_KEY.fieldOf("noise").forGetter(placement -> placement.noise),
            Codec.DOUBLE.fieldOf("reference").forGetter(placement -> placement.reference),
            Codec.DOUBLE.fieldOf("low").forGetter(placement -> placement.low),
            Codec.DOUBLE.fieldOf("high").forGetter(placement -> placement.high),
            Codec.doubleRange(0, 256).fieldOf("min").forGetter(placement -> placement.min),
            Codec.doubleRange(1, 256).fieldOf("max").forGetter(placement -> placement.max)
    ).apply(instance, PathTreePlacement::new)).validate(placement -> placement.low < placement.high && placement.min <= placement.max
            ? DataResult.success(placement) : DataResult.error(() -> "Invalid animal path noise or density range"));
    private static final PlacementModifierType<PathTreePlacement> TYPE = () -> CODEC;

    private final ResourceKey<NormalNoise.NoiseParameters> noise;
    private final double reference;
    private final double low;
    private final double high;
    private final double min;
    private final double max;

    private PathTreePlacement(ResourceKey<NormalNoise.NoiseParameters> noise, double reference, double low, double high, double min, double max) {
        this.noise = noise;
        this.reference = reference;
        this.low = low;
        this.high = high;
        this.min = min;
        this.max = max;
    }

    public static void register() {
        Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, YoukaisHomecoming.id("noise"), TYPE);
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos pos) {
        if (!(context.getLevel().getChunkSource() instanceof ServerChunkCache cache)) return Stream.empty();
        var sampler = cache.randomState().getOrCreateNoise(noise);
        var positions = Stream.<BlockPos>builder();
        for (int attempt = 0; attempt < max; attempt++) {
            var sample = pos.offset(random.nextInt(16), 0, random.nextInt(16));
            double delta = Math.abs(sampler.getValue(sample.getX(), 0, sample.getZ()) - reference);
            if (delta < low) continue;
            double normalized = (Mth.clamp(delta, low, high) - low) / (high - low);
            if (random.nextFloat() < Mth.lerp(normalized, min, max) / max) positions.add(sample);
        }
        return positions.build();
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE;
    }
}
