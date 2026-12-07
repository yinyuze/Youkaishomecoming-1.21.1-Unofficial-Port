package dev.xkmc.youkaishomecoming.fabric.client;

import dev.xkmc.youkaishomecoming.fabric.MarisaEntity;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

final class MarisaModel extends GeoModel<MarisaEntity> {
    private static final ResourceLocation MODEL = YoukaisHomecoming.id("geo/marisa.geo.json");
    private static final ResourceLocation TEXTURE = YoukaisHomecoming.id("textures/geo/marisa.png");
    private static final ResourceLocation ANIMATIONS = YoukaisHomecoming.id("animations/marisa.animation.json");

    @Override public ResourceLocation getModelResource(MarisaEntity entity) { return MODEL; }
    @Override public ResourceLocation getTextureResource(MarisaEntity entity) { return TEXTURE; }
    @Override public ResourceLocation getAnimationResource(MarisaEntity entity) { return ANIMATIONS; }
}
