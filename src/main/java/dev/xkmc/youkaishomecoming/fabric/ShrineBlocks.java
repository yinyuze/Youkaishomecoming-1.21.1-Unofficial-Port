package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class ShrineBlocks {
    public static final Block DONATION_BOX = new DonationBox(Block.Properties.of().strength(2).sound(SoundType.WOOD)
            .noLootTable().pushReaction(PushReaction.BLOCK));
    public static final Block SHOJI = new ThinDoorBlock(clay().noOcclusion().pushReaction(PushReaction.DESTROY), BlockSetType.OAK);
    public static final Block TRAPDOOR = new ThinTrapdoorBlock(clay().noOcclusion(), BlockSetType.OAK);
    private static BlockEntityType<Donation> donationType;

    private ShrineBlocks() {}

    static void register(List<Item> blocks) {
        for (var plain : List.of("sikkui", "framed_sikkui", "cross_framed_sikkui", "grid_framed_sikkui", "fine_grid_framed_sikkui"))
            add(blocks, plain, new Block(clay()));
        add(blocks, "fine_grid_framed_shoji", SHOJI);
        add(blocks, "fine_grid_framed_sikkui_trap_door", TRAPDOOR);
        add(blocks, "donation_box", DONATION_BOX);
        donationType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("donation_box"),
                FabricBlockEntityTypeBuilder.create(Donation::new, DONATION_BOX).build());
    }

    private static Block.Properties clay() { return Block.Properties.ofFullCopy(Blocks.CLAY); }

    private static void add(List<Item> items, String name, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, id(name), block);
        items.add(Registry.register(BuiltInRegistries.ITEM, id(name), new BlockItem(block, new Item.Properties())));
    }

    private static final class DonationBox extends Block implements EntityBlock {
        private static final VoxelShape SHAPE = box(0, 0, 0, 16, 15, 16);
        private static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

        DonationBox(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

        @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
            var facing = context.getHorizontalDirection().getOpposite();
            return context.getLevel().getBlockState(context.getClickedPos().relative(facing.getOpposite())).canBeReplaced(context)
                    ? defaultBlockState().setValue(FACING, facing) : null;
        }

        @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                                          @Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
            var other = state.getValue(FACING).getOpposite();
            level.setBlock(pos.relative(other), state.setValue(FACING, other), UPDATE_ALL);
        }

        @Override protected BlockState updateShape(BlockState state, Direction facing, BlockState neighbor, LevelAccessor level,
                                                   BlockPos pos, BlockPos neighborPos) {
            return facing == state.getValue(FACING).getOpposite()
                    && (!neighbor.is(this) || neighbor.getValue(FACING) != facing)
                    ? Blocks.AIR.defaultBlockState() : super.updateShape(state, facing, neighbor, level, pos, neighborPos);
        }

        @Override protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override protected BlockState mirror(BlockState state, Mirror mirror) {
            return rotate(state, mirror.getRotation(state.getValue(FACING)));
        }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Donation(pos, state); }

        @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                            Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND || !accepts(stack)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof Donation donation) {
                var single = stack.copyWithCount(1);
                if (donation.take(player, single)) stack.shrink(1);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (!level.isClientSide && entity instanceof ItemEntity item && item.getOwner() instanceof Player player
                    && level.getBlockEntity(pos) instanceof Donation donation && donation.take(player, item.getItem())
                    && item.getItem().isEmpty()) item.discard();
        }
    }

    private static boolean accepts(ItemStack stack) {
        return donationValue(stack) != 0;
    }

    private static int donationValue(ItemStack stack) {
        if (stack.is(Items.EMERALD) || stack.is(Items.GOLD_INGOT)) return 5;
        if (stack.is(Items.GOLD_NUGGET)) return 1;
        return stack.is(Items.GOLD_BLOCK) ? 81 : 0;
    }

    private static final class Donation extends BlockEntity {
        private CompoundTag donations = new CompoundTag();

        Donation(BlockPos pos, BlockState state) { super(donationType, pos, state); }

        boolean take(Player player, ItemStack stack) {
            if (!(level instanceof ServerLevel server)) return false;
            int value = donationValue(stack);
            if (value == 0 || stack.isEmpty()) return false;
            var pos = getBlockPos();
            var other = pos.relative(getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite());
            if (other.compareTo(pos) < 0 && level.getBlockEntity(other) instanceof Donation donation) {
                return donation.take(player, stack);
            }
            int used = 0;
            if (HomecomingConfig.reputationEnabled() && isInShrine(server, pos)) {
                int remaining = CharacterReputation.MAX - CharacterReputation.score(player, CharacterContent.REIMU);
                if (remaining > 0) {
                    used = Math.min(stack.getCount(), Math.ceilDiv(remaining, value));
                    CharacterReputation.gain(player, CharacterContent.REIMU, used * value, CharacterReputation.MAX);
                }
            }
            if (value == 5 && HomecomingConfig.reimuSummonMoney()) {
                used = Math.max(used, 1);
                var key = player.getStringUUID();
                int progress = donations.getInt(key) + 1;
                if (progress >= HomecomingConfig.reimuSummonCost() && trySummon(server, player)) donations.remove(key);
                else donations.putInt(key, Math.min(progress, HomecomingConfig.reimuSummonCost()));
                setChanged();
            }
            stack.shrink(used);
            return used > 0;
        }

        private static boolean isInShrine(ServerLevel server, BlockPos pos) {
            var shrine = server.registryAccess().registryOrThrow(Registries.STRUCTURE)
                    .get(ResourceKey.create(Registries.STRUCTURE, id("hakurei_shrine")));
            return shrine != null && server.structureManager().getStructureWithPieceAt(pos, shrine).isValid();
        }

        private boolean trySummon(ServerLevel server, Player player) {
            var destination = Vec3.atBottomCenterOf(getBlockPos().above());
            var nearby = server.getEntitiesOfClass(ReimuEntity.class, player.getBoundingBox().inflate(32),
                    ReimuEntity::isAlive);
            if (!nearby.isEmpty()) {
                nearby.forEach(reimu -> reimu.moveTo(destination));
                return true;
            }
            var reimu = CharacterContent.REIMU.create(server);
            if (reimu == null) return false;
            reimu.moveTo(destination);
            return server.noCollision(reimu) && server.addFreshEntity(reimu);
        }

        @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("Donations", donations.copy());
        }

        @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            donations = tag.getCompound("Donations").copy();
        }
    }
}
