package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.Map;

import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.effectName;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.showDetails;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.text;

public final class CirnoWingsItem extends ArmorItem {
    CirnoWingsItem(Properties properties) {
        super(Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, YoukaisHomecoming.id("cirno_wings"),
                        new ArmorMaterial(Map.of(Type.CHESTPLATE, 0), 0, SoundEvents.ARMOR_EQUIP_GENERIC,
                                () -> Ingredient.EMPTY, List.of(), 0, 0)), Type.CHESTPLATE, properties.stacksTo(1));
    }

    public static boolean isWornBy(LivingEntity entity) {
        return HeadEquipment.wears(entity, CharacterContent.CIRNO_WINGS, EquipmentSlot.CHEST, "back");
    }
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (showDetails(tooltip)) tooltip.add(text("item.usage_fairy_wings", effectName(DanmakuGraze.FAIRY)));
    }

}
