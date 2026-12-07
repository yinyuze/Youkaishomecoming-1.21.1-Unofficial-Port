package dev.xkmc.youkaishomecoming.fabric.client;

import dev.emi.trinkets.api.client.TrinketRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

final class FabricTrinketsClient {
    private FabricTrinketsClient() {}

    @SuppressWarnings("unchecked")
    static void register(Item item, ArmorRenderer renderer) {
        TrinketRendererRegistry.registerRenderer(item, (stack, reference, model, pose, buffers, light, entity,
                                                        swing, swingAmount, partialTick, age, yaw, pitch) -> {
            var slot = reference.inventory().getSlotType();
            if (slot.getGroup().equals("head") && slot.getName().equals("hat")
                    && model instanceof HumanoidModel<?> humanoid) {
                renderer.render(pose, buffers, stack, entity, EquipmentSlot.HEAD, light,
                        (HumanoidModel<LivingEntity>) humanoid);
            }
        });
    }
}
