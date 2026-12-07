package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Map;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.constantEffect;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.noConsumption;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.showDetails;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.source;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.text;

public final class KoishiHatItem extends ArmorItem {
    KoishiHatItem(Properties properties) {
        super(Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, id("koishi_hat"),
                        new ArmorMaterial(Map.of(Type.HELMET, 5), 10, SoundEvents.ARMOR_EQUIP_IRON,
                                () -> Ingredient.of(Items.IRON_INGOT), List.of(), 3, 0)),
                Type.HELMET, properties.durability(660));
    }

    @Override public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean selected) {
        if (!level.isClientSide && slotId == 39 && entity instanceof Player player) refreshEffect(player);
    }

    static boolean supports(Player player, DyeColor color) {
        return (color == DyeColor.RED || color == DyeColor.BLUE) && HeadEquipment.wears(player, CharacterContent.KOISHI_HAT);
    }

    static void refreshEffect(Player player) {
        if (player.getCooldowns().isOnCooldown(CharacterContent.KOISHI_HAT)) return;
        var effect = player.getEffect(UnconsciousEffect.EFFECT);
        if (effect == null || effect.getDuration() < 20)
            player.addEffect(new MobEffectInstance(UnconsciousEffect.EFFECT, 40, 0, true, true), player);
    }

    static void reveal(Player player) {
        player.removeEffect(UnconsciousEffect.EFFECT);
        var hat = CharacterContent.KOISHI_HAT;
        int cooldown = HomecomingConfig.koishiHatCooldown();
        if (cooldown > 0 && HeadEquipment.wears(player, hat) && player.getCooldowns().getCooldownPercent(hat, 0) < 0.5F)
            player.getCooldowns().addCooldown(hat, cooldown);
    }

    static boolean hideFromMaiden(Player player) {
        var hat = CharacterContent.KOISHI_HAT;
        if (!HeadEquipment.wears(player, hat) || player.getCooldowns().isOnCooldown(hat)) return false;
        reveal(player);
        player.getCooldowns().addCooldown(hat, 1200);
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100));
        player.displayClientMessage(Component.translatable("youkaishomecoming.msg.koishi_reimu").withStyle(ChatFormatting.RED), true);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!showDetails(tooltip)) return;
        tooltip.add(source(text("item.obtain_koishi_hat", HomecomingConfig.equipmentTooltipRules().koishiBlocks())));
        tooltip.add(text("item.usage"));
        tooltip.add(constantEffect(UnconsciousEffect.EFFECT));
        tooltip.add(noConsumption(DyeColor.RED, DyeColor.BLUE));
    }
}
