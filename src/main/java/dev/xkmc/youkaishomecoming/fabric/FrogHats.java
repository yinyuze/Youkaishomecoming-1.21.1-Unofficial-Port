package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.constantEffect;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.noConsumption;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.showDetails;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.source;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.text;
import static dev.xkmc.youkaishomecoming.fabric.ItemDescriptions.transformationText;

public final class FrogHats {
    private static final PlayerActionTrigger DRESSED_FROG = PlayerActionTrigger.register("suwako_wear");
    public static final Item STRAW = Registry.register(BuiltInRegistries.ITEM, id("straw_hat"), new Hat(false));
    public static final Item SUWAKO = Registry.register(BuiltInRegistries.ITEM, id("suwako_hat"), new Hat(true));
    private static final AttachmentType<Boolean> HAT = AttachmentRegistry.<Boolean>builder().persistent(Codec.BOOL)
            .syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()).buildAndRegister(id("frog_has_straw_hat"));
    private static final AttachmentType<Set<ResourceLocation>> EATEN = AttachmentRegistry.<Set<ResourceLocation>>builder()
            .persistent(ResourceLocation.CODEC.listOf().xmap(Set::copyOf, List::copyOf)).buildAndRegister(id("frog_eaten_raiders"));

    private FrogHats() {}

    static void register() {
        UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            if (!(target instanceof Frog frog) || !player.getItemInHand(hand).is(STRAW)) return InteractionResult.PASS;
            if (hasHat(frog)) return InteractionResult.FAIL;
            if (player instanceof ServerPlayer server) {
                frog.setAttached(HAT, true);
                var advancement = server.server.getAdvancements().get(id("suwako_wear"));
                if (advancement != null) server.getAdvancements().award(advancement, "suwako_wear");
                DRESSED_FROG.award(server);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        });
    }

    public static boolean hasHat(Frog frog) { return frog.getAttachedOrElse(HAT, false); }

    public static boolean canEat(Frog frog, Entity victim) { return hasHat(frog) && victim.getType().is(EntityTypeTags.RAIDERS); }

    public static void onEat(Frog frog, Entity victim) {
        if (!canEat(frog, victim)) return;
        int sight = HomecomingConfig.frogWitnessSight();
        int nearby = HomecomingConfig.frogWitnessNear();
        var witnesses = frog.level().getEntitiesOfClass(Villager.class, frog.getBoundingBox().inflate(Math.max(sight, nearby)),
                villager -> villager.isAlive() && (villager.distanceToSqr(frog) < nearby * nearby
                        || villager.distanceToSqr(frog) < sight * sight && (villager.hasLineOfSight(frog) || villager.hasLineOfSight(victim))));
        if (witnesses.isEmpty()) return;
        var eaten = new HashSet<>(frog.getAttachedOrElse(EATEN, Set.of()));
        if (!eaten.add(BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()))) return;
        if (eaten.size() < HomecomingConfig.frogEatCountForHat()) {
            frog.setAttached(EATEN, Set.copyOf(eaten));
            return;
        }
        frog.removeAttached(EATEN);
        frog.removeAttached(HAT);
        frog.spawnAtLocation(SUWAKO);
    }

    static void refreshBlessing(Player player) {
        var effect = player.getEffect(AlcoholDrinks.NATIVE_BLESSING);
        if (effect == null || effect.getDuration() < 20)
            player.addEffect(new MobEffectInstance(AlcoholDrinks.NATIVE_BLESSING, 40, 0, true, true), player);
    }

    static boolean wearsSuwako(LivingEntity entity) { return HeadEquipment.wears(entity, SUWAKO); }

    public static float modifyMagicDamage(DamageSource source, float damage) {
        return DanmakuDamage.isMagic(source) && source.getEntity() instanceof LivingEntity owner
                && owner.getItemBySlot(EquipmentSlot.HEAD).is(SUWAKO) ? damage * 1.25F : damage;
    }

    static boolean supports(Player player, DyeColor color) {
        return (color == DyeColor.CYAN || color == DyeColor.LIME) && wearsSuwako(player);
    }

    public static final class Hat extends ArmorItem {
        private final boolean suwako;

        private Hat(boolean suwako) {
            super(Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, id(suwako ? "suwako_hat" : "straw_hat"),
                    new ArmorMaterial(Map.of(Type.HELMET, suwako ? 3 : 1), suwako ? 10 : 1, SoundEvents.ARMOR_EQUIP_LEATHER,
                            () -> Ingredient.of(ItemTags.WOOL), List.of(), suwako ? 3 : 0, 0)), Type.HELMET,
                    new Properties().rarity(suwako ? Rarity.EPIC : Rarity.COMMON).durability(suwako ? 660 : 110));
            this.suwako = suwako;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            if (!showDetails(tooltip)) return;
            if (suwako) {
                tooltip.add(source(text("item.obtain_suwako_hat", HomecomingConfig.equipmentTooltipRules().frogRaiders())));
                tooltip.add(text("item.usage"));
                tooltip.add(constantEffect(AlcoholDrinks.NATIVE_BLESSING));
                tooltip.add(noConsumption(DyeColor.CYAN, DyeColor.LIME));
            } else {
                tooltip.add(text("item.usage").append(transformationText("item.usage_straw_hat")));
            }
        }

        @Override public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean selected) {
            if (suwako && !level.isClientSide && slotId == 39 && entity instanceof Player player) refreshBlessing(player);
        }
    }
}
