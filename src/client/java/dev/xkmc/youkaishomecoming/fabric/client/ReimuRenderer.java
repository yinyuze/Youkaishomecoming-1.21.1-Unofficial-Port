package dev.xkmc.youkaishomecoming.fabric.client;

import dev.xkmc.youkaishomecoming.fabric.ReimuEntity;


import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class ReimuRenderer extends MobRenderer<ReimuEntity, ReimuModel<ReimuEntity>> {

	public static final ResourceLocation TEX = YoukaisHomecoming.id("textures/entity/reimu.png");

	public ReimuRenderer(EntityRendererProvider.Context context) {
		super(context, new ReimuModel<>(context.bakeLayer(ReimuModel.LAYER_LOCATION)), 0.2F);
		addLayer(new CharacterCircleLayer<>(this));
	}

	public ResourceLocation getTextureLocation(ReimuEntity entity) {
		return TEX;
	}

	@Override
	public void render(ReimuEntity rumia, float yaw, float pTick, PoseStack pose, MultiBufferSource buffer, int light) {
		super.render(rumia, yaw, pTick, pose, buffer, light);
	}

}
