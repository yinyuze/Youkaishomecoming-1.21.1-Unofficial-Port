package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.Level;

import java.util.List;

public final class LaserItem extends Item {
    private final boolean pencil;
    private final DyeColor color;

    private LaserItem(boolean pencil, DyeColor color) {
        super(new Properties().rarity(Rarity.RARE));
        this.pencil = pencil;
        this.color = color;
    }

    static void registerAll() {
        for (boolean pencil : new boolean[]{false, true}) {
            for (DyeColor color : DyeColor.values()) {
                Registry.register(BuiltInRegistries.ITEM, YoukaisHomecoming.id(itemPath(pencil, color)),
                        new LaserItem(pencil, color));
            }
        }
    }

    static void addToTab(CreativeModeTab.Output output) {
        for (boolean pencil : new boolean[]{false, true}) {
            for (DyeColor color : DyeColor.values()) {
                output.accept(get(pencil, color));
            }
        }
    }

    static Item get(boolean pencil, DyeColor color) {
        return BuiltInRegistries.ITEM.get(YoukaisHomecoming.id(itemPath(pencil, color)));
    }

    private static String itemPath(boolean pencil, DyeColor color) {
        return color.getName() + (pencil ? "_pencil" : "_laser");
    }

    public int colorLayer(int layer) {
        return layer == 0 ? 0xff000000 | color.getFireworkColor() : -1;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("youkaishomecoming.tooltip.danmaku_damage", 4));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this) || DanmakuBattle.isProtected(player)) {
            return InteractionResultHolder.fail(stack);
        }
        if (level instanceof ServerLevel server) {
            // The beam is centered half an entity height above its base in the NeoForge renderer.
            if (!DanmakuLaser.shoot(server, player, player.getEyePosition().add(0, 0.1, 0), player.getViewVector(1), pencil, color)) {
                return InteractionResultHolder.fail(stack);
            }
            player.awardStat(Stats.ITEM_USED.get(this));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW,
                    SoundSource.PLAYERS, 0.5F, 0.4F / (level.random.nextFloat() * 0.4F + 0.8F));
            boolean free = ReimuHairbandItem.supports(player, color)
                    || RumiaHairbandItem.supports(player, color) || CirnoHairbandItem.supports(player, color)
                    || KoishiHatItem.supports(player, color) || FrogHats.supports(player, color);
            int cooldown = pencil ? HomecomingConfig.bulletCooldown() : HomecomingConfig.laserCooldown();
            player.getCooldowns().addCooldown(this, free ? cooldown / 2 : cooldown);
            if (!free && !player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
