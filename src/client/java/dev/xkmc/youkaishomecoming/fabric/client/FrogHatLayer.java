package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.youkaishomecoming.fabric.FrogHats;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.model.FrogModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.FrogRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.animal.frog.Frog;

final class FrogHatLayer extends RenderLayer<Frog, FrogModel<Frog>> {
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(YoukaisHomecoming.id("frog_straw_hat"), "main");
    private static final RenderType TEXTURE = RenderType.entityCutoutNoCull(YoukaisHomecoming.id("textures/model/suwako_hat.png"));
    private final ModelPart hat;

    private FrogHatLayer(FrogRenderer parent, ModelPart hat) {
        super(parent);
        this.hat = hat;
    }

    static void register() {
        EntityModelLayerRegistry.registerModelLayer(LAYER, () -> {
            var mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("hat", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-4.5F, -6, -7.5F, 9, 3.5F, 9)
                    .texOffs(0, 14).addBox(-10.5F, -2.5F, -13.5F, 20, 0.1F, 20),
                    PartPose.rotation((float) -Math.PI / 12, 0, 0));
            return LayerDefinition.create(mesh, 64, 64);
        });
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof FrogRenderer frog) helper.register(new FrogHatLayer(frog, context.bakeLayer(LAYER).getChild("hat")));
        });
    }

    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, Frog frog,
                                 float swing, float swingAmount, float partialTick, float age, float yaw, float pitch) {
        if (!FrogHats.hasHat(frog)) return;
        pose.pushPose();
        var root = getParentModel().root();
        root.translateAndRotate(pose);
        var body = root.getChild("body");
        body.translateAndRotate(pose);
        body.getChild("head").translateAndRotate(pose);
        hat.render(pose, buffers.getBuffer(TEXTURE), light, LivingEntityRenderer.getOverlayCoords(frog, 0), -1);
        pose.popPose();
    }
}
