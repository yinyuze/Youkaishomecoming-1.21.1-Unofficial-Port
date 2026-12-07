package dev.xkmc.youkaishomecoming.fabric.test;

import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

public final class WorldGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "world_structures")
    public void gensokyoBiomesKeepTheirOwnTreePlacements(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var biomes = registries.registryOrThrow(Registries.BIOME);
        var placements = registries.registryOrThrow(Registries.PLACED_FEATURE);
        var group = TagKey.create(Registries.BIOME, YoukaisHomecoming.id("youkai_biomes"));
        var phase = GenerationStep.Decoration.VEGETAL_DECORATION.ordinal();
        for (var entry : java.util.Map.of(
                "sakura_forest", java.util.List.of("sakura_forest_cherry", "sakura_forest_oak"),
                "sakura_birch_forest", java.util.List.of("sakura_forest_cherry", "sakura_forest_birch"),
                "sakura_taiga", java.util.List.of("sakura_forest_pine", "sakura_forest_spruce"),
                "animal_path", java.util.List.of("animal_path_oak")).entrySet()) {
            var biome = biomes.getHolderOrThrow(ResourceKey.create(Registries.BIOME, YoukaisHomecoming.id(entry.getKey())));
            helper.assertTrue(biome.is(group), "Missing Gensokyo biome tag for " + entry.getKey());
            var vegetation = biome.value().getGenerationSettings().features().get(phase);
            for (var path : entry.getValue()) {
                var expected = placements.getHolderOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, YoukaisHomecoming.id(path)));
                helper.assertTrue(vegetation.contains(expected), "Missing original tree placement " + path);
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "world_structures", timeoutTicks = 1200)
    public void youkaiNestGeneratesAndItsStartRoundTrips(GameTestHelper helper) {
        var level = helper.getLevel();
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getOrThrow(ResourceKey.create(Registries.STRUCTURE, YoukaisHomecoming.id("youkai_nest")));
        var set = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET)
                .getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, YoukaisHomecoming.id("youkai_nest")));
        helper.assertTrue(set.placement() instanceof RandomSpreadStructurePlacement, "Nest must use random spread placement");
        var placement = (RandomSpreadStructurePlacement) set.placement();
        var expected = new RandomSpreadStructurePlacement(32, 8, RandomSpreadType.LINEAR, 1662698244);
        for (int region = -2; region <= 2; region++) {
            var actualChunk = placement.getPotentialStructureChunk(level.getSeed(), 32 * region, 0);
            helper.assertTrue(actualChunk.equals(expected.getPotentialStructureChunk(level.getSeed(), 32 * region, 0)),
                    "Nest placement differs from NeoForge in region " + region);
        }
        var chunk = placement.getPotentialStructureChunk(level.getSeed(), 0, 0);
        var chunkSource = level.getChunkSource();
        var generator = chunkSource.getGenerator();
        var start = structure.generate(level.registryAccess(), generator, generator.getBiomeSource(), chunkSource.randomState(),
                level.getStructureManager(), level.getSeed(), chunk, 0, level, biome -> true);
        helper.assertTrue(start.isValid() && start.getPieces().size() == 1, "Nest generator did not create a single original piece");
        var context = StructurePieceSerializationContext.fromLevel(level);
        var loaded = StructureStart.loadStaticStart(context, start.createTag(context, chunk), level.getSeed());
        helper.assertTrue(loaded != null && loaded.isValid() && loaded.getPieces().getFirst().getBoundingBox()
                .equals(start.getPieces().getFirst().getBoundingBox()), "Nest bounds changed after saving and loading");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "world_structures")
    public void shrineTerrainRejectsSteepAndSeaLevelSites(GameTestHelper helper) {
        var height = dev.xkmc.youkaishomecoming.fabric.world.FlatGroundStructure.flatHeight(0, 0, 30, 6, 63,
                (x, z) -> x == -30 && z == 30 ? 70 : 76);
        helper.assertTrue(height.orElseThrow() == 73, "The shrine must use the midpoint of the nine surface samples");
        var uneven = dev.xkmc.youkaishomecoming.fabric.world.FlatGroundStructure.flatHeight(0, 0, 30, 6, 63,
                (x, z) -> x == 30 && z == 30 ? 77 : 70);
        helper.assertTrue(uneven.isEmpty(), "A seven-block altitude difference must reject the site");
        var shore = dev.xkmc.youkaishomecoming.fabric.world.FlatGroundStructure.flatHeight(0, 0, 30, 6, 63,
                (x, z) -> x == 0 && z == -30 ? 63 : 69);
        helper.assertTrue(shore.isEmpty(), "A sea-level sample must reject the site");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "world_structures")
    public void youkaiNestUsesOriginalChestAndBarrelLoot(GameTestHelper helper) {
        var level = helper.getLevel();
        var templateId = YoukaisHomecoming.id("youkai_nest");
        var template = level.getStructureManager().get(templateId).orElseThrow();
        var processors = level.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST)
                .getOrThrow(ResourceKey.create(Registries.PROCESSOR_LIST, templateId));
        var origin = helper.absolutePos(new BlockPos(1, 8, 1));
        var settings = new StructurePlaceSettings();
        processors.list().forEach(settings::addProcessor);
        helper.assertTrue(template.getSize().getX() == 15 && template.getSize().getY() == 12 && template.getSize().getZ() == 11,
                "Nest template dimensions changed");
        helper.assertTrue(template.placeInWorld(level, origin, origin, settings, level.random, 2), "Nest failed to place");
        var rumia = level.getEntities(dev.xkmc.youkaishomecoming.fabric.CharacterContent.RUMIA,
                new net.minecraft.world.phys.AABB(net.minecraft.world.phys.Vec3.atLowerCornerOf(origin),
                        net.minecraft.world.phys.Vec3.atLowerCornerOf(origin.offset(template.getSize()))), entity -> entity.isAlive());
        helper.assertTrue(rumia.size() == 1, "Youkai nest must contain one living Rumia");
        rumia.forEach(net.minecraft.world.entity.Entity::discard);
        checkLoot(helper, origin.offset(6, 1, 7), "chest");
        checkLoot(helper, origin.offset(4, 0, 4), "barrel");
        var cuttingBoard = (vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity) level.getBlockEntity(origin.offset(5, 1, 6));
        helper.assertTrue(cuttingBoard != null && cuttingBoard.getStoredItem()
                .is(vectorwing.farmersdelight.common.registry.ModItems.FLINT_KNIFE.get()), "Refabricated cutting board lost the stored flint knife");
        helper.succeed();
    }

    private static void checkLoot(GameTestHelper helper, BlockPos pos, String name) {
        var level = helper.getLevel();
        helper.assertTrue(level.getBlockState(pos).is(name.equals("chest") ? Blocks.CHEST : Blocks.BARREL), "Missing " + name);
        var container = (RandomizableContainer) level.getBlockEntity(pos);
        var table = ResourceKey.create(Registries.LOOT_TABLE, YoukaisHomecoming.id("chests/youkai_nest/" + name));
        helper.assertTrue(table.equals(container.getLootTable()), "Wrong loot table for " + name);
        container.unpackLootTable(null);
        int bones = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            var stack = container.getItem(slot);
            if (stack.is(Items.BONE)) bones += stack.getCount();
        }
        helper.assertTrue(bones == 16, "Wrong guaranteed bone count for " + name);
    }
}
