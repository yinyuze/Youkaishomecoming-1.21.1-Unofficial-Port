package dev.xkmc.youkaishomecoming.fabric.test;

import dev.xkmc.youkaishomecoming.fabric.world.ReturnToNestGoal;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiNavigation;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiNest;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

public final class NestNavigationGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "nest_navigation")
    public void unboundMobDiscoversLoadedStructure(GameTestHelper helper) {
        var level = helper.getLevel();
        var chunkPos = new ChunkPos(helper.absolutePos(new BlockPos(1, 2, 1)));
        var chunk = level.getChunk(chunkPos.x, chunkPos.z);
        var id = dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id("youkai_nest");
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getOrThrow(ResourceKey.create(Registries.STRUCTURE, id));
        var source = level.getChunkSource();
        var generator = source.getGenerator();
        var start = structure.generate(level.registryAccess(), generator, generator.getBiomeSource(), source.randomState(),
                level.getStructureManager(), level.getSeed(), chunkPos, 0, level, biome -> true);
        helper.assertTrue(start.isValid(), "Cannot prepare a valid nest start");
        var previous = chunk.getStartForStructure(structure);
        chunk.setStartForStructure(structure, start);
        try {
            var center = YoukaiNest.entranceArea(start);
            var mob = new NavigationProbe(level);
            mob.setPos(Vec3.atBottomCenterOf(center.offset(10, 0, 0)));
            mob.home.tick(mob);
            helper.assertTrue(mob.hasRestriction() && mob.getRestrictCenter().equals(center) && mob.home.shouldReturn(mob),
                    "A nearby loaded structure must bind the unassigned mob to the center of its first piece");
        } finally {
            chunk.setStartForStructure(structure, previous != null ? previous : StructureStart.INVALID_START);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "nest_navigation")
    public void bindingSurvivesSaveAndResumesFarAway(GameTestHelper helper) {
        var level = helper.getLevel();
        var mob = new NavigationProbe(level);
        var origin = helper.absolutePos(new BlockPos(1, 2, 1));
        var center = origin.offset(160, 0, 0);
        mob.setPos(Vec3.atBottomCenterOf(origin));
        mob.home.bind(mob, GlobalPos.of(level.dimension(), center));
        var saved = new CompoundTag();
        mob.home.save(saved);
        var restored = new NavigationProbe(level);
        restored.setPos(Vec3.atBottomCenterOf(origin));
        restored.home.load(restored, saved);
        helper.assertTrue(restored.getRestrictCenter().equals(center) && restored.getRestrictRadius() == 8,
                "The nest position and radius must survive a reload");
        helper.assertTrue(restored.home.shouldReturn(restored), "A bound mob must attempt to return beyond the discovery radius");
        restored.setPos(Vec3.atBottomCenterOf(center.offset(7, 0, 0)));
        helper.assertTrue(!restored.home.shouldReturn(restored), "A mob within eight blocks may resume its idle goals");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "nest_navigation")
    public void bindingFromAnotherDimensionIsIgnored(GameTestHelper helper) {
        var mob = new NavigationProbe(helper.getLevel());
        var center = helper.absolutePos(new BlockPos(1, 2, 1));
        var tag = new CompoundTag();
        GlobalPos.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, GlobalPos.of(Level.NETHER, center)).result()
                .ifPresent(value -> tag.put("Nest", value));
        mob.home.load(mob, tag);
        helper.assertTrue(!mob.hasRestriction() && !mob.home.shouldReturn(mob), "The saved nest belongs to another dimension");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "nest_ground", timeoutTicks = 140)
    public void groundReturnTakesStepsTowardADistantNest(GameTestHelper helper) {
        var origin = helper.absolutePos(new BlockPos(1, 8, 1));
        runway(helper, origin, -9, 13);
        var mob = spawnProbe(helper, origin);
        var center = origin.offset(160, 0, 0);
        helper.runAfterDelay(3, () -> mob.home.bind(mob, GlobalPos.of(mob.level().dimension(), center)));
        helper.succeedWhen(() -> {
            var path = mob.getNavigation().getPath();
            helper.assertTrue(mob.getX() - origin.getX() > 4, "Ground waypoints did not move the mob toward its distant nest: "
                    + mob.position().subtract(Vec3.atBottomCenterOf(origin)) + ", path " + path);
            helper.assertTrue(!mob.flight.isFlying(), "The mob should walk along an open ground path");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "nest_flight", timeoutTicks = 180)
    public void returnUsesFlightAcrossAGap(GameTestHelper helper) {
        var origin = helper.absolutePos(new BlockPos(1, 10, 1));
        runway(helper, origin, -7, 0);
        runway(helper, origin, 9, 18);
        for (var pos : BlockPos.betweenClosed(origin.offset(1, -8, -7), origin.offset(8, -1, 7))) {
            helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        var mob = spawnProbe(helper, origin, false);
        var center = origin.offset(15, 1, 0);
        mob.flight.startFlight(false);
        mob.home.bind(mob, GlobalPos.of(mob.level().dimension(), center));
        helper.succeedWhen(() -> {
            helper.assertTrue(mob.getX() > origin.getX() + 5, "Flying waypoints did not cross the gap");
            helper.assertTrue(mob.flight.isFlying(), "Returning home must preserve an active flight mode");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "nest_combat")
    public void combatTargetTakesPriorityAndFlightCanBePromoted(GameTestHelper helper) {
        var origin = helper.absolutePos(new BlockPos(1, 8, 1));
        runway(helper, origin, -9, 13);
        var mob = spawnProbe(helper, origin);
        var target = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 3, 1));
        mob.home.bind(mob, GlobalPos.of(mob.level().dimension(), origin.offset(32, 0, 0)));
        mob.setTarget(target);
        helper.assertTrue(!mob.returnGoal.canUse(), "A combat target must prevent the return goal from taking control");
        mob.flight.startFlight(true);
        mob.flight.startFlight(false);
        mob.flight.tick();
        helper.assertTrue(mob.flight.isFlying(), "Combat flight must survive the end of a temporary path");
        mob.flight.walk();
        helper.assertTrue(!mob.flight.isFlying() && !mob.isNoGravity(), "Landing must restore ground movement and gravity");
        mob.discard();
        helper.succeed();
    }

    private static NavigationProbe spawnProbe(GameTestHelper helper, BlockPos pos) {
        return spawnProbe(helper, pos, true);
    }

    private static NavigationProbe spawnProbe(GameTestHelper helper, BlockPos pos, boolean adult) {
        var mob = new NavigationProbe(helper.getLevel());
        mob.setPos(Vec3.atBottomCenterOf(pos));
        mob.setBaby(!adult);
        mob.getRandom().setSeed(19);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static void runway(GameTestHelper helper, BlockPos origin, int from, int to) {
        for (var pos : BlockPos.betweenClosed(origin.offset(from, -1, -8), origin.offset(to, -1, 8))) {
            helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        for (var pos : BlockPos.betweenClosed(origin.offset(from, 0, -8), origin.offset(to, 4, 8))) {
            helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }

    private static final class NavigationProbe extends Zombie {
        final YoukaiNest home = new YoukaiNest();
        final YoukaiNavigation flight = new YoukaiNavigation(this, (control, nav) -> {
            moveControl = control;
            navigation = nav;
        });
        final ReturnToNestGoal returnGoal = new ReturnToNestGoal(this, home, flight, () -> true);

        NavigationProbe(Level level) {
            super(EntityType.ZOMBIE, level);
            setPersistenceRequired();
            goalSelector.addGoal(0, returnGoal);
        }

        @Override protected void registerGoals() {}
        @Override protected boolean isSunSensitive() { return false; }
        @Override public double getAttributeValue(Holder<Attribute> attribute) {
            return attribute == Attributes.FLYING_SPEED ? 0.4 : super.getAttributeValue(attribute);
        }
        @Override public float getWalkTargetValue(BlockPos pos, net.minecraft.world.level.LevelReader level) {
            return 0;
        }
        @Override protected void customServerAiStep() { flight.tick(); }
    }
}
