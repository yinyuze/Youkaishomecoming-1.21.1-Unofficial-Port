package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.fabric.CharacterContent;
import dev.xkmc.youkaishomecoming.fabric.FrogHats;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

final class ReimuHairbandRenderer {
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(YoukaisHomecoming.id("reimu_hat"), "main");
    private static final ResourceLocation TEXTURE = YoukaisHomecoming.id("textures/entity/reimu.png");

    static void register() {
        registerHead(YoukaisHomecoming.REIMU_HAIRBAND, LAYER, TEXTURE, ReimuHairbandRenderer::createHatLayer);
        registerHead(CharacterContent.KOISHI_HAT, new ModelLayerLocation(YoukaisHomecoming.id("koishi_hat"), "main"),
                YoukaisHomecoming.id("textures/model/koishi_hat.png"), ReimuHairbandRenderer::createKoishiHatLayer);
        registerHead(FrogHats.STRAW, new ModelLayerLocation(YoukaisHomecoming.id("straw_hat"), "main"),
                YoukaisHomecoming.id("textures/model/straw_hat.png"), ReimuHairbandRenderer::createKoishiHatLayer);
        registerHead(FrogHats.SUWAKO, new ModelLayerLocation(YoukaisHomecoming.id("suwako_hat"), "main"),
                YoukaisHomecoming.id("textures/model/suwako_hat.png"), ReimuHairbandRenderer::createSuwakoHatLayer);
    }

    private static LayerDefinition createKoishiHatLayer() {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        mesh.getRoot().getChild("head").addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(0, 14).addBox(-10.0264F, -5.3562F, -9.925F, 20, 0.1F, 20)
                .texOffs(0, 0).addBox(-5, -9, -5, 10, 4, 10), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static LayerDefinition createSuwakoHatLayer() {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        var hat = mesh.getRoot().getChild("head").addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-4.75F, -9, -4.75F, 9.5F, 4, 9.5F)
                .texOffs(0, 0).addBox(-4.5F, -12, -4.5F, 9, 3.5F, 9)
                .texOffs(40, 0).addBox(-6, -13.8F, -2.35F, 2.5F, 2.5F, 2.5F)
                .texOffs(40, 5).addBox(3.5F, -13.8F, -2.35F, 2.5F, 2.5F, 2.5F), PartPose.ZERO);
        hat.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(0, 14)
                .addBox(-10.5F, 0.95F, -9.4F, 20, 0.1F, 20),
                PartPose.offsetAndRotation(0.4736F, -6.5562F, -0.525F, -0.0877F, 0.0056F, 0.0686F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void registerHead(Item item, ModelLayerLocation layer, ResourceLocation texture,
                                     Supplier<LayerDefinition> definition) {
        EntityModelLayerRegistry.registerModelLayer(layer, definition::get);
        HeadwearRenderers.register(item, new ArmorRenderer() {
            private HumanoidModel<LivingEntity> model;

            @Override
            public void render(PoseStack pose, MultiBufferSource buffers,
                               ItemStack stack, LivingEntity entity, EquipmentSlot slot,
                               int light, HumanoidModel<LivingEntity> context) {
                if (model == null) {
                    model = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(layer));
                    model.setAllVisible(false);
                    model.head.visible = true;
                    model.head.skipDraw = true;
                }
                context.copyPropertiesTo(model);
                ArmorRenderer.renderPart(pose, buffers, light, stack, model, texture);
            }
        });
    }

    // Bow and ribbons from the original model, using the original texture coordinates.
    private static LayerDefinition createHatLayer() {
        MeshDefinition meshdefinition = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition head = meshdefinition.getRoot().getChild("head");

        PartDefinition r_r = head.addOrReplaceChild("r_r", CubeListBuilder.create(), PartPose.offset(-9.1648F, -4.4215F, -4.6F));
        {
            PartDefinition cube_r1 = r_r.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(38, 2).addBox(-1.0F, -3.0F, -2.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(38, 3).addBox(-1.0F, -1.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(38, 4).addBox(-1.0F, 1.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(23, 46).addBox(-1.0F, 3.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(47, 22).addBox(-1.0F, 5.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(26, 1).addBox(3.0F, -3.0F, -2.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(26, 5).addBox(3.0F, -1.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(26, 6).addBox(3.0F, 1.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(32, 5).addBox(3.0F, 3.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(32, 6).addBox(3.0F, 5.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.5964F, -4.5245F, 12.6826F, 0.3736F, -0.1393F, 0.2727F));

            PartDefinition cube_r2 = r_r.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(76, 12).addBox(-4.1513F, -1.7307F, 5.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(2, 69).addBox(-4.1513F, 0.2693F, 4.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(69, 52).addBox(-4.1513F, 2.2693F, 5.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(70, 0).addBox(-4.1513F, 4.2693F, 4.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(74, 70).addBox(-0.1513F, -1.7307F, 5.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(62, 68).addBox(-0.1513F, 0.2693F, 4.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(64, 68).addBox(-0.1513F, 2.2693F, 5.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(0, 69).addBox(-0.1513F, 4.2693F, 4.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.1532F, -2.282F, 6.6398F, 0.3736F, -0.1393F, 0.2727F));

            PartDefinition cube_r3 = r_r.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(79, 40).addBox(-4.1513F, 6.2693F, 4.03F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(79, 29).addBox(-0.1513F, 6.2693F, 4.03F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.1273F, -2.6692F, 7.5614F, 0.3736F, -0.1393F, 0.2727F));

            PartDefinition cube_r4 = r_r.addOrReplaceChild("cube_r4", CubeListBuilder.create().texOffs(79, 42).addBox(-1.0F, 4.0F, 0.0F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.391F, -2.8023F, 13.4286F, 0.0F, -0.0436F, 0.1309F));

            PartDefinition cube_r5 = r_r.addOrReplaceChild("cube_r5", CubeListBuilder.create().texOffs(51, 48).addBox(-1.0F, 5.0F, -2.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.3476F, -2.807F, 14.4286F, 0.0F, -0.0436F, 0.1309F));

            PartDefinition cube_r6 = r_r.addOrReplaceChild("cube_r6", CubeListBuilder.create().texOffs(71, 42).addBox(-1.0F, 3.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.1732F, -0.8137F, 12.4295F, 0.0F, -0.0436F, 0.1309F));

            PartDefinition cube_r7 = r_r.addOrReplaceChild("cube_r7", CubeListBuilder.create().texOffs(51, 49).addBox(0.0F, 3.0F, -2.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.8349F, 1.0294F, 14.385F, 0.0F, -0.0436F, 0.1309F));

            PartDefinition cube_r8 = r_r.addOrReplaceChild("cube_r8", CubeListBuilder.create().texOffs(71, 54).addBox(-1.0F, 3.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.8255F, 1.1588F, 13.4286F, 0.0F, -0.0436F, 0.1309F));

            PartDefinition cube_r9 = r_r.addOrReplaceChild("cube_r9", CubeListBuilder.create().texOffs(16, 52).addBox(-1.0F, 5.0F, -1.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(83, 27).addBox(0.0F, 0.0F, -2.0F, 3.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(3.8255F, 1.1588F, 13.9286F, 0.0F, -0.0436F, 0.1309F));

            PartDefinition cube_r10 = r_r.addOrReplaceChild("cube_r10", CubeListBuilder.create().texOffs(16, 53).addBox(-1.0F, 5.0F, -1.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.7874F, 1.6814F, 14.1031F, 0.0F, -0.0436F, 0.1309F));

            PartDefinition cube_r11 = r_r.addOrReplaceChild("cube_r11", CubeListBuilder.create().texOffs(71, 62).addBox(-1.0F, 3.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.7874F, 1.6814F, 13.6031F, 0.0F, -0.0436F, 0.1309F));

            PartDefinition cube_r12 = r_r.addOrReplaceChild("cube_r12", CubeListBuilder.create().texOffs(72, 26).addBox(-1.0F, 3.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.1351F, -0.2911F, 12.604F, 0.0F, -0.0436F, 0.1309F));

            PartDefinition cube_r13 = r_r.addOrReplaceChild("cube_r13", CubeListBuilder.create().texOffs(56, 1).addBox(-1.0F, 5.0F, -2.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.3095F, -2.2844F, 14.6031F, 0.0F, -0.0436F, 0.1309F));

            PartDefinition cube_r14 = r_r.addOrReplaceChild("cube_r14", CubeListBuilder.create().texOffs(79, 43).addBox(-1.0F, 4.0F, 0.0F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.3529F, -2.2797F, 13.603F, 0.0F, -0.0436F, 0.1309F));

            PartDefinition cube_r15 = r_r.addOrReplaceChild("cube_r15", CubeListBuilder.create().texOffs(78, 10).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 9.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(8.0045F, -5.6155F, 9.0403F, 0.3736F, -0.1393F, 0.2727F));

            PartDefinition cube_r16 = r_r.addOrReplaceChild("cube_r16", CubeListBuilder.create().texOffs(36, 28).addBox(-8.9449F, -0.1269F, 0.6F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.9643F, -5.4984F, 7.0594F, -0.2849F, 0.274F, -0.8249F));

            PartDefinition cube_r17 = r_r.addOrReplaceChild("cube_r17", CubeListBuilder.create().texOffs(40, 49).addBox(-8.9449F, -0.1269F, -0.9F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.6079F, -4.0353F, 7.462F, -0.2849F, 0.274F, -0.8249F));

            PartDefinition cube_r18 = r_r.addOrReplaceChild("cube_r18", CubeListBuilder.create().texOffs(16, 54).addBox(0.0F, 3.0F, -2.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(6.7967F, 1.552F, 14.5595F, 0.0F, -0.0436F, 0.1309F));

            PartDefinition cube_r19 = r_r.addOrReplaceChild("cube_r19", CubeListBuilder.create().texOffs(1, 50).addBox(-8.9449F, -0.1269F, 0.1F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(1, 51).addBox(-8.9449F, 1.8731F, -0.4F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(14, 52).addBox(-8.9449F, -0.1269F, 0.6F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.0401F, -6.9134F, 8.5256F, -0.2849F, 0.274F, -0.8249F));

            PartDefinition cube_r20 = r_r.addOrReplaceChild("cube_r20", CubeListBuilder.create().texOffs(43, 20).addBox(1.0F, 2.0F, -1.0F, 1.0F, 0.0F, 2.0F, new CubeDeformation(0.0F))
                    .texOffs(84, 62).addBox(1.0F, 0.0F, 0.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(80, 6).addBox(2.0F, 1.0F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.6014F, -1.9074F, 8.7F, 0.0F, 0.0F, -0.3054F));

            PartDefinition cube_r21 = r_r.addOrReplaceChild("cube_r21", CubeListBuilder.create().texOffs(51, 3).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.6425F, -3.6293F, 8.1F, 0.0F, 0.0F, 0.1309F));

            PartDefinition cube_r22 = r_r.addOrReplaceChild("cube_r22", CubeListBuilder.create().texOffs(51, 4).addBox(-1.0F, 0.0F, -1.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.3816F, -1.6474F, 9.101F, 0.0F, 0.0F, 0.1309F));

            PartDefinition cube_r23 = r_r.addOrReplaceChild("cube_r23", CubeListBuilder.create().texOffs(34, 50).addBox(-1.2F, 0.0F, 0.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.1017F, -5.5851F, 8.101F, 0.0F, 0.0F, 0.1309F));

            PartDefinition cube_r24 = r_r.addOrReplaceChild("cube_r24", CubeListBuilder.create().texOffs(40, 50).addBox(-1.0F, 0.0F, -1.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(67, 0).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.1646F, -7.5951F, 8.6F, 0.0F, 0.0F, 0.1309F));

            PartDefinition cube_r25 = r_r.addOrReplaceChild("cube_r25", CubeListBuilder.create().texOffs(56, 36).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.6427F, -3.6303F, 8.1F, 0.0F, 0.0F, 0.1309F));

            PartDefinition cube_r26 = r_r.addOrReplaceChild("cube_r26", CubeListBuilder.create().texOffs(57, 16).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.9036F, -5.6122F, 9.1F, 0.0F, 0.0F, 0.1309F));

            PartDefinition cube_r27 = r_r.addOrReplaceChild("cube_r27", CubeListBuilder.create().texOffs(71, 62).addBox(-5.0F, 0.0F, -1.0F, 5.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.1219F, -6.9424F, 8.6F, 0.0F, 0.0F, 0.1309F));

            PartDefinition cube_r28 = r_r.addOrReplaceChild("cube_r28", CubeListBuilder.create().texOffs(70, 0).addBox(-8.0F, 0.0F, -1.0F, 8.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.1219F, -6.9424F, 8.6F, -0.2802F, 0.2789F, -0.8075F));
        }
        PartDefinition l_r = head.addOrReplaceChild("l_r", CubeListBuilder.create(), PartPose.offset(9.1648F, -4.4215F, -4.6F));
        {
            PartDefinition cube_r29 = l_r.addOrReplaceChild("cube_r29", CubeListBuilder.create().texOffs(59, 17).addBox(0.0F, 5.0F, -1.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.7874F, 1.6814F, 14.1031F, 0.0F, 0.0436F, -0.1309F));

            PartDefinition cube_r30 = l_r.addOrReplaceChild("cube_r30", CubeListBuilder.create().texOffs(73, 40).addBox(0.0F, 3.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.7874F, 1.6814F, 13.6031F, 0.0F, 0.0436F, -0.1309F));

            PartDefinition cube_r31 = l_r.addOrReplaceChild("cube_r31", CubeListBuilder.create().texOffs(59, 16).addBox(-1.0F, 3.0F, -2.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-6.7967F, 1.552F, 14.5595F, 0.0F, 0.0436F, -0.1309F));

            PartDefinition cube_r32 = l_r.addOrReplaceChild("cube_r32", CubeListBuilder.create().texOffs(72, 28).addBox(0.0F, 3.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.1351F, -0.2911F, 12.604F, 0.0F, 0.0436F, -0.1309F));

            PartDefinition cube_r33 = l_r.addOrReplaceChild("cube_r33", CubeListBuilder.create().texOffs(56, 2).addBox(0.0F, 5.0F, -2.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.3095F, -2.2844F, 14.6031F, 0.0F, 0.0436F, -0.1309F));

            PartDefinition cube_r34 = l_r.addOrReplaceChild("cube_r34", CubeListBuilder.create().texOffs(80, 6).addBox(0.0F, 4.0F, 0.0F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.3529F, -2.2797F, 13.603F, 0.0F, 0.0436F, -0.1309F));

            PartDefinition cube_r35 = l_r.addOrReplaceChild("cube_r35", CubeListBuilder.create().texOffs(51, 47).addBox(0.0F, 5.0F, -2.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.3476F, -2.807F, 14.4286F, 0.0F, 0.0436F, -0.1309F));

            PartDefinition cube_r36 = l_r.addOrReplaceChild("cube_r36", CubeListBuilder.create().texOffs(79, 28).addBox(-0.8487F, 6.2693F, 4.03F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(79, 41).addBox(3.1513F, 6.2693F, 4.03F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.1273F, -2.6692F, 7.5614F, 0.3736F, 0.1393F, -0.2727F));

            PartDefinition cube_r37 = l_r.addOrReplaceChild("cube_r37", CubeListBuilder.create().texOffs(26, 0).addBox(-4.0F, 5.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(23, 19).addBox(-4.0F, 3.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(23, 18).addBox(-4.0F, 1.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(5, 1).addBox(-4.0F, -1.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(5, 0).addBox(-4.0F, -3.0F, -2.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(47, 23).addBox(0.0F, -3.0F, -2.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(47, 28).addBox(0.0F, -1.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(51, 18).addBox(0.0F, 1.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(51, 19).addBox(0.0F, 3.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(17, 66).addBox(0.0F, 5.0F, -2.5F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.5964F, -4.5245F, 12.6826F, 0.3736F, 0.1393F, -0.2727F));

            PartDefinition cube_r38 = l_r.addOrReplaceChild("cube_r38", CubeListBuilder.create().texOffs(60, 68).addBox(-0.8487F, 4.2693F, 4.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(58, 68).addBox(-0.8487F, 2.2693F, 5.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(52, 68).addBox(-0.8487F, 0.2693F, 4.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(74, 14).addBox(-0.8487F, -1.7307F, 5.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(76, 14).addBox(3.1513F, -1.7307F, 5.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(70, 28).addBox(3.1513F, 2.2693F, 5.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(70, 26).addBox(3.1513F, 0.2693F, 4.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
                    .texOffs(71, 40).addBox(3.1513F, 4.2693F, 4.03F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.1532F, -2.282F, 6.6398F, 0.3736F, 0.1393F, -0.2727F));

            PartDefinition cube_r39 = l_r.addOrReplaceChild("cube_r39", CubeListBuilder.create().texOffs(51, 66).addBox(0.0F, 5.0F, -1.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(83, 27).addBox(-3.0F, 0.0F, -2.0F, 3.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.8255F, 1.1588F, 13.9286F, 0.0F, 0.0436F, -0.1309F));

            PartDefinition cube_r40 = l_r.addOrReplaceChild("cube_r40", CubeListBuilder.create().texOffs(80, 7).addBox(0.0F, 4.0F, 0.0F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.391F, -2.8023F, 13.4286F, 0.0F, 0.0436F, -0.1309F));

            PartDefinition cube_r41 = l_r.addOrReplaceChild("cube_r41", CubeListBuilder.create().texOffs(73, 42).addBox(0.0F, 3.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.1732F, -0.8137F, 12.4295F, 0.0F, 0.0436F, -0.1309F));

            PartDefinition cube_r42 = l_r.addOrReplaceChild("cube_r42", CubeListBuilder.create().texOffs(74, 12).addBox(0.0F, 3.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.8255F, 1.1588F, 13.4286F, 0.0F, 0.0436F, -0.1309F));

            PartDefinition cube_r43 = l_r.addOrReplaceChild("cube_r43", CubeListBuilder.create().texOffs(17, 65).addBox(-1.0F, 3.0F, -2.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.8349F, 1.0294F, 14.385F, 0.0F, 0.0436F, -0.1309F));

            PartDefinition cube_r44 = l_r.addOrReplaceChild("cube_r44", CubeListBuilder.create().texOffs(78, 10).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 9.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.0045F, -5.6155F, 9.0403F, 0.3736F, 0.1393F, -0.2727F));

            PartDefinition cube_r45 = l_r.addOrReplaceChild("cube_r45", CubeListBuilder.create().texOffs(39, 28).addBox(7.9449F, -0.1269F, 0.6F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.9643F, -5.4984F, 7.0594F, -0.2849F, -0.274F, 0.8249F));

            PartDefinition cube_r46 = l_r.addOrReplaceChild("cube_r46", CubeListBuilder.create().texOffs(43, 28).addBox(7.9449F, -0.1269F, 0.1F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.6079F, -4.0353F, 7.462F, -0.2849F, -0.274F, 0.8249F));

            PartDefinition cube_r47 = l_r.addOrReplaceChild("cube_r47", CubeListBuilder.create().texOffs(33, 47).addBox(7.9449F, -0.1269F, -0.9F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(32, 65).addBox(7.9449F, -0.1269F, -0.4F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.0401F, -6.9134F, 8.5256F, -0.2849F, -0.274F, 0.8249F));

            PartDefinition cube_r48 = l_r.addOrReplaceChild("cube_r48", CubeListBuilder.create().texOffs(55, 34).addBox(7.9449F, -0.1269F, -0.4F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-8.7286F, -5.4991F, 8.9065F, -0.2849F, -0.274F, 0.8249F));

            PartDefinition cube_r49 = l_r.addOrReplaceChild("cube_r49", CubeListBuilder.create().texOffs(80, 6).addBox(-5.0F, 1.0F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                    .texOffs(43, 18).addBox(-2.0F, 2.0F, -1.0F, 1.0F, 0.0F, 2.0F, new CubeDeformation(0.0F))
                    .texOffs(15, 50).addBox(-3.0F, 0.0F, 0.0F, 2.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.6014F, -1.9074F, 8.7F, 0.0F, 0.0F, 0.3054F));

            PartDefinition cube_r50 = l_r.addOrReplaceChild("cube_r50", CubeListBuilder.create().texOffs(39, 47).addBox(0.0F, 0.0F, -1.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.6425F, -3.6293F, 9.1F, 0.0F, 0.0F, -0.1309F));

            PartDefinition cube_r51 = l_r.addOrReplaceChild("cube_r51", CubeListBuilder.create().texOffs(33, 48).addBox(0.0F, 0.0F, 0.0F, 2.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.1646F, -1.5951F, 8.6F, 0.0F, 0.0F, -0.1309F));

            PartDefinition cube_r52 = l_r.addOrReplaceChild("cube_r52", CubeListBuilder.create().texOffs(39, 48).addBox(0.0F, 0.0F, -1.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.9035F, -5.6112F, 9.1F, 0.0F, 0.0F, -0.1309F));

            PartDefinition cube_r53 = l_r.addOrReplaceChild("cube_r53", CubeListBuilder.create().texOffs(33, 49).addBox(0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.0F))
                    .texOffs(48, 65).addBox(0.0F, 0.0F, 0.5F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.1646F, -7.5951F, 8.6F, 0.0F, 0.0F, -0.1309F));

            PartDefinition cube_r54 = l_r.addOrReplaceChild("cube_r54", CubeListBuilder.create().texOffs(56, 50).addBox(0.0F, 0.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.6427F, -3.6303F, 9.099F, 0.0F, 0.0F, -0.1309F));

            PartDefinition cube_r55 = l_r.addOrReplaceChild("cube_r55", CubeListBuilder.create().texOffs(57, 52).addBox(0.0F, 0.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.9036F, -5.6122F, 8.1F, 0.0F, 0.0F, -0.1309F));

            PartDefinition cube_r56 = l_r.addOrReplaceChild("cube_r56", CubeListBuilder.create().texOffs(71, 62).mirror().addBox(0.0F, 0.0F, -1.0F, 5.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-7.1219F, -6.9424F, 8.6F, 0.0F, 0.0F, -0.1309F));

            PartDefinition cube_r57 = l_r.addOrReplaceChild("cube_r57", CubeListBuilder.create().texOffs(70, 0).mirror().addBox(0.0F, 0.0F, -1.0F, 8.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(-7.1219F, -6.9424F, 8.6F, -0.2802F, -0.2789F, 0.8075F));
        }
        head.addOrReplaceChild("bone4", CubeListBuilder.create().texOffs(8, 68).addBox(-5.0379F, -17.506F, -2.2F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(3.6027F, 7.5845F, 3.5F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }
}
