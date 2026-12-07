package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class KitchenHeat {
    private static final TagKey<Block> SOURCES = tag("heat_sources");
    private static final TagKey<Block> CONDUCTORS = tag("heat_conductors");
    private static final TagKey<Block> TRAY = tag("tray_heat_sources");
    private static final ResourceLocation STEAM = ResourceLocation.parse("farmersdelight:steam");

    private static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("farmersdelight", path));
    }

    static boolean needsTray(net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(TRAY);
    }

    static boolean isHeated(Level level, BlockPos pos) {
        var below = level.getBlockState(pos.below());
        if (below.is(CONDUCTORS) && !below.is(SOURCES)) below = level.getBlockState(pos.below(2));
        return below.is(SOURCES) && (!below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT));
    }

    static void steam(Level level, BlockPos pos, double y, double spread) {
        var steam = BuiltInRegistries.PARTICLE_TYPE.get(STEAM);
        var random = level.random;
        level.addParticle(steam instanceof SimpleParticleType simple ? simple : ParticleTypes.CLOUD,
                pos.getX() + 0.5 + (random.nextDouble() - 0.5) * spread, pos.getY() + y,
                pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * spread, 0, random.nextBoolean() ? 0.015 : 0.005, 0);
    }
}
