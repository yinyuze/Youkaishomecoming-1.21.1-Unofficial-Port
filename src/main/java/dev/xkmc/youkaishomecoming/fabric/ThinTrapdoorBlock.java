package dev.xkmc.youkaishomecoming.fabric;


import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ThinTrapdoorBlock extends TrapDoorBlock {

	protected static final int TH = 1;
	protected static final VoxelShape EAST_OPEN_AABB = Block.box(0, 0, 0, TH, 16, 16);
	protected static final VoxelShape WEST_OPEN_AABB = Block.box(16 - TH, 0, 0, 16, 16, 16);
	protected static final VoxelShape SOUTH_OPEN_AABB = Block.box(0, 0, 0, 16, 16, TH);
	protected static final VoxelShape NORTH_OPEN_AABB = Block.box(0, 0, 16 - TH, 16, 16, 16);
	protected static final VoxelShape BOTTOM_AABB = Block.box(0, 0, 0, 16, TH, 16);
	protected static final VoxelShape TOP_AABB = Block.box(0, 16 - TH, 0, 16, 16, 16);


	public ThinTrapdoorBlock(Properties pProperties, BlockSetType pType) {
		super(pType, pProperties);
	}

	@Override
	public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
		if (!pState.getValue(OPEN)) {
			return pState.getValue(HALF) == Half.TOP ? TOP_AABB : BOTTOM_AABB;
		} else {
			return switch (pState.getValue(FACING)) {
				case SOUTH -> SOUTH_OPEN_AABB;
				case WEST -> WEST_OPEN_AABB;
				case EAST -> EAST_OPEN_AABB;
				default -> NORTH_OPEN_AABB;
			};
		}
	}
}
