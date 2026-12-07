package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xkmc.youkaishomecoming.fabric.MarisaEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

final class MarisaRenderer extends GeoEntityRenderer<MarisaEntity> {
    MarisaRenderer(EntityRendererProvider.Context context) {
        super(context, new MarisaModel());
        addRenderLayer(new GeoRenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MarisaEntity entity, BakedGeoModel model, RenderType type,
                               MultiBufferSource buffers, VertexConsumer vertices, float partial, int light, int overlay) {
                CharacterCircleLayer.renderCircle(pose, buffers, entity, partial, entity.tickCount + partial, true);
            }
        });
    }
}
