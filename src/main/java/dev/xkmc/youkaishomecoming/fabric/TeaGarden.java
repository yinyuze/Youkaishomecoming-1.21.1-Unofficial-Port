package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.sounds.SoundEvents;

import java.util.List;
import java.util.Map;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class TeaGarden {
    public static final Block TEA = block("tea", new TeaCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT).noOcclusion()));
    public static final Block WILD_TEA = block("wild_tea", new Wild(BlockBehaviour.Properties.ofFullCopy(Blocks.DANDELION)));
    static final Item SEEDS = item("tea_seeds", new ItemNameBlockItem(TEA, new Item.Properties()));
    static final Item LEAVES = item("tea_leaves", new Item(new Item.Properties()));
    public static final Item CAMELLIA = item("camellia", new Camellia());

    static void register(List<Item> crops) {
        var wild = item("wild_tea", new BlockItem(WILD_TEA, new Item.Properties()));
        var compost = CompostingChanceRegistry.INSTANCE;
        compost.add(SEEDS, 0.3F);
        compost.add(LEAVES, 0.5F);
        compost.add(wild, 0.65F);
        crops.addAll(List.of(SEEDS, LEAVES, wild, bag("tea_leaf")));
        for (String type : List.of("green", "white", "black", "oolong")) {
            crops.add(item(type + "_tea_leaves", new Item(new Item.Properties())));
            crops.add(bag(type + "_tea"));
        }
        crops.add(item("matcha", new Item(new Item.Properties())));
    }

    public static boolean wearsCamellia(net.minecraft.world.entity.LivingEntity living) {
        return HeadEquipment.wears(living, CAMELLIA);
    }

    private static Item bag(String type) {
        String path = type + "_bag";
        return item(path, new BlockItem(block(path, new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BROWN_WOOL))),
                new Item.Properties()));
    }

    private static Block block(String path, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, id(path), block);
    }

    private static Item item(String path, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, id(path), item);
    }

    private static final class Camellia extends ArmorItem {
        Camellia() {
            super(Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, id("camellia"),
                    new ArmorMaterial(Map.of(Type.HELMET, 0), 0, SoundEvents.ARMOR_EQUIP_GENERIC,
                            () -> Ingredient.EMPTY, List.of(), 0, 0)), Type.HELMET, new Item.Properties());
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("youkaishomecoming.tooltip.camellia").withStyle(ChatFormatting.GRAY));
        }
    }

    private static final class Wild extends BushBlock {
        private static final MapCodec<Wild> CODEC = simpleCodec(Wild::new);

        Wild(Properties properties) { super(properties); }

        @Override
        protected MapCodec<? extends BushBlock> codec() { return CODEC; }
    }
}
