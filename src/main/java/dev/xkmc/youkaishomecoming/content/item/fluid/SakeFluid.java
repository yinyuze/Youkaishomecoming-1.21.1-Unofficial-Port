package dev.xkmc.youkaishomecoming.content.item.fluid;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

public class SakeFluid extends BaseFlowingFluid {
	public final IYHSake type;
	private final boolean source;

	public static SakeFluid createSource(Properties properties, IYHSake type) {
		return new SakeFluid(properties, type, true);
	}

	public static SakeFluid createFlowing(Properties properties, IYHSake type) {
		return new SakeFluid(properties, type, false);
	}

	private SakeFluid(Properties properties, IYHSake type, boolean source) {
		super(properties);
		this.type = type;
		this.source = source;
	}

	@Override
	public Fluid getSource() {
		return source ? this : super.getSource();
	}

	@Override
	public Fluid getFlowing() {
		return source ? super.getFlowing() : this;
	}

	@Override
	public Item getBucket() {
		return Items.AIR;
	}

	@Override
	protected BlockState createLegacyBlock(FluidState state) {
		return Blocks.AIR.defaultBlockState();
	}

	@Override
	public boolean isSource(FluidState state) {
		return source;
	}

	@Override
	public int getAmount(FluidState state) {
		return 0;
	}
}
