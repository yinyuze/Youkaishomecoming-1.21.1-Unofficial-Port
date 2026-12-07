package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.network.chat.Component;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Map;

import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.constantEffect;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.noConsumption;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.showDetails;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.source;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.text;

public final class CirnoHairbandItem extends ArmorItem {
    CirnoHairbandItem(Properties properties) {
        super(Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, YoukaisHomecoming.id("cirno_hairband"),
                        new ArmorMaterial(Map.of(Type.HELMET, 1), 10, SoundEvents.ARMOR_EQUIP_LEATHER,
                                () -> Ingredient.of(ItemTags.WOOL), List.of(), 0, 0)),
                Type.HELMET, properties.durability(660));
    }

    @Override public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean selected) {
        if (!level.isClientSide && slotId == 39 && entity instanceof Player player) refreshEffect(player);
    }

    static void refreshEffect(Player player) {
        var effect = player.getEffect(DanmakuGraze.FAIRY);
        if (effect == null || effect.getDuration() < 20)
            player.addEffect(new MobEffectInstance(DanmakuGraze.FAIRY, 40, 0, true, true), player);
    }

    static boolean isWornBy(Entity entity) {
        return entity instanceof LivingEntity living && HeadEquipment.wears(living, CharacterContent.CIRNO_HAIRBAND);
    }

    static boolean supports(LivingEntity entity, DyeColor color) {
        return color == DyeColor.LIGHT_BLUE && isWornBy(entity);
    }

    static void chill(LivingEntity target, Entity source, int limit) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2), source);
        if (target.canFreeze()) target.setTicksFrozen(Math.max(target.getTicksFrozen(), Math.min(limit, target.getTicksFrozen() + 120)));
    }
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!showDetails(tooltip)) return;
        tooltip.add(source(text("item.obtain_cirno_hairband")));
        tooltip.add(text("item.usage"));
        tooltip.add(text("item.usage_cirno_hairband"));
        tooltip.add(constantEffect(DanmakuGraze.FAIRY));
        tooltip.add(noConsumption(DyeColor.LIGHT_BLUE));
    }
}
