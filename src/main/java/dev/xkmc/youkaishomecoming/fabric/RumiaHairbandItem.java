package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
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

public final class RumiaHairbandItem extends ArmorItem {
    private static final Map<TagKey<EntityType<?>>, Item> HEAD_DROPS = Map.of(
            headTag("creeper_head"), Items.CREEPER_HEAD,
            headTag("piglin_head"), Items.PIGLIN_HEAD,
            headTag("skeleton_skull"), Items.SKELETON_SKULL,
            headTag("wither_skull"), Items.WITHER_SKELETON_SKULL,
            headTag("zombie_head"), Items.ZOMBIE_HEAD);

    RumiaHairbandItem(Properties properties) {
        super(Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, id("rumia_hairband"),
                        new ArmorMaterial(Map.of(Type.HELMET, 1), 10, SoundEvents.ARMOR_EQUIP_LEATHER,
                                () -> Ingredient.of(ItemTags.WOOL), List.of(), 0, 0)),
                Type.HELMET, properties.durability(660));
    }

    @Override public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return super.getDefaultAttributeModifiers().withModifierAdded(Attributes.ATTACK_DAMAGE,
                new AttributeModifier(id("rumia_hairband"), 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                EquipmentSlotGroup.HEAD);
    }

    @Override public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean selected) {
        if (!level.isClientSide && slotId == 39 && entity instanceof Player player) refreshEffect(player);
    }

    static void refreshEffect(Player player) {
        if (CoffeeEffects.isSober(player)) return;
        var effect = player.getEffect(FleshFoods.YOUKAIFYING);
        if (effect == null || effect.getDuration() < 20)
            player.addEffect(new MobEffectInstance(FleshFoods.YOUKAIFYING, 40, 0, true, true), player);
    }

    static boolean isWornBy(LivingEntity entity) {
        return HeadEquipment.wears(entity, CharacterContent.RUMIA_HAIRBAND);
    }

    static boolean supports(LivingEntity entity, DyeColor color) {
        return color == DyeColor.BLACK && isWornBy(entity);
    }

    private static TagKey<EntityType<?>> headTag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, id("drops_" + name));
    }

    static void dropHead(LivingEntity target) {
        HEAD_DROPS.forEach((tag, item) -> {
            if (target.getType().is(tag)) target.spawnAtLocation(item);
        });
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!showDetails(tooltip)) return;
        tooltip.add(source(text("item.obtain_rumia_hairband")));
        tooltip.add(text("item.usage"));
        tooltip.add(text("item.usage_rumia_hairband"));
        tooltip.add(constantEffect(FleshFoods.YOUKAIFYING));
        tooltip.add(noConsumption(DyeColor.BLACK));
    }
}
