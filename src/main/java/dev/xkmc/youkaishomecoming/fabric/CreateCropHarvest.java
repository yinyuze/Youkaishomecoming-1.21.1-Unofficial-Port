package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.function.Consumer;

public final class CreateCropHarvest {
    private CreateCropHarvest() {}

    public static boolean tryHarvest(Level level, BlockPos pos, Consumer<ItemStack> collect) {
        var state = level.getBlockState(pos);
        if (state.getBlock() instanceof TeaCropBlock tea) {
            BlockPos root = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
            tea.harvest(level, root, collect);
        } else if (state.getBlock() instanceof GrapeCropBlock grape) {
            BlockPos root = state.getValue(DoubleRopeCropBlock.ROOT) ? pos : pos.below();
            var lower = level.getBlockState(root);
            if (lower.is(grape) && grape.isMaxAge(lower)) {
                grape.harvest(lower, level, root, collect);
            }
        } else if (state.getBlock() instanceof BaseCropVineBlock vine) {
            if (state.getValue(vine.getAgeProperty()) == vine.getMaxAge()) {
                vine.harvest(state, level, pos, collect);
            }
        } else if (state.getBlock() instanceof VineFruitBlock fruit) {
            if (state.getValue(fruit.getAgeProperty()) == fruit.getMaxAge()) {
                fruit.harvest(state, level, pos, collect);
            }
        } else {
            return false;
        }
        return true;
    }
}


