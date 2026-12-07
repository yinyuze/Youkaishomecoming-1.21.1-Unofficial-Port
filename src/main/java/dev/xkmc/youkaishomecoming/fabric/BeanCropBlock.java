package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class BeanCropBlock extends CropBlock {
    private static final TagKey<Block> REDBEAN_SOIL =
            TagKey.create(Registries.BLOCK, YoukaisHomecoming.id("farmland_redbean"));
    private static final VoxelShape SHORT = Block.box(0, 0, 0, 16, 6, 16);
    private static final VoxelShape MEDIUM = Block.box(0, 0, 0, 16, 8, 16);
    private static final VoxelShape TALL = Block.box(0, 0, 0, 16, 12, 16);
    private static final VoxelShape FULL = Block.box(0, 0, 0, 16, 16, 16);
    private static final VoxelShape[] SHAPES = {SHORT, MEDIUM, TALL, TALL, TALL, TALL, TALL, FULL};
    private final boolean redbean;

    BeanCropBlock(Properties properties, boolean redbean) {
        super(properties);
        this.redbean = redbean;
    }

    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        return redbean ? ground.is(REDBEAN_SOIL) : super.mayPlaceOn(ground, level, pos);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return asItem();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[getAge(state)];
    }
}
