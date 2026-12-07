package dev.xkmc.youkaishomecoming.fabric.world;

import com.mojang.datafixers.util.Pair;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import terrablender.api.Region;
import terrablender.api.RegionType;
import terrablender.api.Regions;
import terrablender.api.TerraBlenderApi;

import java.util.function.Consumer;

public final class GensokyoRegion extends Region implements TerraBlenderApi {
    public GensokyoRegion() {
        super(YoukaisHomecoming.id("overworld"), RegionType.OVERWORLD, 2);
    }

    @Override public void onTerraBlenderInitialized() {
        Regions.register(this);
    }

    @Override public void addBiomes(Registry<Biome> registry, Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        addModifiedVanillaOverworldBiomes(mapper, builder -> {
            var forest = biome("sakura_forest");
            var birch = biome("sakura_birch_forest");
            var taiga = biome("sakura_taiga");
            builder.replaceBiome(Biomes.FOREST, forest);
            builder.replaceBiome(Biomes.FLOWER_FOREST, forest);
            builder.replaceBiome(Biomes.BIRCH_FOREST, birch);
            builder.replaceBiome(Biomes.OLD_GROWTH_BIRCH_FOREST, birch);
            builder.replaceBiome(Biomes.TAIGA, taiga);
            builder.replaceBiome(Biomes.OLD_GROWTH_SPRUCE_TAIGA, taiga);
            builder.replaceBiome(Biomes.PLAINS, biome("animal_path"));
        });
    }

    private static ResourceKey<Biome> biome(String path) {
        return ResourceKey.create(Registries.BIOME, YoukaisHomecoming.id(path));
    }
}
