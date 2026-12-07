package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class TunaFishing {
    public static final EntityType<TunaEntity> TUNA = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("tuna"),
            EntityType.Builder.of(TunaEntity::new, MobCategory.WATER_AMBIENT).sized(3F, 1.2F)
                    .clientTrackingRange(4).build(null));
    static final Item BUCKET = Registry.register(BuiltInRegistries.ITEM, id("tuna_bucket"),
            new MobBucketItem(TUNA, Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));

    static void register(List<Item> foods) {
        FabricDefaultAttributeRegistry.register(TUNA, TunaEntity.createAttributes());
        SpawnPlacements.register(TUNA, SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterAnimal::checkSurfaceWaterAnimalSpawnRules);
        BiomeModifications.addSpawn(BiomeSelectors.tag(TagKey.create(Registries.BIOME, id("spawns/tuna"))),
                MobCategory.WATER_AMBIENT, TUNA, 10, 1, 1);
        foods.add(BUCKET);
        Registry.register(BuiltInRegistries.ITEM, id("tuna_spawn_egg"),
                new SpawnEggItem(TUNA, 0x1e4d8b, 0xc0c0c0, new Item.Properties()));
    }
}
