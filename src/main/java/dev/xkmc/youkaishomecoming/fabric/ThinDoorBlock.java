package dev.xkmc.youkaishomecoming.fabric;


import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ThinDoorBlock extends DoorBlock {

	protected static final float TH = 1;
	protected static final VoxelShape SOUTH_AABB = Block.box(0, 0, 0, 16, 16, TH);
	protected static final VoxelShape NORTH_AABB = Block.box(0, 0, 16 - TH, 16, 16, 16);
	protected static final VoxelShape WEST_AABB = Block.box(16 - TH, 0, 0, 16, 16, 16);
	protected static final VoxelShape EAST_AABB = Block.box(0, 0, 0, TH, 16, 16);

	public ThinDoorBlock(Properties pProperties, BlockSetType pType) {
		super(pType, pProperties);
	}

	@Override
	public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
		Direction direction = pState.getValue(FACING);
		boolean close = !pState.getValue(OPEN);
		boolean rightHinge = pState.getValue(HINGE) == DoorHingeSide.RIGHT;
		return switch (direction) {
			default -> close ? EAST_AABB : (rightHinge ? NORTH_AABB : SOUTH_AABB);
			case SOUTH -> close ? SOUTH_AABB : (rightHinge ? EAST_AABB : WEST_AABB);
			case WEST -> close ? WEST_AABB : (rightHinge ? SOUTH_AABB : NORTH_AABB);
			case NORTH -> close ? NORTH_AABB : (rightHinge ? WEST_AABB : EAST_AABB);
		};
	}
}
