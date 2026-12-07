package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.youkaishomecoming.fabric.CharacterContent;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import io.wispforest.accessories.api.slot.SlotReference;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class FabricAccessoriesClient {
    private FabricAccessoriesClient() {}

    static void register() {
        AccessoriesRendererRegistry.registerNoRenderer(CharacterContent.CIRNO_WINGS);
    }

    static void registerHeadwear(Item item, ArmorRenderer renderer) {
        AccessoriesRendererRegistry.registerRenderer(item, () -> new HeadwearRenderer(renderer));
    }

    private record HeadwearRenderer(ArmorRenderer renderer) implements AccessoryRenderer {
        @Override
        @SuppressWarnings("unchecked")
        public <M extends LivingEntity> void render(ItemStack stack, SlotReference slot, PoseStack pose, EntityModel<M> model,
                                                    MultiBufferSource buffers, int light, float swing, float swingAmount,
                                                    float partialTick, float age, float yaw, float pitch) {
            if (slot.slotName().equals("hat") && model instanceof HumanoidModel<?> humanoid) {
                renderer.render(pose, buffers, stack, slot.entity(), EquipmentSlot.HEAD, light,
                        (HumanoidModel<LivingEntity>) humanoid);
            }
        }
    }
}
