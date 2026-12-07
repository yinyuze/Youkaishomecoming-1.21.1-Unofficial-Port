package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.youkaishomecoming.fabric.CharacterContent;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

final class CharacterRenderers {
    private static final ModelLayerLocation RUMIA_HAT = new ModelLayerLocation(YoukaisHomecoming.id("rumia"), "hairband");

    private CharacterRenderers() {}

    static void register() {
        if (FabricLoader.getInstance().isModLoaded("touhou_little_maid")) MaidCharacterRenderer.register();
        EntityModelLayerRegistry.registerModelLayer(RumiaModel.LAYER_LOCATION, RumiaModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(BlackBallModel.LAYER_LOCATION, BlackBallModel::createBodyLayer);
        EntityRendererRegistry.register(CharacterContent.RUMIA, RumiaRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(ReimuModel.LAYER_LOCATION, ReimuModel::createBodyLayer);
        EntityRendererRegistry.register(CharacterContent.REIMU, ReimuRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(RUMIA_HAT, RumiaModel::createHairbandLayer);
        registerHat(CharacterContent.RUMIA_HAIRBAND, RUMIA_HAT, RumiaRenderer.TEX);
        EntityModelLayerRegistry.registerModelLayer(CirnoModel.LAYER_LOCATION, CirnoModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(CirnoModel.HAT, CirnoModel::createHatLayer);
        EntityRendererRegistry.register(CharacterContent.CIRNO, CirnoRenderer::new);
        EntityRendererRegistry.register(CharacterContent.MYSTIA, YoukaiRenderer::new);
        EntityRendererRegistry.register(CharacterContent.SUNNY, YoukaiRenderer::new);
        EntityRendererRegistry.register(CharacterContent.LUNA, YoukaiRenderer::new);
        EntityRendererRegistry.register(CharacterContent.STAR, YoukaiRenderer::new);
        EntityRendererRegistry.register(CharacterContent.YUKARI, YoukaiRenderer::new);
        EntityRendererRegistry.register(CharacterContent.SANAE, YoukaiRenderer::new);
        EntityRendererRegistry.register(CharacterContent.KOISHI, YoukaiRenderer::new);
        EntityRendererRegistry.register(CharacterContent.REMILIA, YoukaiRenderer::new);
        EntityRendererRegistry.register(CharacterContent.MARISA, MarisaRenderer::new);
        EntityRendererRegistry.register(CharacterContent.FAIRY_ICE_PROJECTILE, ThrownItemRenderer::new);
        EntityRendererRegistry.register(CharacterContent.FROZEN_FROG_PROJECTILE, ThrownItemRenderer::new);
        EntityRendererRegistry.register(dev.xkmc.youkaishomecoming.fabric.DiningFurniture.SEAT,
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        registerHat(CharacterContent.CIRNO_HAIRBAND, CirnoModel.HAT, CirnoRenderer.TEX);
    }

    private static void registerHat(Item item, ModelLayerLocation layer, ResourceLocation texture) {
        HeadwearRenderers.register(item, new ArmorRenderer() {
            private HumanoidModel<LivingEntity> model;

            @Override public void render(PoseStack pose, MultiBufferSource buffers, ItemStack stack,
                                         LivingEntity entity, EquipmentSlot slot, int light, HumanoidModel<LivingEntity> context) {
                if (model == null) {
                    model = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(layer));
                }
                context.copyPropertiesTo(model);
                model.setAllVisible(false);
                model.head.visible = true;
                model.head.skipDraw = true;
                ArmorRenderer.renderPart(pose, buffers, light, stack, model, texture);
            }
        });
    }
}
