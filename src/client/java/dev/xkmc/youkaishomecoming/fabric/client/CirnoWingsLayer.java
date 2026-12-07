package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.youkaishomecoming.fabric.CirnoWingsItem;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;

final class CirnoWingsLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private final HumanoidModel<T> wings;

    CirnoWingsLayer(RenderLayerParent<T, M> parent) {
        super(parent);
        var root = Minecraft.getInstance().getEntityModels().bakeLayer(CirnoModel.WINGS_LOCATION);
        wings = new HumanoidModel<>(root);
        wings.setAllVisible(false);
        wings.body.visible = true;
        wings.body.skipDraw = true;
    }

    static void register() {
        EntityModelLayerRegistry.registerModelLayer(CirnoModel.WINGS_LOCATION, CirnoModel::createWingsLayer);
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer.getModel() instanceof HumanoidModel<?>) registerLayer(renderer, helper);
        });
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void registerLayer(LivingEntityRenderer<?, ?> renderer,
                                      LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper helper) {
        helper.register(new CirnoWingsLayer((RenderLayerParent) renderer));
    }

    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity,
                                 float swing, float swingAmount, float partialTick, float age, float yaw, float pitch) {
        if (!CirnoWingsItem.isWornBy(entity)) return;
        boolean outline = entity.isInvisible() && Minecraft.getInstance().shouldEntityAppearGlowing(entity);
        if (entity.isInvisible() && !outline) return;
        pose.pushPose();
        pose.scale(2, 2, 2);
        pose.translate(0, -0.75, 0);
        var type = outline ? RenderType.outline(CirnoRenderer.TEX) : RenderType.entityTranslucent(CirnoRenderer.TEX);
        wings.prepareMobModel(entity, swing, swingAmount, partialTick);
        wings.setupAnim(entity, swing, swingAmount, age, yaw, pitch);
        wings.renderToBuffer(pose, buffers.getBuffer(type), light, LivingEntityRenderer.getOverlayCoords(entity, 0), -1);
        pose.popPose();
    }
}
