package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

final class DanmakuItem extends Item {
    private final DanmakuShape shape;
    private final DyeColor color;

    private DanmakuItem(DanmakuShape shape, DyeColor color) {
        super(new Properties().rarity(Rarity.RARE));
        this.shape = shape;
        this.color = color;
    }

    static void registerAll() {
        for (DanmakuShape shape : DanmakuShape.values()) {
            for (DyeColor color : DyeColor.values()) {
                Registry.register(BuiltInRegistries.ITEM, shape.itemId(color),
                        new DanmakuItem(shape, color));
            }
        }
    }

    static Item get(DanmakuShape shape, DyeColor color) {
        return BuiltInRegistries.ITEM.get(shape.itemId(color));
    }

    boolean shootFromMaid(ServerLevel level, LivingEntity maid, LivingEntity target, float damage) {
        Vec3 eye = maid.getEyePosition();
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(eye);
        int life = Math.max(60, (int) Math.ceil(aim.length() / 0.8) + 10);
        return DanmakuBullet.shoot(level, maid, eye, aim.normalize().scale(0.8), Vec3.ZERO,
                life, damage, shape, color, true, true);
    }

    static void addToTab(CreativeModeTab.Output output) {
        for (DanmakuShape shape : DanmakuShape.values()) {
            for (DyeColor color : DyeColor.values()) {
                output.accept(get(shape, color));
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("youkaishomecoming.tooltip.danmaku_damage", shape.damage));
        if (shape.size > 1) tooltip.add(Component.translatable("youkaishomecoming.tooltip.danmaku_bypass"));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this) || DanmakuBattle.isProtected(player)) {
            return InteractionResultHolder.fail(stack);
        }
        if (level instanceof ServerLevel server) {
            var velocity = player.getViewVector(1).scale(2);
            var eye = player.getEyePosition();
            // Limit the spawn offset by the first solid surface so point-blank walls still block the shot.
            var start = server.clip(new ClipContext(eye, eye.add(velocity),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (!DanmakuBullet.shoot(server, player,
                    start.getType() == HitResult.Type.MISS ? start.getLocation() : eye, velocity, Vec3.ZERO,
                    40, shape.damage, shape, color, false, shape.size > 1)) {
                return InteractionResultHolder.fail(stack);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW,
                    SoundSource.PLAYERS, 0.5F, 0.4F / (level.random.nextFloat() * 0.4F + 0.8F));
            player.awardStat(Stats.ITEM_USED.get(this));
            boolean free = ReimuHairbandItem.supports(player, color)
                    || RumiaHairbandItem.supports(player, color) || CirnoHairbandItem.supports(player, color)
                    || KoishiHatItem.supports(player, color) || FrogHats.supports(player, color);
            int cooldown = HomecomingConfig.bulletCooldown();
            player.getCooldowns().addCooldown(this, free ? cooldown / 2 : cooldown);
            if (!free && !player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
