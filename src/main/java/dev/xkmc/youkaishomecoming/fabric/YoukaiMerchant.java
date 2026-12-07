package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;

interface YoukaiMerchant extends Merchant {
    @Override default void notifyTradeUpdated(ItemStack stack) {}
    @Override default int getVillagerXp() { return 0; }
    @Override default void overrideXp(int xp) {}
    @Override default boolean showProgressBar() { return false; }
    @Override default SoundEvent getNotifyTradeSound() { return SoundEvents.CAT_AMBIENT; }
    @Override default void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        var result = offer.getResult().getItem();
        if (getTradingPlayer() instanceof ServerPlayer player && (result instanceof DanmakuItem || result instanceof LaserItem)) {
            CharacterContent.TRADED_DANMAKU.award(player);
        }
    }
}
