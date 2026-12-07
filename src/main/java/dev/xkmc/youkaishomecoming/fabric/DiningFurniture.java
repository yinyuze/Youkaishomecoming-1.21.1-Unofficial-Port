package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class DiningFurniture {
    public static final EntityType<Seat> SEAT = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("dining_chair"),
            EntityType.Builder.of(Seat::new, MobCategory.MISC).sized(0.25F, 0.5F).clientTrackingRange(8)
                    .noSave().build(id("dining_chair").toString()));
    private static final VoxelShape TABLE_SHAPE = Shapes.or(Block.box(0, 14, 0, 16, 16, 16),
            Block.box(5, 13, 5, 11, 14, 11), Block.box(7, 4, 7, 9, 13, 9),
            Block.box(6, 2, 6, 10, 4, 10), Block.box(4, 0, 4, 12, 2, 12));
    private static final VoxelShape SEAT_SHAPE = Block.box(1, 0, 1, 15, 10, 15);
    private static final List<String> WOODS = List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak",
            "mangrove", "cherry", "bamboo", "crimson", "warped");

    private DiningFurniture() {}

    static void register(List<Item> utensils) {
        for (var wood : WOODS) {
            var plank = BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(wood + "_planks"));
            add(utensils, wood + "_dining_table", new Block(Block.Properties.ofFullCopy(plank).noOcclusion()) {
                @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
                    return TABLE_SHAPE;
                }
            });
            add(utensils, wood + "_dining_chair", new Chair(Block.Properties.ofFullCopy(plank).noOcclusion()));
        }
    }

    private static void add(List<Item> items, String path, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, id(path), block);
        items.add(Registry.register(BuiltInRegistries.ITEM, id(path), new BlockItem(block, new Item.Properties())));
    }

    private static final class Chair extends Block {
        Chair(Properties properties) { super(properties); }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SEAT_SHAPE;
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player.isShiftKeyDown()) return InteractionResult.PASS;
            var seats = level.getEntitiesOfClass(Seat.class, new AABB(pos));
            if (!seats.isEmpty() && seats.getFirst().getFirstPassenger() instanceof Player) return InteractionResult.PASS;
            if (!level.isClientSide) {
                if (seats.isEmpty()) {
                    var seat = SEAT.create(level);
                    seat.setPos(Vec3.atBottomCenterOf(pos));
                    if (level.addFreshEntity(seat)) player.startRiding(seat, true);
                } else {
                    var seat = seats.getFirst();
                    seat.ejectPassengers();
                    player.startRiding(seat, true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static final class Seat extends Entity {
        public Seat(EntityType<Seat> type, Level level) {
            super(type, level);
            noPhysics = true;
        }

        @Override public void tick() {
            super.tick();
            if (!level().isClientSide && (!isVehicle() || !(level().getBlockState(blockPosition()).getBlock() instanceof Chair)))
                discard();
        }

        @Override protected boolean canAddPassenger(Entity entity) {
            return !isVehicle() && (entity instanceof Player || entity instanceof AbstractVillager
                    || entity instanceof CirnoEntity || entity instanceof RumiaEntity);
        }

        @Override public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
            return super.getDismountLocationForPassenger(passenger).add(0, 0.75, 0);
        }

        @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
        @Override protected void readAdditionalSaveData(CompoundTag tag) {}
        @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    }
}
