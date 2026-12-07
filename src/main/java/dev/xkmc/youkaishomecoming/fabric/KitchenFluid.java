package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.FullItemFluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

/** A bottled liquid that can be transferred in tanks and pipes without placing a liquid block. */
public final class KitchenFluid extends Fluid {
    public static final long BOTTLE = FluidConstants.BUCKET / 4;
    private final Item drink;
    private final Item container;
    private final ResourceLocation still;
    private final ResourceLocation flow;
    private final int color;

    private KitchenFluid(Item drink, Item container, ResourceLocation still, ResourceLocation flow, int color) {
        this.drink = drink;
        this.container = container;
        this.still = still;
        this.flow = flow;
        this.color = color;
    }

    static void register(String name, Item drink) {
        register(name, drink, ResourceLocation.withDefaultNamespace("block/water_still"),
                ResourceLocation.withDefaultNamespace("block/water_flow"), 0xffffffff);
    }

    static KitchenFluid register(String name, Item drink, ResourceLocation still, ResourceLocation flow, int color) {
        return register(name, drink, Items.GLASS_BOTTLE, still, flow, color);
    }

    static KitchenFluid register(String name, Item drink, Item container, ResourceLocation still, ResourceLocation flow, int color) {
        var fluid = Registry.register(BuiltInRegistries.FLUID, id(name), new KitchenFluid(drink, container, still, flow, color));
        Fluid.FLUID_STATE_REGISTRY.add(fluid.defaultFluidState());
        String translation = id(name).toLanguageKey("fluid");
        FluidVariantAttributes.register(fluid, new FluidVariantAttributeHandler() {
            @Override
            public Component getName(FluidVariant variant) {
                return Component.translatableWithFallback(translation, drink.getDescription().getString());
            }
        });
        FluidStorage.ITEM.registerForItems((stack, context) ->
                new FullItemFluidStorage(context, container, FluidVariant.of(fluid), BOTTLE), drink);
        return fluid;
    }

    public Item drink() { return drink; }
    public Item container() { return container; }
    public ResourceLocation still() { return still; }
    public ResourceLocation flow() { return flow; }
    public int color() { return color; }

    @Override public Item getBucket() { return Items.AIR; }
    @Override public int getTickDelay(LevelReader level) { return 5; }
    @Override protected float getExplosionResistance() { return 100; }
    @Override public boolean isSource(FluidState state) { return true; }
    @Override public int getAmount(FluidState state) { return 0; }
    @Override public float getOwnHeight(FluidState state) { return 0; }
    @Override public float getHeight(FluidState state, BlockGetter level, BlockPos pos) { return 0; }
    @Override protected BlockState createLegacyBlock(FluidState state) { return Blocks.AIR.defaultBlockState(); }
    @Override protected Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState state) { return Vec3.ZERO; }
    @Override public VoxelShape getShape(FluidState state, BlockGetter level, BlockPos pos) { return Shapes.empty(); }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction direction) {
        return direction == Direction.DOWN && !fluid.is(FluidTags.WATER);
    }
}
