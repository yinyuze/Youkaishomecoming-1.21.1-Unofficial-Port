package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.TextureAtlasHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.LinkedHashMap;
import java.util.SequencedMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

final class DanmakuBulletAtlas extends TextureAtlasHolder {
    static final ResourceLocation TEXTURE = YoukaisHomecoming.id("textures/atlas/danmaku_bullets.png");
    private static final ResourceLocation ATLAS = YoukaisHomecoming.id("danmaku_bullets");
    private static DanmakuBulletAtlas instance;
    private static MultiBufferSource.BufferSource buffers;

    private DanmakuBulletAtlas(Minecraft minecraft) {
        super(minecraft.getTextureManager(), TEXTURE, ATLAS);
    }

    static MultiBufferSource.BufferSource buffers() {
        if (buffers != null) return buffers;
        // Fixed buffers keep each blend mode together across the entity render pass.
        SequencedMap<RenderType, ByteBufferBuilder> layers = new LinkedHashMap<>();
        layers.put(DanmakuRenderLayers.bullet(false), new ByteBufferBuilder(16384));
        layers.put(DanmakuRenderLayers.bullet(true), new ByteBufferBuilder(4096));
        buffers = MultiBufferSource.immediateWithBuffers(layers, new ByteBufferBuilder(256));
        return buffers;
    }

    static void register() {
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES)
                .registerReloadListener(new DanmakuAtlasReload());
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (buffers != null) buffers.endBatch();
        });
    }

    static TextureAtlasSprite sprite(ResourceLocation id) {
        return instance.getSprite(id);
    }

    private static final class DanmakuAtlasReload implements IdentifiableResourceReloadListener {
        @Override
        public ResourceLocation getFabricId() {
            return ATLAS;
        }

        @Override
        public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager resources,
                ProfilerFiller preparationProfiler, ProfilerFiller applyProfiler,
                Executor prepareExecutor, Executor applyExecutor) {
            // TextureAtlas construction queries OpenGL and must wait for the render thread.
            return CompletableFuture.runAsync(() -> {
                if (instance == null) instance = new DanmakuBulletAtlas(Minecraft.getInstance());
            }, applyExecutor).thenCompose(ignored -> instance.reload(
                    barrier, resources, preparationProfiler, applyProfiler, prepareExecutor, applyExecutor));
        }
    }
}
