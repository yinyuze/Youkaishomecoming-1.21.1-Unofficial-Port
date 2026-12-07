package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

abstract class CharacterSpellItem extends Item {
    private final @Nullable Supplier<Item> ammo;
    private final boolean requiresTarget;
    private final List<ActiveCast> casts = new ArrayList<>();

    CharacterSpellItem(Properties properties, @Nullable Supplier<Item> ammo, boolean requiresTarget) {
        super(properties);
        this.ammo = ammo;
        this.requiresTarget = requiresTarget;
    }

    CharacterSpellItem(Properties properties, boolean requiresTarget) {
        this(properties, null, requiresTarget);
    }

    final void registerTickHandler() {
        ServerTickEvents.END_SERVER_TICK.register(server -> casts.removeIf(active -> active.cast().tick()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> casts.clear());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ItemStack ammo = ammunition(stack).getDefaultInstance();
        tooltip.add(Component.translatable("youkaishomecoming.tooltip.spell_cost",
                ammoCost(stack, true), ammo.getHoverName()));
        if (requiresTarget) tooltip.add(Component.translatable("youkaishomecoming.tooltip.spell_target"));
    }

    @Override
    public final InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (this instanceof CustomDanmakuSpellItem) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.fail(stack);
            if (player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        }
        if (player.getCooldowns().isOnCooldown(this) || DanmakuBattle.isProtected(player)) {
            return InteractionResultHolder.fail(stack);
        }
        LivingEntity target = SpellTargetLock.current(player);
        if (requiresTarget && target == null) return InteractionResultHolder.fail(stack);
        if (level instanceof ServerLevel serverLevel) {
            if (!validForCasting(stack)) return InteractionResultHolder.fail(stack);
            if (!player.getAbilities().instabuild) {
                int cost = ammoCost(stack, false);
                Item ammunition = ammunition(stack);
                var inventory = player.getInventory();
                if (inventory.countItem(ammunition) < cost) return InteractionResultHolder.fail(stack);
                for (int slot = 0; slot < inventory.getContainerSize() && cost > 0; slot++) {
                    var found = inventory.getItem(slot);
                    if (!found.is(ammunition)) continue;
                    int used = Math.min(found.getCount(), cost);
                    found.shrink(used);
                    cost -= used;
                }
            }
            casts.add(new ActiveCast(player, createCast(serverLevel, player, target, stack)));
            player.getCooldowns().addCooldown(this, cooldown(stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    protected Item ammunition(ItemStack stack) {
        return Objects.requireNonNull(ammo).get();
    }

    protected int ammoCost(ItemStack stack, boolean clientSide) {
        return 1;
    }

    protected boolean validForCasting(ItemStack stack) {
        return true;
    }

    protected int cooldown(ItemStack stack) {
        return HomecomingConfig.spellCooldown();
    }

    protected abstract Cast createCast(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, ItemStack stack);

    final @Nullable Cast createMaidCast(ServerLevel level, LivingEntity maid, LivingEntity target, ItemStack stack) {
        return validForCasting(stack) ? createCast(level, maid, target, stack) : null;
    }

    protected static Vec3 center(LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
    }

    protected static boolean available(ServerLevel level, LivingEntity entity) {
        return entity.isAlive() && !entity.isRemoved() && entity.level() == level;
    }

    protected static Vec3 aim(LivingEntity owner, @Nullable Entity target) {
        if (target instanceof LivingEntity living) {
            Vec3 direction = center(living).subtract(center(owner)).normalize();
            if (direction.lengthSqr() > 1.0E-6) return direction;
        }
        return owner.getViewVector(1);
    }

    static void stopCasts(Player player) {
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof CharacterSpellItem spell) spell.casts.removeIf(active -> active.owner() == player);
        }
    }

    static void clearProjectiles(Player player) {
        var area = player.getBoundingBox().inflate(128);
        player.level().getEntitiesOfClass(DanmakuBullet.class, area,
                bullet -> bullet.getOwner() == player).forEach(DanmakuPoof::erase);
        player.level().getEntitiesOfClass(DanmakuLaser.class, area,
                laser -> laser.getOwner() == player).forEach(DanmakuPoof::erase);
    }

    private record ActiveCast(Player owner, Cast cast) {
    }

    protected interface Cast {
        boolean tick();
    }
}
