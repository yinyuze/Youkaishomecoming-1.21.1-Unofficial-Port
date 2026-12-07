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

public final class LampreyFishing {
    public static final EntityType<LampreyEntity> LAMPREY = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("lamprey"),
            EntityType.Builder.of(LampreyEntity::new, MobCategory.WATER_CREATURE).sized(0.5F, 0.4F)
                    .clientTrackingRange(4).build(null));
    static final Item BUCKET = Registry.register(BuiltInRegistries.ITEM, id("lamprey_bucket"),
            new MobBucketItem(LAMPREY, Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));

    static void register(List<Item> foods) {
        FabricDefaultAttributeRegistry.register(LAMPREY, LampreyEntity.createAttributes());
        SpawnPlacements.register(LAMPREY, SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterAnimal::checkSurfaceWaterAnimalSpawnRules);
        BiomeModifications.addSpawn(BiomeSelectors.tag(TagKey.create(Registries.BIOME, id("spawns/lamprey"))),
                MobCategory.WATER_CREATURE, LAMPREY, 15, 3, 5);
        foods.add(BUCKET);
        Registry.register(BuiltInRegistries.ITEM, id("lamprey_spawn_egg"), new SpawnEggItem(LAMPREY, -3814463, -6646165, new Item.Properties()));
    }
}
