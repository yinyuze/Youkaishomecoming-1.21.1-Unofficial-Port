package dev.xkmc.youkaishomecoming.fabric.world;

import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

public final class YoukaiNest {
    private static final int SEARCH_RADIUS = 128;
    private static final int SEARCH_CHUNKS = SEARCH_RADIUS / 16;
    public static final int HOME_RADIUS = 8;

    private final ResourceKey<Structure> structureKey;
    private @Nullable GlobalPos home;
    private long nextSearch;

    public YoukaiNest() { this("youkai_nest"); }

    public YoukaiNest(String structure) {
        structureKey = ResourceKey.create(Registries.STRUCTURE, YoukaisHomecoming.id(structure));
    }

    public void tick(PathfinderMob mob) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        if (home != null && home.dimension() != level.dimension()) clear(mob);
        if (home != null || level.getGameTime() < nextSearch) return;
        nextSearch = level.getGameTime() + 200 + mob.getRandom().nextInt(100);
        var closest = findLoaded(level, mob.blockPosition());
        if (closest != null) bind(mob, GlobalPos.of(level.dimension(), closest));
    }

    public void bind(PathfinderMob mob, GlobalPos pos) {
        if (pos.dimension() != mob.level().dimension()) return;
        home = pos;
        mob.restrictTo(pos.pos(), HOME_RADIUS);
    }

    public boolean shouldReturn(PathfinderMob mob) {
        return home != null && home.dimension() == mob.level().dimension() && !mob.isWithinRestriction();
    }

    public void save(CompoundTag tag) {
        tag.remove("Nest");
        if (home != null) GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, home).result()
                .ifPresent(value -> tag.put("Nest", value));
    }

    public void load(PathfinderMob mob, CompoundTag tag) {
        clear(mob);
        if (tag.contains("Nest")) GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("Nest")).result()
                .ifPresent(pos -> bind(mob, pos));
    }

    private void clear(PathfinderMob mob) {
        home = null;
        nextSearch = 0;
        mob.clearRestriction();
    }

    public static BlockPos entranceArea(StructureStart start) {
        var piece = start.getPieces().getFirst().getBoundingBox();
        return piece.getCenter().atY(piece.minY() + 1);
    }

    private @Nullable BlockPos findLoaded(ServerLevel level, BlockPos from) {
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(structureKey);
        if (structure == null) return null;
        var source = level.getChunkSource();
        int originX = from.getX() >> 4;
        int originZ = from.getZ() >> 4;
        BlockPos closest = null;
        double distance = SEARCH_RADIUS * SEARCH_RADIUS;
        for (int x = originX - SEARCH_CHUNKS; x <= originX + SEARCH_CHUNKS; x++) {
            for (int z = originZ - SEARCH_CHUNKS; z <= originZ + SEARCH_CHUNKS; z++) {
                var chunk = source.getChunkNow(x, z);
                if (chunk == null) continue;
                var start = chunk.getStartForStructure(structure);
                if (start == null || !start.isValid()) continue;
                var center = entranceArea(start);
                double candidate = center.distSqr(from);
                if (candidate <= distance) {
                    closest = center;
                    distance = candidate;
                }
            }
        }
        return closest;
    }
}
