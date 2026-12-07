package dev.xkmc.youkaishomecoming.fabric;

import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.Trinket;
import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class FabricTrinkets implements Trinket {
    private FabricTrinkets() {}

    static void register() {
        var bridge = new FabricTrinkets();
        TrinketsApi.registerTrinket(CharacterContent.RUMIA_HAIRBAND, bridge);
        TrinketsApi.registerTrinket(CharacterContent.CIRNO_HAIRBAND, bridge);
        TrinketsApi.registerTrinket(CharacterContent.KOISHI_HAT, bridge);
        TrinketsApi.registerTrinket(FrogHats.SUWAKO, bridge);
    }

    static int equipped(LivingEntity entity, Item item, EquipmentSlot equipmentSlot, String slot) {
        String group = equipmentSlot == EquipmentSlot.HEAD ? "head" : "chest";
        var component = TrinketsApi.getTrinketComponent(entity).orElse(null);
        if (component == null) return 0;
        var slots = component.getInventory().get(group);
        if (slots == null) return 0;
        var inventory = slots.get(slot);
        if (inventory == null) return 0;
        for (int index = 0; index < inventory.getContainerSize(); index++) {
            if (inventory.getItem(index).is(item)) return 1;
        }
        return 0;
    }

    @Override
    public void tick(ItemStack stack, SlotReference reference, LivingEntity entity) {
        if (!HomecomingConfig.accessoriesSupportEnabled() || !(entity instanceof Player player)
                || player.level().isClientSide) return;
        var slot = reference.inventory().getSlotType();
        if (slot.getGroup().equals("head") && slot.getName().equals("hat")) {
            HeadEquipment.refreshHatEffect(stack, player);
        }
    }
}
