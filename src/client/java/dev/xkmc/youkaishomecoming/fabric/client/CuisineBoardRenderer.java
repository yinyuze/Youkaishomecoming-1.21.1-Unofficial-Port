package dev.xkmc.youkaishomecoming.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.youkaishomecoming.fabric.CuisineBoardEntity;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;

final class CuisineBoardRenderer implements BlockEntityRenderer<CuisineBoardEntity> {
    private static final List<String> BASE_MODELS = List.of("rice", "rice_double", "kelp", "sushi", "gunkan", "hosomaki",
            "futomaki", "california", "sushi_salmon", "sushi_cod", "sushi_tamagoyaki", "sushi_kelp", "gunkan_seagrass",
            "gunkan_nattou", "gunkan/top/roe/0", "hosomaki_sauce", "futomaki_sauce", "hosomaki_carrot_0", "hosomaki_beetroot_0",
            "roll_kelp_roll", "roll_shinnko_maki", "roll_egg_futomaki", "roll/kappa_maki", "roll/california",
            "roll/salmon_futomaki", "roll/rainbow_futomaki", "open_california/sauce/mayonnaise/0",
            "bamboo/base", "bamboo/rice", "bamboo/tutu_congee", "bamboo/soybean", "bamboo/soy_pork",
            "bamboo/rice_powder_pork_3", "bamboo/rice_powder_pork", "bamboo/carrot", "bamboo/carrot_mushroom",
            "bamboo/kaguya_hime_3", "bamboo/kaguya_hime_4", "bamboo/kaguya_hime", "sushi/top/flesh/0", "sushi/top/lamprey/0",
            "sushi/top/tuna/0", "sushi/top/otoro/0", "roll/tekka_maki", "california/sauce/soy_sauce/0",
            "california/cover/crab_roe/0");
    private static final List<String> FUTOMAKI_FILLINGS = List.of("cucumber", "carrot", "beetroot", "tamagoyaki", "imitation_crab", "salmon");
    private static final List<String> CALIFORNIA_FILLINGS = List.of("cucumber", "tamagoyaki", "imitation_crab");
    private static final TagKey<Item> SALMON = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:foods/raw_salmon"));
    private static final TagKey<Item> TUNA = TagKey.create(Registries.ITEM, YoukaisHomecoming.id("raw_tuna"));
    private static final TagKey<Item> CUCUMBER = TagKey.create(Registries.ITEM, YoukaisHomecoming.id("cucumber_slice"));
    private static final TagKey<Item> CARROT = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:vegetables/carrot"));
    private static final TagKey<Item> BEETROOT = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:vegetables/beetroot"));
    private final ItemRenderer items;

    CuisineBoardRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    static void registerModels() {
        var models = new ArrayList<>(BASE_MODELS);
        models.add(fillingModel("open_hosomaki", "cucumber", 0));
        models.add(fillingModel("open_hosomaki", "tuna", 0));
        addFillingModels(models, "open_futomaki", FUTOMAKI_FILLINGS, 5);
        addFillingModels(models, "open_california", CALIFORNIA_FILLINGS, 3);
        for (String topping : List.of("tuna", "otoro", "salmon", "cod")) {
            for (int slot = 0; slot < 3; slot++) models.add("california/top/" + topping + "/" + slot);
        }
        ModelLoadingPlugin.register(context -> context.addModels(models.stream().map(CuisineBoardRenderer::location).toList()));
    }

    private static void addFillingModels(List<String> models, String roll, List<String> fillings, int slots) {
        for (String filling : fillings) {
            for (int slot = 0; slot < slots; slot++) models.add(fillingModel(roll, filling, slot));
        }
    }

    private static String fillingModel(String roll, String filling, int slot) {
        return roll + "/ingredient/" + filling + "/" + slot;
    }

    private static ResourceLocation location(String name) {
        return YoukaisHomecoming.id("cuisine/" + name);
    }

    @Override
    public void render(CuisineBoardEntity board, float ticks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (board.stage() == CuisineBoardEntity.Stage.EMPTY || board.getLevel() == null) return;
        var client = Minecraft.getInstance();
        var models = (FabricBakedModelManager) client.getModelManager();
        var renderer = client.getBlockRenderer().getModelRenderer();
        var state = board.getBlockState();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
        pose.translate(-0.5, 0, -0.5);
        var buffer = buffers.getBuffer(RenderType.cutout());
        var parts = layers(board);
        for (String layer : parts) {
            var model = models.getModel(location(layer));
            renderer.renderModel(pose.last(), buffer, state, model, 1, 1, 1, light, overlay);
        }
        if (board.stage() == CuisineBoardEntity.Stage.ROLLED && parts.isEmpty() && !board.rolled().isEmpty()) {
            pose.translate(0.5, 0.12, 0.5);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(0.45F, 0.45F, 0.45F);
            items.renderStatic(board.rolled(), ItemDisplayContext.FIXED, light, overlay, pose, buffers,
                    board.getLevel(), (int) board.getBlockPos().asLong());
        }
        pose.popPose();
    }

    private static List<String> layers(CuisineBoardEntity board) {
        var used = board.ingredients();
        return switch (board.stage()) {
            case EMPTY -> List.of();
            case RICE -> List.of("rice");
            case RICE_DOUBLE -> List.of("rice_double");
            case KELP -> List.of("kelp");
            case BAMBOO -> List.of("bamboo/base");
            case BAMBOO_RICE -> List.of("bamboo/rice");
            case BAMBOO_CONGEE -> List.of("bamboo/tutu_congee");
            case BAMBOO_SOYBEAN -> List.of("bamboo/soybean");
            case BAMBOO_SOY_PORK -> List.of("bamboo/soy_pork");
            case BAMBOO_PORK_RICE -> List.of("bamboo/rice_powder_pork_3");
            case BAMBOO_PORK -> List.of("bamboo/rice_powder_pork");
            case BAMBOO_CARROT -> List.of("bamboo/carrot");
            case BAMBOO_CARROT_MUSHROOM -> List.of("bamboo/carrot_mushroom");
            case BAMBOO_CARROT_ONION -> List.of("bamboo/kaguya_hime_3");
            case BAMBOO_CARROT_RICE -> List.of("bamboo/kaguya_hime_4");
            case BAMBOO_KAGUYA -> List.of("bamboo/kaguya_hime");
            case CALIFORNIA -> openRoll(used, "california", "open_california", "open_california/sauce/mayonnaise/0", 3);
            case SUSHI -> {
                if (used.isEmpty()) yield List.of("sushi");
                String topping = used.getFirst().is(SALMON) ? "sushi_salmon"
                        : used.getFirst().is(TUNA) ? "sushi/top/tuna/0"
                        : item(used.getFirst(), "otoro") ? "sushi/top/otoro/0"
                        : item(used.getFirst(), "tamagoyaki") ? "sushi_tamagoyaki"
                        : item(used.getFirst(), "kabayaki") ? "sushi/top/lamprey/0"
                        : dev.xkmc.youkaishomecoming.fabric.FleshFoods.isFlesh(used.getFirst()) ? "sushi/top/flesh/0" : "sushi_cod";
                yield used.size() > 1 ? List.of("sushi", topping, "sushi_kelp") : List.of("sushi", topping);
            }
            case GUNKAN -> used.isEmpty() ? List.of("gunkan") : List.of("gunkan",
                    item(used.getFirst(), "roe") ? "gunkan/top/roe/0"
                            : used.getFirst().is(Items.SEAGRASS) ? "gunkan_seagrass" : "gunkan_nattou");
            case HOSOMAKI -> {
                if (used.isEmpty()) yield List.of("hosomaki");
                if (used.getFirst().is(Items.CARROT)) yield List.of("hosomaki", "hosomaki_carrot_0");
                if (used.size() == 1) yield List.of("hosomaki", "hosomaki_sauce");
                String filling = used.get(1).is(CUCUMBER) ? fillingModel("open_hosomaki", "cucumber", 0)
                        : used.get(1).is(TUNA) ? fillingModel("open_hosomaki", "tuna", 0) : "hosomaki_beetroot_0";
                yield List.of("hosomaki", "hosomaki_sauce", filling);
            }
            case FUTOMAKI -> openRoll(used, "futomaki", "open_futomaki", "futomaki_sauce", 5);
            case ROLLED -> {
                var stack = board.rolled();
                if (item(stack, "shinnko_maki")) yield List.of("roll_shinnko_maki");
                if (item(stack, "egg_futomaki")) yield List.of("roll_egg_futomaki");
                if (item(stack, "kappa_maki")) yield List.of("roll/kappa_maki");
                if (item(stack, "tekka_maki")) yield List.of("roll/tekka_maki");
                if (item(stack, "california_roll")) {
                    var layers = new ArrayList<>(List.of("roll/california"));
                    if (!used.isEmpty()) layers.add(item(used.getFirst(), "crab_roe") ? "california/cover/crab_roe/0"
                            : "california/sauce/soy_sauce/0");
                    for (int i = 1; i < used.size(); i++) {
                        var topping = used.get(i);
                        String name = topping.is(TUNA) ? "tuna" : item(topping, "otoro") ? "otoro"
                                : topping.is(SALMON) ? "salmon" : "cod";
                        layers.add("california/top/" + name + "/" + (i - 1));
                    }
                    yield layers;
                }
                if (item(stack, "volcano_roll")) yield List.of("roll/california", "california/sauce/soy_sauce/0",
                        "california/top/tuna/0", "california/top/otoro/1", "california/top/tuna/2");
                if (item(stack, "roe_california_roll")) yield List.of("roll/california", "california/cover/crab_roe/0");
                if (item(stack, "salmon_lover_roll")) yield List.of("roll/california", "california/cover/crab_roe/0",
                        "california/top/salmon/0", "california/top/salmon/1", "california/top/salmon/2");
                if (item(stack, "rainbow_roll")) yield List.of("roll/california", "california/cover/crab_roe/0",
                        "california/top/salmon/0", "california/top/cod/1", "california/top/tuna/2");
                if (item(stack, "salmon_futomaki")) yield List.of("roll/salmon_futomaki");
                if (item(stack, "rainbow_futomaki")) yield List.of("roll/rainbow_futomaki");
                if (BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(ResourceLocation.parse("farmersdelight:kelp_roll"))) {
                    yield List.of("roll_kelp_roll");
                }
                yield List.of();
            }
        };
    }

    private static List<String> openRoll(List<ItemStack> used, String base, String path, String sauce, int slots) {
        if (used.isEmpty()) return List.of(base);
        var parts = new ArrayList<>(List.of(base, sauce));
        for (int i = 1; i < used.size() && i <= slots; i++) {
            String filling = filling(used.get(i));
            if (filling != null) parts.add(fillingModel(path, filling, i - 1));
        }
        return parts;
    }

    private static String filling(ItemStack stack) {
        if (stack.is(CUCUMBER)) return "cucumber";
        if (stack.is(CARROT)) return "carrot";
        if (stack.is(BEETROOT)) return "beetroot";
        if (stack.is(SALMON)) return "salmon";
        if (item(stack, "tamagoyaki_slice")) return "tamagoyaki";
        if (item(stack, "imitation_crab")) return "imitation_crab";
        return null;
    }

    private static boolean item(ItemStack stack, String id) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(YoukaisHomecoming.id(id));
    }
}
