package dev.xkmc.youkaishomecoming.fabric.animals;

import dev.xkmc.youkaishomecoming.fabric.animals.boar.BoarEntity;
import dev.xkmc.youkaishomecoming.fabric.animals.deer.DeerEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class GameAnimals {
    public static final EntityType<DeerEntity> DEER = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("deer"),
            EntityType.Builder.of(DeerEntity::new, MobCategory.CREATURE).sized(0.9F, 2F).clientTrackingRange(10).build(null));
    public static final EntityType<BoarEntity> BOAR = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("boar"),
            EntityType.Builder.of(BoarEntity::new, MobCategory.CREATURE).sized(1F, 1F).clientTrackingRange(10).build(null));
    public static final TagKey<Biome> WHITE_GRAPE = spawns("white_grape");
    public static final TagKey<Biome> BLACK_GRAPE = spawns("black_grape");
    public static final SoundEvent DEER_AMBIENT = sound("deer_ambient");
    public static final SoundEvent DEER_HURT = sound("deer_hurt");
    public static final SoundEvent DEER_DEATH = sound("deer_death");

    private GameAnimals() {}

    public static void register() {
        setup("deer", DEER, DeerEntity.createAttributes(), 0xc77e55, 0xe8ddd0);
        setup("boar", BOAR, BoarEntity.createAttributes(), 0x60554a, 0x3e342f);
    }

    private static <T extends Animal> void setup(String name, EntityType<T> entity,
                                                  AttributeSupplier.Builder attributes, int primary, int secondary) {
        FabricDefaultAttributeRegistry.register(entity, attributes);
        SpawnPlacements.register(entity, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules);
        BiomeModifications.addSpawn(BiomeSelectors.tag(spawns(name)), MobCategory.CREATURE, entity, 10, 1, 2);
        Registry.register(BuiltInRegistries.ITEM, id(name + "_spawn_egg"),
                new SpawnEggItem(entity, primary, secondary, new Item.Properties()));
    }

    private static TagKey<Biome> spawns(String path) { return TagKey.create(Registries.BIOME, id("spawns/" + path)); }
    private static SoundEvent sound(String path) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id(path), SoundEvent.createVariableRangeEvent(id(path)));
    }
}
