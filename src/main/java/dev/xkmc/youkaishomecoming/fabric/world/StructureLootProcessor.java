package dev.xkmc.youkaishomecoming.fabric.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.level.levelgen.structure.templatesystem.rule.blockentity.RuleBlockEntityModifier;

import java.util.Map;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class StructureLootProcessor extends StructureProcessor {
    private static final MapCodec<StructureLootProcessor> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.unboundedMap(BuiltInRegistries.BLOCK.byNameCodec(), RuleBlockEntityModifier.CODEC)
                    .fieldOf("map").forGetter(processor -> processor.modifiers)
    ).apply(instance, StructureLootProcessor::new));
    private static final StructureProcessorType<StructureLootProcessor> TYPE = () -> CODEC;
    private final Map<Block, RuleBlockEntityModifier> modifiers;

    private StructureLootProcessor(Map<Block, RuleBlockEntityModifier> modifiers) {
        this.modifiers = modifiers;
    }

    public static void register() {
        Registry.register(BuiltInRegistries.STRUCTURE_PROCESSOR, id("set_data"), TYPE);
    }

    @Override
    public StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pivot,
                                          StructureBlockInfo original, StructureBlockInfo placed, StructurePlaceSettings settings) {
        var modifier = modifiers.get(placed.state().getBlock());
        if (modifier == null) return placed;
        var random = RandomSource.create(Mth.getSeed(placed.pos()));
        return new StructureBlockInfo(placed.pos(), placed.state(), modifier.apply(random, placed.nbt()));
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return TYPE;
    }
}
