package dev.xkmc.youkaishomecoming.fabric.crab;

import dev.xkmc.youkaishomecoming.fabric.CrabGrabTrigger;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class CrabFishing {
    public static final EntityType<CrabEntity> CRAB = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("crab"),
            EntityType.Builder.of(CrabEntity::new, MobCategory.WATER_AMBIENT).sized(0.6F, 0.3F)
                    .clientTrackingRange(10).build(null));
    static final Item BUCKET = Registry.register(BuiltInRegistries.ITEM, id("crab_bucket"),
            new MobBucketItem(CRAB, Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));
    static final TagKey<Biome> MUD = TagKey.create(Registries.BIOME, id("spawns/crab_mud"));
    static final TagKey<Block> GRAVELS = TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:gravels"));
    static final TagKey<Block> DIGGABLE = TagKey.create(Registries.BLOCK, id("crab_digable"));
    static final ResourceKey<LootTable> CRAB_SAND_BASE = loot("sand_base");
    static final ResourceKey<LootTable> CRAB_SAND_RIVER = loot("sand_river");
    static final ResourceKey<LootTable> CRAB_SAND_BEACH = loot("sand_beach");
    static final ResourceKey<LootTable> CRAB_GRAVEL_BASE = loot("gravel_base");
    static final ResourceKey<LootTable> CRAB_GRAVEL_RIVER = loot("gravel_river");
    static final ResourceKey<LootTable> CRAB_GRAVEL_BEACH = loot("gravel_beach");

    private static ResourceKey<LootTable> loot(String name) { return ResourceKey.create(Registries.LOOT_TABLE, id("crab_digging/" + name)); }

    public static void register(List<Item> foods) {
        CrabGrabTrigger.register();
        FabricDefaultAttributeRegistry.register(CRAB, CrabEntity.createAttributes());
        SpawnPlacements.register(CRAB, SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WaterAnimal::checkSurfaceWaterAnimalSpawnRules);
        BiomeModifications.addSpawn(BiomeSelectors.tag(TagKey.create(Registries.BIOME, id("spawns/crab"))),
                MobCategory.WATER_AMBIENT, CRAB, 10, 1, 2);
        foods.add(BUCKET);
        Registry.register(BuiltInRegistries.ITEM, id("crab_spawn_egg"),
                new SpawnEggItem(CRAB, 0x727e8b, 0xdbc297, new Item.Properties()));
    }

    static void awardGrab(ServerPlayer player) { CrabGrabTrigger.award(player); }
}
