package dev.xkmc.youkaishomecoming.fabric.client;

import dev.xkmc.youkaishomecoming.fabric.CustomDanmakuSpellItem;
import dev.xkmc.youkaishomecoming.fabric.HomecomingConfig;
import dev.xkmc.youkaishomecoming.fabric.HomecomingFood;
import dev.xkmc.youkaishomecoming.fabric.ItemDescriptions;
import dev.xkmc.youkaishomecoming.fabric.LaserItem;
import dev.xkmc.youkaishomecoming.fabric.Steamer;
import dev.xkmc.youkaishomecoming.fabric.MokaPot;
import dev.xkmc.youkaishomecoming.fabric.ProduceBaskets;
import dev.xkmc.youkaishomecoming.fabric.Kettle;
import dev.xkmc.youkaishomecoming.fabric.BambooMeals;
import dev.xkmc.youkaishomecoming.fabric.CuisineBoard;
import dev.xkmc.youkaishomecoming.fabric.CondimentFlasks;
import net.minecraft.client.renderer.item.ItemProperties;
import dev.xkmc.youkaishomecoming.fabric.FermentationTank;
import net.minecraft.client.gui.screens.MenuScreens;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.network.chat.Component;

public final class YoukaisHomecomingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        var loader = FabricLoader.getInstance();
        if (loader.isModLoaded("create")) {
            loader.getModContainer(YoukaisHomecoming.MOD_ID).ifPresent(container ->
                    ResourceManagerHelper.registerBuiltinResourcePack(YoukaisHomecoming.id("create_fluid_units"), container,
                            Component.translatable("pack.youkaishomecoming.create_fluid_units"),
                            ResourcePackActivationType.ALWAYS_ENABLED));
        }
        DanmakuBulletAtlas.register();
        EntityRendererRegistry.register(YoukaisHomecoming.BULLET, DanmakuBulletRenderer::new);
        EntityRendererRegistry.register(YoukaisHomecoming.LASER, DanmakuLaserRenderer::new);
        ParticleFactoryRegistry.getInstance().register(YoukaisHomecoming.DANMAKU_POOF, DanmakuPoofParticle::provider);
        ClientPlayNetworking.registerGlobalReceiver(HomecomingConfig.CustomSpellRules.TYPE,
                (rules, context) -> HomecomingConfig.updateClientRules(rules));
        ClientPlayNetworking.registerGlobalReceiver(HomecomingConfig.EquipmentTooltipRules.TYPE,
                (rules, context) -> HomecomingConfig.updateEquipmentTooltipRules(rules));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> HomecomingConfig.resetClientRules());
        UseItemCallback.EVENT.register((player, level, hand) -> {
            var stack = player.getItemInHand(hand);
            if (level.isClientSide && hand == InteractionHand.MAIN_HAND && player.isShiftKeyDown()
                    && stack.getItem() instanceof CustomDanmakuSpellItem spell) {
                Minecraft.getInstance().setScreen(new CustomSpellSettingsScreen(stack.getHoverName(),
                        spell.settings(stack), spell.defaultSettings(), spell.isHoming(), player.getInventory().selected));
                return InteractionResultHolder.success(stack);
            }
            return InteractionResultHolder.pass(stack);
        });
        DanmakuHud.register();
        SpellTargetHighlight.register();
        ReimuHairbandRenderer.register();
        CirnoWingsLayer.register();
        FrogHatLayer.register();
        if (FabricLoader.getInstance().isModLoaded("accessories")) FabricAccessoriesClient.register();
        CharacterRenderers.register();
        CamelliaRenderer.register();
        ItemDescriptions.setViewer(() -> Minecraft.getInstance().player);
        for (var plant : HomecomingFood.plants()) {
            BlockRenderLayerMap.INSTANCE.putBlock(plant, RenderType.cutout());
        }
        for (var basket : ProduceBaskets.blocks()) BlockRenderLayerMap.INSTANCE.putBlock(basket, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(HomecomingFood.DRYING_RACK, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), dev.xkmc.youkaishomecoming.fabric.ShrineBlocks.SHOJI,
                dev.xkmc.youkaishomecoming.fabric.ShrineBlocks.TRAPDOOR);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(HomecomingFood.DRYING_RACK_ENTITY,
                DryingRackRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), Steamer.POT, Steamer.RACK, Steamer.LID);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(Steamer.ENTITY, SteamerRenderer::new);
        SteamerHud.register();
        KitchenFluidRendering.register();
        for (var flask : CondimentFlasks.blocks()) BlockRenderLayerMap.INSTANCE.putBlock(flask, RenderType.cutout());
        ItemProperties.register(CondimentFlasks.EMPTY, YoukaisHomecoming.id("bottle"),
                (stack, world, entity, seed) -> CondimentFlasks.model(stack));
        BlockRenderLayerMap.INSTANCE.putBlock(Kettle.BLOCK, RenderType.cutout());
        CuisineBoardRenderer.registerModels();
        for (var bowl : BambooMeals.blocks()) BlockRenderLayerMap.INSTANCE.putBlock(bowl, RenderType.cutout());
        for (var plate : dev.xkmc.youkaishomecoming.fabric.PlatedMeals.blocks()) BlockRenderLayerMap.INSTANCE.putBlock(plate, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), dev.xkmc.youkaishomecoming.fabric.FeastMeals.SURPRISE,
                dev.xkmc.youkaishomecoming.fabric.FeastMeals.CHEST, dev.xkmc.youkaishomecoming.fabric.FeastMeals.FLESH);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(CuisineBoard.ENTITY, CuisineBoardRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlock(FermentationTank.BLOCK, RenderType.cutout());
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(FermentationTank.ENTITY, FermentationTankRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(
                dev.xkmc.youkaishomecoming.fabric.WoodBasin.ENTITY, WoodBasinRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlock(dev.xkmc.youkaishomecoming.fabric.WineShelf.BLOCK, RenderType.cutout());
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(
                dev.xkmc.youkaishomecoming.fabric.WineShelf.ENTITY, WineShelfRenderer::new);
        DrunkView.register();
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), dev.xkmc.youkaishomecoming.fabric.KitchenRacks.INGREDIENT,
                dev.xkmc.youkaishomecoming.fabric.KitchenRacks.SAUCE);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(
                dev.xkmc.youkaishomecoming.fabric.KitchenRacks.INGREDIENT_ENTITY, KitchenRackRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(
                dev.xkmc.youkaishomecoming.fabric.KitchenRacks.SAUCE_ENTITY, KitchenRackRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(TunaModel.LAYER_LOCATION, TunaModel::createBodyLayer);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(LampreyModel.LAYER_LOCATION, LampreyModel::createBodyLayer);
        EntityRendererRegistry.register(dev.xkmc.youkaishomecoming.fabric.LampreyFishing.LAMPREY, LampreyRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(
                dev.xkmc.youkaishomecoming.fabric.TunaFishing.TUNA, TunaRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(
                dev.xkmc.youkaishomecoming.fabric.client.crab.CrabModel.LAYER_LOCATION,
                dev.xkmc.youkaishomecoming.fabric.client.crab.CrabModelData::createBodyLayer);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(
                dev.xkmc.youkaishomecoming.fabric.crab.CrabFishing.CRAB,
                dev.xkmc.youkaishomecoming.fabric.client.crab.CrabRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(
                dev.xkmc.youkaishomecoming.fabric.client.animals.deer.DeerModel.LAYER_LOCATION,
                dev.xkmc.youkaishomecoming.fabric.client.animals.deer.DeerModelData::createBodyLayer);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(dev.xkmc.youkaishomecoming.fabric.animals.GameAnimals.DEER,
                dev.xkmc.youkaishomecoming.fabric.client.animals.deer.DeerRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(
                dev.xkmc.youkaishomecoming.fabric.client.animals.boar.BoarModel.LAYER_LOCATION,
                dev.xkmc.youkaishomecoming.fabric.client.animals.boar.BoarModelData::createBodyLayer);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(dev.xkmc.youkaishomecoming.fabric.animals.GameAnimals.BOAR,
                dev.xkmc.youkaishomecoming.fabric.client.animals.boar.BoarRenderer::new);
        for (var block : dev.xkmc.youkaishomecoming.fabric.IronCookware.blocks()) BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.cutout());
        for (var entity : dev.xkmc.youkaishomecoming.fabric.IronCookware.entities()) {
            net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(entity, IronPotRenderer::new);
        }
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), MokaPot.BLOCK, MokaPot.KIT);
        MenuScreens.register(MokaPot.MENU, MokaScreen::new);
        MokaScreen.registerTooltips();
        for (var item : BuiltInRegistries.ITEM) {
            if (item instanceof LaserItem laser) {
                ColorProviderRegistry.ITEM.register((stack, layer) -> laser.colorLayer(layer), laser);
            }
        }
    }
}
