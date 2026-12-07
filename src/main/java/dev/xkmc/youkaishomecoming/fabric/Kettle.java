package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class Kettle {
    public static final Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, id("kettle"),
            new KettleBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA).sound(SoundType.METAL).noOcclusion()));
    public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, id("kettle"), new KettleItem());
    public static final BlockEntityType<KettleEntity> ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id("kettle"), BlockEntityType.Builder.of(KettleEntity::new, BLOCK).build(null));
    static final RecipeType<KettleRecipe> RECIPE = Registry.register(BuiltInRegistries.RECIPE_TYPE, id("kettle"),
            new RecipeType<>() {});

    static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("kettle"), KettleRecipe.SERIALIZER);
        FluidStorage.SIDED.registerForBlockEntity((kettle, side) -> kettle.tank(), ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((kettle, side) -> InventoryStorage.of(kettle.inventory(), null), ENTITY);
        AttackBlockCallback.EVENT.register((player, level, hand, pos, face) -> {
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !player.getMainHandItem().isEmpty()
                    || !(level.getBlockEntity(pos) instanceof KettleEntity kettle) || !kettle.hasContents()) return InteractionResult.PASS;
            if (!level.isClientSide) {
                var packed = kettle.pack();
                kettle.inventory().clearContent();
                level.removeBlock(pos, false);
                player.setItemInHand(hand, packed);
            }
            return InteractionResult.SUCCESS;
        });
    }

    private static final class KettleItem extends BlockItem {
        KettleItem() { super(BLOCK, new Item.Properties().stacksTo(1)); }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            KettleEntity.packedDrink(stack, context.registries())
                    .ifPresent(drink -> tooltip.add(drink.getDescription()));
            tooltip.add(Component.translatable("youkaishomecoming.tooltip.kettle").withStyle(ChatFormatting.GRAY));
        }
    }
}
