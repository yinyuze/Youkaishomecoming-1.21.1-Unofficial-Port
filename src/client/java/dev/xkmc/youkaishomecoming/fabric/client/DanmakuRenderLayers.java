package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.BiFunction;

abstract class DanmakuRenderLayers extends RenderType {
    private static final ShaderStateShard DANMAKU_SHADER = new ShaderStateShard(GameRenderer::getPositionTexColorShader);
    private static final RenderType BULLET = createLayer(DanmakuBulletAtlas.TEXTURE, false, false);
    private static final RenderType BULLET_ADDITIVE = createLayer(DanmakuBulletAtlas.TEXTURE, true, false);
    static final RenderType SPELL_CIRCLE = createLayer(
            dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id("textures/entities/spell_circle.png"), false, false);
    private static final BiFunction<ResourceLocation, Boolean, RenderType> LASERS =
            Util.memoize((texture, additive) -> createLayer(texture, additive, true));

    private DanmakuRenderLayers(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                                boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, crumbling, sort, setup, clear);
    }

    static RenderType bullet(boolean additive) {
        return additive ? BULLET_ADDITIVE : BULLET;
    }

    static RenderType laser(ResourceLocation texture, boolean additive) {
        return LASERS.apply(texture, additive);
    }

    private static RenderType createLayer(ResourceLocation texture, boolean additive, boolean cull) {
        return create(additive ? "youkaishomecoming_bullet_additive" : "youkaishomecoming_bullet",
                DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 256, true, true,
                CompositeState.builder()
                        .setShaderState(DANMAKU_SHADER)
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(additive ? ADDITIVE_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                        .setCullState(cull ? CULL : NO_CULL)
                        .createCompositeState(false));
    }

}
