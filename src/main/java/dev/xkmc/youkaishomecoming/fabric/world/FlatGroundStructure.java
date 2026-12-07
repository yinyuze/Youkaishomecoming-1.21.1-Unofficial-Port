package dev.xkmc.youkaishomecoming.fabric.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntBinaryOperator;

public final class FlatGroundStructure extends Structure {
    private static final MapCodec<FlatGroundStructure> CODEC = RecordCodecBuilder.<FlatGroundStructure>mapCodec(instance -> instance.group(
            settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(structure -> structure.startPool),
            Codec.intRange(0, 7).fieldOf("size").forGetter(structure -> structure.size),
            Codec.BOOL.fieldOf("use_expansion_hack").forGetter(structure -> structure.expand),
            Codec.intRange(1, 128).fieldOf("max_distance_from_center").forGetter(structure -> structure.distance),
            Codec.intRange(1, 128).fieldOf("flat_check_range").forGetter(structure -> structure.range),
            Codec.intRange(1, 128).fieldOf("height_tolerance").forGetter(structure -> structure.tolerance)
    ).apply(instance, FlatGroundStructure::new)).validate(structure -> {
        int margin = switch (structure.terrainAdaptation()) {
            case NONE -> 0;
            case BURY, BEARD_THIN, BEARD_BOX, ENCAPSULATE -> 12;
        };
        return structure.distance + margin <= 128 ? DataResult.success(structure)
                : DataResult.error(() -> "Structure radius with terrain adaptation must be at most 128");
    });
    private static final StructureType<FlatGroundStructure> TYPE = () -> CODEC;
    private final Holder<StructureTemplatePool> startPool;
    private final int size;
    private final boolean expand;
    private final int distance;
    private final int range;
    private final int tolerance;

    private FlatGroundStructure(StructureSettings settings, Holder<StructureTemplatePool> startPool,
                                int size, boolean expand, int distance, int range, int tolerance) {
        super(settings);
        this.startPool = startPool;
        this.size = size;
        this.expand = expand;
        this.distance = distance;
        this.range = range;
        this.tolerance = tolerance;
    }

    public static void register() {
        Registry.register(BuiltInRegistries.STRUCTURE_TYPE, YoukaisHomecoming.id("flat_check"), TYPE);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        var chunk = context.chunkPos();
        var generator = context.chunkGenerator();
        var surface = flatHeight(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), range, tolerance,
                generator.getSeaLevel(), (x, z) -> {
                    int y = generator.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                            context.heightAccessor(), context.randomState());
                    var biome = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y),
                            QuartPos.fromBlock(z), context.randomState().sampler());
                    return biomes().contains(biome) ? y : generator.getSeaLevel();
                });
        if (surface.isEmpty()) return Optional.empty();
        var origin = new BlockPos(chunk.getMinBlockX(), surface.getAsInt(), chunk.getMinBlockZ());
        return JigsawPlacement.addPieces(context, startPool, Optional.empty(), size, origin, expand, Optional.empty(), distance,
                PoolAliasLookup.EMPTY, DimensionPadding.ZERO, LiquidSettings.APPLY_WATERLOGGING);
    }

    public static OptionalInt flatHeight(int centerX, int centerZ, int range, int tolerance, int seaLevel,
                                         IntBinaryOperator height) {
        int minimum = Integer.MAX_VALUE;
        int maximum = Integer.MIN_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int y = height.applyAsInt(centerX + dx * range, centerZ + dz * range);
                if (y <= seaLevel) return OptionalInt.empty();
                minimum = Math.min(minimum, y);
                maximum = Math.max(maximum, y);
                if (maximum - minimum > tolerance) return OptionalInt.empty();
            }
        }
        return OptionalInt.of((minimum + maximum) / 2);
    }

    @Override
    public StructureType<?> type() {
        return TYPE;
    }
}
