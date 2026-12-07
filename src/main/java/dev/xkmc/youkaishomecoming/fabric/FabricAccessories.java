package dev.xkmc.youkaishomecoming.fabric;

import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.slot.SlotReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class FabricAccessories implements Accessory {
    private FabricAccessories() {}

    static void register() {
        var bridge = new FabricAccessories();
        AccessoriesAPI.registerAccessory(CharacterContent.RUMIA_HAIRBAND, bridge);
        AccessoriesAPI.registerAccessory(CharacterContent.CIRNO_HAIRBAND, bridge);
        AccessoriesAPI.registerAccessory(CharacterContent.KOISHI_HAT, bridge);
        AccessoriesAPI.registerAccessory(FrogHats.SUWAKO, bridge);
    }

    static int equipped(LivingEntity entity, Item item, String slot) {
        var capability = AccessoriesCapability.get(entity);
        if (capability == null) return 0;
        return capability.getEquipped(item).stream().anyMatch(entry -> entry.reference().slotName().equals(slot)) ? 1 : 0;
    }

    @Override public void tick(ItemStack stack, SlotReference slot) {
        if (!HomecomingConfig.accessoriesSupportEnabled() || !slot.slotName().equals("hat")
                || !(slot.entity() instanceof Player player) || player.level().isClientSide) return;
        HeadEquipment.refreshHatEffect(stack, player);
    }
}
