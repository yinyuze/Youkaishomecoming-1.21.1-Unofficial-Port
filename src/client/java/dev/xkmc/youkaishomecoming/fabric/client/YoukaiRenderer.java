package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import java.util.function.Predicate;

final class YoukaiRenderer<T extends Mob> extends MobRenderer<T, YoukaiModel<T>> {
    record MaidModelSupport(EntityRenderer<Mob> renderer, Predicate<Mob> hasModel) {}

    private final MaidModelSupport maidModels;

    YoukaiRenderer(EntityRendererProvider.Context context) {
        super(context, new YoukaiModel<>(context.bakeLayer(RumiaModel.LAYER_LOCATION)), 0.2F);
        maidModels = FabricLoader.getInstance().isModLoaded("touhou_little_maid")
                ? MaidCharacterRenderer.createSupport(context) : null;
        addLayer(new CharacterCircleLayer<>(this));
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (maidModels != null && maidModels.hasModel().test(entity)) {
            maidModels.renderer().render(entity, yaw, partialTick, pose, buffers, light);
            return;
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override public ResourceLocation getTextureLocation(T entity) { return RumiaRenderer.TEX; }
}
