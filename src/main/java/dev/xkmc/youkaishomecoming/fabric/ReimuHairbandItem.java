package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.noConsumption;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.showDetails;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.source;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.text;

public final class ReimuHairbandItem extends ArmorItem {
    ReimuHairbandItem(Properties properties) {
        super(Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, YoukaisHomecoming.id("reimu_hairband"),
                        new ArmorMaterial(Map.of(Type.HELMET, 3), 10, SoundEvents.ARMOR_EQUIP_LEATHER,
                                () -> Ingredient.of(ItemTags.WOOL), List.of(), 0, 0)),
                Type.HELMET, properties.durability(660));
    }

    static boolean isWornBy(@Nullable Entity entity) {
        return entity instanceof LivingEntity living && wornCount(living) > 0;
    }

    static int wornCount(LivingEntity living) { return HeadEquipment.count(living, YoukaisHomecoming.REIMU_HAIRBAND); }

    static boolean supports(LivingEntity entity, DyeColor color) {
        return color == DyeColor.RED && isWornBy(entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!showDetails(tooltip)) return;
        tooltip.add(source(text("item.obtain_reimu_hairband")));
        tooltip.add(text("item.usage"));
        tooltip.add(text("item.usage_reimu_hairband"));
        tooltip.add(noConsumption(DyeColor.RED));
    }
}
