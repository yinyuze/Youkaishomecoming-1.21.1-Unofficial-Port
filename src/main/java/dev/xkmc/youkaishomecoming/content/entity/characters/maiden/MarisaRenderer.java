package dev.xkmc.youkaishomecoming.content.entity.characters.maiden;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xkmc.fastprojectileapi.FastProjectileAPI;
import dev.xkmc.fastprojectileapi.spellcircle.SpellCircleConfig;
import dev.xkmc.fastprojectileapi.spellcircle.SpellComponent;
import dev.xkmc.fastprojectileapi.spellcircle.SpellRenderState;
import dev.xkmc.youkaishomecoming.content.entity.youkai.model.MarisaModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class MarisaRenderer extends GeoEntityRenderer<MarisaEntity> {
    private static final RenderType SPELL_CIRCLE = SpellRenderState.getSpell(
            FastProjectileAPI.loc("textures/entities/spell_circle.png"));

    public MarisaRenderer(EntityRendererProvider.Context context) {
        super(context, new MarisaModel());
        addRenderLayer(new GeoRenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MarisaEntity entity, BakedGeoModel model, RenderType type,
                               MultiBufferSource buffers, VertexConsumer vertices, float partialTick, int light, int overlay) {
                var circle = entity.getSpellCircle();
                if (circle == null || entity.isInvisible()) return;
                var component = SpellCircleConfig.getFromConfig(circle);
                if (component == null) return;
                float scale = entity.getCircleSize(partialTick) / 16F;
                if (scale <= 0) return;

                // GeckoLib uses an upright pose; the vanilla living renderer flips X and Y.
                pose.pushPose();
                pose.translate(0, entity.getBbHeight() / 2, entity.getBbWidth());
                pose.scale(-scale, -scale, scale);
                var handle = new SpellComponent.RenderHandle(pose, buffers.getBuffer(SPELL_CIRCLE),
                        entity.tickCount + partialTick, light);
                component.render(() -> handle);
                pose.popPose();
            }
        });
    }
}
