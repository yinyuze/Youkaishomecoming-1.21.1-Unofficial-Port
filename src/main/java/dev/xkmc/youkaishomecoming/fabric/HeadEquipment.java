package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class HeadEquipment {
    private static final boolean ACCESSORIES = FabricLoader.getInstance().isModLoaded("accessories");

    private static final boolean TRINKETS = FabricLoader.getInstance().isModLoaded("trinkets");

    private HeadEquipment() {}

    static boolean wears(LivingEntity entity, Item item) {
        return count(entity, item) > 0;
    }

    static int count(LivingEntity entity, Item item) {
        return count(entity, item, EquipmentSlot.HEAD, "hat");
    }

    static boolean wears(LivingEntity entity, Item item, EquipmentSlot equipmentSlot, String accessorySlot) {
        return count(entity, item, equipmentSlot, accessorySlot) > 0;
    }

    private static int count(LivingEntity entity, Item item, EquipmentSlot equipmentSlot, String accessorySlot) {
        int armor = entity.getItemBySlot(equipmentSlot).is(item) ? 1 : 0;
        if (!HomecomingConfig.accessoriesSupportEnabled()) return armor;
        int accessories = ACCESSORIES ? FabricAccessories.equipped(entity, item, accessorySlot) : 0;
        int trinkets = TRINKETS ? FabricTrinkets.equipped(entity, item, equipmentSlot, accessorySlot) : 0;
        // Some packs expose the same equipped stack through both APIs.
        return armor + Math.max(accessories, trinkets);
    }

    static void refreshHatEffect(ItemStack stack, Player player) {
        if (stack.getItem() instanceof RumiaHairbandItem) RumiaHairbandItem.refreshEffect(player);
        if (stack.getItem() instanceof CirnoHairbandItem) CirnoHairbandItem.refreshEffect(player);
        if (stack.getItem() instanceof KoishiHatItem) KoishiHatItem.refreshEffect(player);
        if (stack.is(FrogHats.SUWAKO)) FrogHats.refreshBlessing(player);
    }

    static void register() {
        if (ACCESSORIES) FabricAccessories.register();
        if (TRINKETS) FabricTrinkets.register();
    }
}
