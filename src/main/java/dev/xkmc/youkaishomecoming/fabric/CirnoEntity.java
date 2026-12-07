package dev.xkmc.youkaishomecoming.fabric;

import dev.xkmc.youkaishomecoming.fabric.world.ReturnToNestGoal;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiNavigation;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiStrollGoal;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiNest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class CirnoEntity extends Monster implements YoukaiMerchant {
    private final YoukaiNest nest = new YoukaiNest("cirno_nest");
    private final YoukaiNavigation movement;
    private @Nullable Player trader;
    private @Nullable MerchantOffers offers;
    private boolean hairbandTraded;
    private int frogs;
    private int craftTime;
    private int shotCooldown;
    private @Nullable CirnoSpell spell;
    private int repath;

    public CirnoEntity(EntityType<? extends CirnoEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setCanPickUpLoot(true);
        movement = new YoukaiNavigation(this, (control, path) -> {
            moveControl = control;
            navigation = path;
        });
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this, true) {
            @Override public boolean canUse() { return !movement.isFlying() && super.canUse(); }
        });
        goalSelector.addGoal(4, new TemptGoal(this, 1, Ingredient.of(CharacterContent.FROZEN_FROGS.values().stream()
                .map(Item::getDefaultInstance)), false) {
            @Override public boolean canUse() { return idle() && super.canUse(); }
            @Override public boolean canContinueToUse() { return idle() && super.canContinueToUse(); }
        });
        goalSelector.addGoal(5, new ReturnToNestGoal(this, nest, movement, this::idle));
        goalSelector.addGoal(6, new YoukaiStrollGoal(this, () -> idle() && !nest.shouldReturn(this)));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Frog.class, 10, true, false, frog -> trader == null));
        CharacterReputation.addPlayerTarget(this, targetSelector, true);
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.4).add(Attributes.FOLLOW_RANGE, 48);
    }

    private boolean idle() { return getTarget() == null && trader == null; }

    @Override public boolean canFreeze() { return false; }

    @Override public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FREEZING)
                || super.isInvulnerableTo(source);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount : Math.min(amount, getMaxHealth() / 5));
    }

    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        nest.tick(this);
        movement.tick();
        if (trader != null) {
            if (!trader.isAlive() || trader.distanceToSqr(this) > 64 || !(trader.containerMenu instanceof MerchantMenu))
                trader = null;
            else {
                movement.updateCombatFlight(null);
                getNavigation().stop();
                getLookControl().setLookAt(trader);
                return;
            }
        }
        var target = getTarget();
        if (target != null && (!target.isAlive() || distanceToSqr(target) > 48 * 48)) {
            setTarget(null);
            target = null;
        }
        movement.updateCombatFlight(target instanceof Frog ? null : target);
        setAggressive(target != null && !(target instanceof Frog));
        if (shotCooldown > 0) shotCooldown--;
        if (target == null) {
            spell = null;
            craftAtHome();
            return;
        }
        if (target instanceof Player player) DanmakuBattle.enter(player, this);
        var aim = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(getEyePosition()).normalize();
        getLookControl().setLookAt(target, 30, 30);
        boolean visible = getSensing().hasLineOfSight(target);
        if (target instanceof Frog) {
            spell = null;
            if (visible && distanceToSqr(target) <= 48 * 48 && shotCooldown == 0) {
                shoot(aim.scale(0.6), DanmakuShape.CIRCLE, 40);
                shotCooldown = 20;
            }
        } else if (distanceToSqr(target) <= 48 * 48) {
            if (spell == null) spell = new CirnoSpell(this);
            spell.tick((ServerLevel) level(), target);
        }
        if (--repath <= 0) {
            repath = 10;
            if (!visible || distanceToSqr(target) > 14 * 14) {
                getNavigation().moveTo(target, 1);
            } else getNavigation().stop();
        }
    }

    private void shoot(Vec3 velocity, DanmakuShape shape, int lifetime) {
        DanmakuBullet.shoot((ServerLevel) level(), this, getEyePosition(), velocity, Vec3.ZERO, lifetime,
                (float) getAttributeValue(Attributes.ATTACK_DAMAGE), shape, DyeColor.CYAN, true, false);
    }

    void onDanmakuHit(LivingEntity target) {
        if (target == getTarget() && !(target instanceof Frog)) CirnoHairbandItem.chill(target, this, 200);
    }

    @Override public boolean wantsToPickUp(ItemStack stack) {
        return stack.getItem() instanceof FrozenFrogItem;
    }

    @Override protected void pickUpItem(ItemEntity entity) {
        if (!wantsToPickUp(entity.getItem())) return;
        int count = Math.min(64 - frogs, entity.getItem().getCount());
        if (count <= 0) return;
        onItemPickup(entity);
        take(entity, count);
        frogs += count;
        entity.getItem().shrink(count);
        if (entity.getItem().isEmpty()) entity.discard();
    }

    private void craftAtHome() {
        if (frogs < 3 || !hasRestriction() || !isWithinRestriction()) return;
        if (++craftTime < 60) return;
        craftTime = 0;
        frogs -= 3;
        spawnAtLocation(CharacterContent.FAIRY_ICE);
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isAggressive() || CharacterReputation.state(player, getType()).hostile() || !(player.hasEffect(DanmakuGraze.YOUKAIFIED)
                || player.getItemInHand(hand).getItem() instanceof FrozenFrogItem)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && trader == null) {
            setTarget(null);
            offers = null;
            setTradingPlayer(server);
            openTradingScreen(server, getDisplayName(), 0);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public @Nullable Player getTradingPlayer() { return trader; }
    @Override public void setTradingPlayer(@Nullable Player player) { trader = player; }
    @Override public boolean isClientSide() { return level().isClientSide; }
    @Override public void overrideOffers(MerchantOffers offers) { this.offers = offers; }

    @Override public MerchantOffers getOffers() {
        if (offers != null) return offers;
        offers = new MerchantOffers();
        var wanted = wantedFrog();
        var apple = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id("candy_apple"));
        offers.add(offer(apple, 4, CharacterContent.FAIRY_CANDY.getDefaultInstance(), 64));
        offers.add(offer(wanted, 1, CharacterContent.FAIRY_ICE.getDefaultInstance(), 64));
        offers.add(offer(wanted, 1, new ItemStack(DanmakuItem.get(DanmakuShape.CIRCLE, DyeColor.CYAN), 8), 64));
        offers.add(offer(wanted, 1, new ItemStack(DanmakuItem.get(DanmakuShape.BALL, DyeColor.CYAN), 8), 64));
        offers.add(offer(wanted, 1, new ItemStack(DanmakuItem.get(DanmakuShape.MENTOS, DyeColor.CYAN), 4), 64));
        if (!hairbandTraded) offers.add(offer(wanted, 16, CharacterContent.CIRNO_HAIRBAND.getDefaultInstance(), 1));
        return offers;
    }

    private Item wantedFrog() {
        var biome = level().getBiome(blockPosition());
        long day = level().getGameTime() / 24000;
        double chance = RandomSource.create(RandomSource.create(day).nextLong()).nextDouble();
        if (biome.is(BiomeTags.SPAWNS_COLD_VARIANT_FROGS))
            return CharacterContent.FROZEN_FROGS.get(chance < 0.3 ? "temperate" : "warm");
        if (biome.is(BiomeTags.SPAWNS_WARM_VARIANT_FROGS))
            return CharacterContent.FROZEN_FROGS.get(chance < 0.3 ? "temperate" : "cold");
        return CharacterContent.FROZEN_FROGS.get(chance < 0.5 ? "warm" : "cold");
    }

    private static MerchantOffer offer(Item cost, int count, ItemStack item, int maxUses) {
        return new MerchantOffer(new ItemCost(cost, count), Optional.empty(), item, maxUses, 0, 0);
    }

    @Override public void notifyTrade(MerchantOffer offer) {
        YoukaiMerchant.super.notifyTrade(offer);
        if (offer.getResult().is(CharacterContent.CIRNO_HAIRBAND)) hairbandTraded = true;
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        nest.save(tag);
        tag.putBoolean("HairbandTraded", hairbandTraded);
        tag.putInt("Frogs", frogs);
        tag.putInt("CraftTime", craftTime);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nest.load(this, tag);
        hairbandTraded = tag.getBoolean("HairbandTraded");
        frogs = Math.clamp(tag.getInt("Frogs"), 0, 64);
        craftTime = Math.clamp(tag.getInt("CraftTime"), 0, 59);
    }
}
