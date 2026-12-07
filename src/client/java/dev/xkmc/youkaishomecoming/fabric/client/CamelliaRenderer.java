package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.youkaishomecoming.fabric.TeaGarden;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

final class CamelliaRenderer implements ArmorRenderer {
    private HumanoidModel<LivingEntity> model;

    static void register() {
        EntityModelLayerRegistry.registerModelLayer(CamelliaHeadDeco.LAYER_LOCATION, CamelliaHeadDeco::createBodyLayer);
        HeadwearRenderers.register(TeaGarden.CAMELLIA, new CamelliaRenderer());
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, ItemStack stack, LivingEntity entity,
                       EquipmentSlot slot, int light, HumanoidModel<LivingEntity> context) {
        if (model == null) {
            model = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(CamelliaHeadDeco.LAYER_LOCATION));
            model.setAllVisible(false);
            model.head.visible = true;
            model.head.skipDraw = true;
        }
        context.copyPropertiesTo(model);
        ArmorRenderer.renderPart(pose, buffers, light, stack, model, YoukaisHomecoming.id("textures/entities/camellia.png"));
    }
}
