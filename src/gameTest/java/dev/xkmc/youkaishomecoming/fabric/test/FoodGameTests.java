package dev.xkmc.youkaishomecoming.fabric.test;

import dev.xkmc.youkaishomecoming.fabric.CondimentFlasks;
import dev.xkmc.youkaishomecoming.fabric.CuisineBoard;
import dev.xkmc.youkaishomecoming.fabric.CuisineBoardEntity;
import dev.xkmc.youkaishomecoming.fabric.FermentationTank;
import dev.xkmc.youkaishomecoming.fabric.FermentationTankEntity;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.fabric.DryingRackEntity;
import dev.xkmc.youkaishomecoming.fabric.Steamer;
import dev.xkmc.youkaishomecoming.fabric.SteamerEntity;
import dev.xkmc.youkaishomecoming.fabric.MokaEntity;
import dev.xkmc.youkaishomecoming.fabric.MokaPot;
import dev.xkmc.youkaishomecoming.fabric.DanmakuGraze;
import dev.xkmc.youkaishomecoming.fabric.Kettle;
import dev.xkmc.youkaishomecoming.fabric.KettleEntity;
import dev.xkmc.youkaishomecoming.fabric.KitchenFluid;
import dev.xkmc.youkaishomecoming.fabric.TeaGarden;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.List;

public final class FoodGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "cuisine")
    public void cuisineBoardPreparesAndCutsExistingKelpRolls(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(1, 2, 1);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        helper.setBlock(pos.below(), Blocks.OAK_PLANKS);
        helper.setBlock(pos, CuisineBoard.BLOCK);
        var board = (CuisineBoardEntity) level.getBlockEntity(helper.absolutePos(pos));
        helper.assertTrue(board.hints().size() == 3, "Empty board did not describe the three starting ingredients");
        var rice = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:cooked_rice"));
        var roll = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:kelp_roll"));
        var slice = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:kelp_roll_slice"));
        var knife = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:iron_knife"));
        useKitchenBlock(helper, player, pos, Items.DRIED_KELP.getDefaultInstance());
        useKitchenBlock(helper, player, pos, rice.getDefaultInstance());
        helper.assertTrue(board.hints().stream().anyMatch(ingredient -> ingredient.test(Items.CARROT.getDefaultInstance())),
                "The roll base did not suggest the first ingredient");
        useKitchenBlock(helper, player, pos, Items.CARROT.getDefaultInstance());
        helper.assertTrue(board.stage() == CuisineBoardEntity.Stage.HOSOMAKI && board.completed().isEmpty()
                && board.hints().size() == 1 && board.hints().getFirst().isEmpty(), "Roll was exposed before the empty-hand finishing step");
        var snapshot = board.saveWithoutMetadata(level.registryAccess());
        board.loadWithComponents(snapshot, level.registryAccess());
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        helper.assertTrue(board.completed().is(roll), "Empty-hand click did not finish the saved roll");
        var advancement = level.getServer().getAdvancements().get(YoukaisHomecoming.id("main/cuisine_board"));
        helper.assertTrue(advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone(),
                "Finishing a roll did not trigger Sushi Apprentice");
        var cutter = helper.makeMockPlayer(GameType.SURVIVAL);
        useKitchenBlock(helper, cutter, pos, knife.getDefaultInstance());
        helper.assertItemEntityCountIs(slice, pos, 2, 3);
        helper.assertTrue(board.stage() == CuisineBoardEntity.Stage.EMPTY && cutter.getMainHandItem().getDamageValue() == 1,
                "Cutting should clear the board and consume one durability");
        useKitchenBlock(helper, cutter, pos, roll.getDefaultInstance());
        useKitchenBlock(helper, cutter, pos, knife.getDefaultInstance());
        helper.assertItemEntityCountIs(slice, pos, 2, 6);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cuisine")
    public void cuisineBoardFollowsNigiriAndMixedRollOrder(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(1, 2, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var rice = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:cooked_rice"));
        var soy = item("soy_sauce_bottle");
        var tamago = item("tamagoyaki");
        var tamagoSlice = item("tamagoyaki_slice");
        helper.setBlock(pos, CuisineBoard.BLOCK);
        var board = (CuisineBoardEntity) level.getBlockEntity(helper.absolutePos(pos));
        useKitchenBlock(helper, player, pos, rice.getDefaultInstance());
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        useKitchenBlock(helper, player, pos, tamago.getDefaultInstance());
        helper.assertTrue(board.completed().isEmpty(), "Nigiri was available before the nori band");
        useKitchenBlock(helper, player, pos, Items.DRIED_KELP.getDefaultInstance());
        helper.assertTrue(board.completed().is(item("egg_nigiri")) && board.completed().getCount() == 2, "Wrong nigiri output");
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        helper.assertTrue(player.getInventory().contains(item("egg_nigiri").getDefaultInstance()) && board.completed().isEmpty(),
                "Taking nigiri did not hand it to the player and reset the board");
        var nigiri = item("egg_nigiri");
        useKitchenBlock(helper, player, pos, nigiri.getDefaultInstance());
        helper.assertTrue(board.stage() == CuisineBoardEntity.Stage.EMPTY && player.getMainHandItem().is(nigiri),
                "One nigiri should not be enough to restore its two-piece arrangement");
        useKitchenBlock(helper, player, pos, new ItemStack(nigiri, 2));
        helper.assertTrue(board.stage() == CuisineBoardEntity.Stage.SUSHI && board.ingredients().size() == 2
                        && board.completed().getCount() == 2 && player.getMainHandItem().isEmpty(),
                "Placing two nigiri did not restore the original rice, topping and kelp arrangement");
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        useKitchenBlock(helper, player, pos, Items.DRIED_KELP.getDefaultInstance());
        useKitchenBlock(helper, player, pos, rice.getDefaultInstance());
        useKitchenBlock(helper, player, pos, rice.getDefaultInstance());
        useKitchenBlock(helper, player, pos, tamagoSlice.getDefaultInstance());
        helper.assertTrue(board.ingredients().isEmpty() && player.getMainHandItem().is(tamagoSlice), "Ignored required sauce-first order");
        useKitchenBlock(helper, player, pos, soy.getDefaultInstance());
        helper.assertTrue(player.getInventory().contains(Items.GLASS_BOTTLE.getDefaultInstance()), "Sauce did not return its empty bottle");
        for (int i = 0; i < 3; i++) useKitchenBlock(helper, player, pos, tamagoSlice.getDefaultInstance());
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        helper.assertTrue(board.completed().is(item("egg_futomaki")), "Mixed recipe did not finish after three slices");
        var knife = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:iron_knife"));
        useKitchenBlock(helper, player, pos, knife.getDefaultInstance());
        helper.assertItemEntityCountIs(item("egg_futomaki_slice"), pos, 2, 6);
        useKitchenBlock(helper, player, pos, Items.DRIED_KELP.getDefaultInstance());
        useKitchenBlock(helper, player, pos, rice.getDefaultInstance());
        useKitchenBlock(helper, player, pos, soy.getDefaultInstance());
        useKitchenBlock(helper, player, pos, Items.BEETROOT.getDefaultInstance());
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        helper.assertTrue(board.completed().is(item("shinnko_maki")), "Vanilla beetroot did not complete the shinnko maki");
        useKitchenBlock(helper, player, pos, knife.getDefaultInstance());
        helper.assertItemEntityCountIs(item("shinnko_maki_slice"), pos, 2, 3);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "fermentation", timeoutTicks = 1900)
    public void fermentationBrewsSoySauceAndReturnsBottles(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(1, 2, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(pos, FermentationTank.BLOCK);
        var tank = (FermentationTankEntity) level.getBlockEntity(helper.absolutePos(pos));
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        helper.assertBlockProperty(pos, BlockStateProperties.OPEN, true);
        useKitchenBlock(helper, player, pos, Items.WATER_BUCKET.getDefaultInstance());
        helper.assertTrue(tank.tank().getAmount() == FluidConstants.BUCKET, "Bucket did not fill fermentation tank");
        for (int i = 0; i < 4; i++) useKitchenBlock(helper, player, pos, item("soybean").getDefaultInstance());
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(tank.progress() == 0, "Fermentation advanced with the lid open");
            useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
            helper.assertBlockProperty(pos, BlockStateProperties.OPEN, false);
        });
        helper.runAfterDelay(430, () -> {
            int progress = tank.progress();
            var saved = tank.saveWithoutMetadata(level.registryAccess());
            tank.loadWithComponents(saved, level.registryAccess());
            helper.assertTrue(progress > 395 && tank.progress() == progress
                    && tank.tank().getAmount() == FluidConstants.BUCKET && tank.inventory().getItem(3).is(item("soybean")),
                    "Fermentation reload lost water, progress, or inputs");
        });
        helper.runAfterDelay(1830, () -> {
            helper.assertBlockProperty(pos, BlockStateProperties.OPEN, true);
            var fluid = FluidVariant.of(BuiltInRegistries.FLUID.get(YoukaisHomecoming.id("soy_sauce")));
            helper.assertTrue(tank.tank().getResource().equals(fluid) && tank.tank().getAmount() == FluidConstants.BUCKET
                    && tank.inventory().isEmpty(), "Wrong soy fermentation result");
            useKitchenBlock(helper, player, pos, new ItemStack(Items.GLASS_BOTTLE, 2));
            var sauce = item("soy_sauce_bottle");
            helper.assertTrue(tank.tank().getAmount() == KitchenFluid.BOTTLE * 3 && player.getInventory().contains(sauce.getDefaultInstance()),
                    "Fermentation output did not accept a glass bottle");
            player.setItemInHand(InteractionHand.MAIN_HAND, sauce.getDefaultInstance());
            var bottle = ContainerItemContext.ofPlayerHand(player, InteractionHand.MAIN_HAND);
            try (var transaction = Transaction.openOuter()) {
                helper.assertTrue(bottle.find(FluidStorage.ITEM).extract(fluid, KitchenFluid.BOTTLE, transaction) == KitchenFluid.BOTTLE,
                        "Bottled soy sauce failed transfer extraction");
                transaction.commit();
            }
            helper.assertTrue(bottle.getItemVariant().isOf(Items.GLASS_BOTTLE), "Transfer did not restore the glass bottle");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "fermentation", timeoutTicks = 1860)
    public void fermentationMakesNattouWithStraw(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(1, 2, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(pos, FermentationTank.BLOCK);
        var tank = (FermentationTankEntity) level.getBlockEntity(helper.absolutePos(pos));
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        for (int i = 0; i < 6; i++) useKitchenBlock(helper, player, pos, item("soybean").getDefaultInstance());
        useKitchenBlock(helper, player, pos, BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:straw")).getDefaultInstance());
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        helper.runAfterDelay(1810, () -> {
            helper.assertBlockProperty(pos, BlockStateProperties.OPEN, true);
            helper.assertTrue(tank.inventory().countItem(item("nattou")) == 6 && tank.tank().isResourceBlank(),
                    "Nattou recipe did not leave six dry servings");
            player.setShiftKeyDown(true);
            useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
            helper.assertItemEntityCountIs(item("nattou"), pos.above(), 2, 6);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "condiments", timeoutTicks = 720)
    public void cookingPotMakesButterMayonnaiseAndImitationCrab(GameTestHelper helper) {
        var pos = new BlockPos(1, 2, 1);
        var level = helper.getLevel();
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("farmersdelight:cooking_pot"));
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, block);
        var pot = (vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity) level.getBlockEntity(helper.absolutePos(pos));
        var inv = pot.getInventory();
        inv.setStackInSlot(0, Items.MILK_BUCKET.getDefaultInstance());
        helper.runAfterDelay(220, () -> {
            var butter = inv.getStackInSlot(8);
            helper.assertTrue(butter.is(item("butter")) && butter.getCount() == 1, "Cooking pot did not make butter");
            inv.setStackInSlot(8, ItemStack.EMPTY);
            inv.setStackInSlot(0, butter);
            inv.setStackInSlot(1, Items.EGG.getDefaultInstance());
            inv.setStackInSlot(2, Items.SUGAR.getDefaultInstance());
            inv.setStackInSlot(7, new ItemStack(Items.GLASS_BOTTLE, 2));
        });
        helper.runAfterDelay(450, () -> {
            var mayo = inv.getStackInSlot(8);
            helper.assertTrue(mayo.is(item("mayonnaise_bottle")) && mayo.getCount() == 2 && inv.getStackInSlot(7).isEmpty(),
                    "Cooking pot did not serve two bottles of mayonnaise");
            inv.setStackInSlot(8, ItemStack.EMPTY);
            inv.setStackInSlot(0, Items.COD.getDefaultInstance());
            inv.setStackInSlot(1, Items.COD.getDefaultInstance());
            inv.setStackInSlot(2, Items.WHEAT.getDefaultInstance());
            inv.setStackInSlot(3, Items.WHEAT.getDefaultInstance());
            inv.setStackInSlot(4, Items.SUGAR.getDefaultInstance());
        });
        helper.runAfterDelay(680, () -> {
            var crab = inv.getStackInSlot(8);
            helper.assertTrue(crab.is(item("imitation_crab")) && crab.getCount() == 4,
                    "Cooking pot did not make four imitation crab servings");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "condiments")
    public void condimentFlaskTransfersAndUsesOneServing(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(1, 2, 1);
        var rice = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:cooked_rice"));
        var empty = item("sake_bottle");
        var flask = item("soy_sauce_flask");
        var sauce = item("soy_sauce_bottle");
        var soy = FluidVariant.of(BuiltInRegistries.FLUID.get(YoukaisHomecoming.id("soy_sauce")));
        var mayonnaise = FluidVariant.of(BuiltInRegistries.FLUID.get(YoukaisHomecoming.id("mayonnaise")));
        var emptyFlaskRecipe = level.getRecipeManager().byKey(YoukaisHomecoming.id("sake_bottle_from_glass_stonecutting")).orElseThrow();
        helper.assertTrue(emptyFlaskRecipe.value().getResultItem(level.registryAccess()).is(empty),
                "Flask cannot be obtained at the stonecutter");
        expectCraft(helper, 3, 2, List.of(empty.getDefaultInstance(), sauce.getDefaultInstance(), sauce.getDefaultInstance(),
                sauce.getDefaultInstance(), sauce.getDefaultInstance(), ItemStack.EMPTY), flask, 1);
        expectCraft(helper, 3, 2, List.of(empty.getDefaultInstance(), item("mayonnaise_bottle").getDefaultInstance(),
                item("mayonnaise_bottle").getDefaultInstance(), item("mayonnaise_bottle").getDefaultInstance(),
                item("mayonnaise_bottle").getDefaultInstance(), ItemStack.EMPTY), item("mayonnaise_flask"), 1);

        helper.setBlock(pos, CuisineBoard.BLOCK);
        useKitchenBlock(helper, player, pos, Items.DRIED_KELP.getDefaultInstance());
        useKitchenBlock(helper, player, pos, rice.getDefaultInstance());
        var before = flask.getDefaultInstance();
        useKitchenBlock(helper, player, pos, before);
        var usedFlask = player.getMainHandItem();
        var content = ContainerItemContext.withConstant(usedFlask).find(FluidStorage.ITEM);
        helper.assertTrue(usedFlask.is(flask) && content != null && content.iterator().next().getAmount() == FluidConstants.BUCKET - CondimentFlasks.SERVING,
                "A valid sauce application did not use exactly one serving");
        helper.assertTrue(!player.getInventory().contains(Items.GLASS_BOTTLE.getDefaultInstance()), "Flask made an extra glass bottle");
        useKitchenBlock(helper, player, pos, usedFlask);
        helper.assertTrue(ItemStack.matches(usedFlask, player.getMainHandItem()), "An incorrect second sauce application changed the flask");
        useKitchenBlock(helper, player, pos, Items.BEETROOT.getDefaultInstance());
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        var board = (CuisineBoardEntity) level.getBlockEntity(helper.absolutePos(pos));
        helper.assertTrue(board.completed().is(item("shinnko_maki")), "Flask sauce did not match the original sushi recipe");

        var restored = ItemStack.parse(level.registryAccess(), usedFlask.saveOptional(level.registryAccess())).orElseThrow();
        player.setItemInHand(InteractionHand.MAIN_HAND, restored);
        var context = ContainerItemContext.ofPlayerHand(player, InteractionHand.MAIN_HAND);
        var stored = context.find(FluidStorage.ITEM);
        try (var transaction = Transaction.openOuter()) {
            helper.assertTrue(stored.insert(mayonnaise, CondimentFlasks.SERVING, transaction) == 0, "Flask mixed two condiments");
            helper.assertTrue(stored.insert(soy, CondimentFlasks.SERVING, transaction) == CondimentFlasks.SERVING,
                    "A saved partial flask did not accept a refill of the same sauce");
        }
        helper.assertTrue(stored.iterator().next().getAmount() == FluidConstants.BUCKET - CondimentFlasks.SERVING,
                "An aborted transfer changed the flask");
        try (var transaction = Transaction.openOuter()) {
            helper.assertTrue(stored.extract(soy, FluidConstants.BUCKET, transaction) == FluidConstants.BUCKET - CondimentFlasks.SERVING,
                    "Could not drain exactly the stored amount");
            transaction.commit();
        }
        helper.assertTrue(context.getItemVariant().isOf(empty), "Draining a flask did not return the empty item");

        var refill = context.find(FluidStorage.ITEM);
        try (var transaction = Transaction.openOuter()) {
            helper.assertTrue(refill.insert(mayonnaise, FluidConstants.BUCKET, transaction) == FluidConstants.BUCKET, "Empty flask did not take mayonnaise");
            transaction.commit();
        }
        helper.assertTrue(context.getItemVariant().isOf(item("mayonnaise_flask")), "Filling a flask did not select the mayonnaise item");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "condiments")
    public void fullCondimentFlasksStackAndCanBePickedUp(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(1, 2, 1);
        var flask = item("mayonnaise_flask");
        var registered = BuiltInRegistries.BLOCK.get(YoukaisHomecoming.id("mayonnaise_flask"));
        helper.assertTrue(registered != Blocks.AIR, "Flasks have no placeable block");
        helper.setBlock(pos.below(), Blocks.OAK_PLANKS);
        helper.setBlock(pos, registered);
        for (int count = 2; count <= 4; count++) {
            useKitchenBlock(helper, player, pos, flask.getDefaultInstance());
            helper.assertTrue(level.getBlockState(helper.absolutePos(pos)).getValue(
                    (net.minecraft.world.level.block.state.properties.IntegerProperty) registered.getStateDefinition().getProperty("count")
            ) == count, "Clicking a same-sauce flask did not update the placed bottle count");
        }
        useKitchenBlock(helper, player, pos, item("soy_sauce_flask").getDefaultInstance());
        helper.assertTrue(!player.getMainHandItem().isEmpty(), "Different flasks merged");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var interaction = net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.invoker()
                .interact(player, level, InteractionHand.MAIN_HAND, helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(interaction.consumesAction() && player.getInventory().contains(flask.getDefaultInstance()),
                "Left-click did not return one displayed flask");
        helper.succeed();
    }


    @GameTest(template = EMPTY_STRUCTURE, batch = "cucumber", timeoutTicks = 100)
    public void cucumberClimbsTwoRopesAndRegrowsAfterHarvest(GameTestHelper helper) {
        var level = helper.getLevel();
        level.setDayTime(6000);
        var player = helper.makeMockServerPlayerInLevel();
        var survival = helper.makeMockPlayer(GameType.SURVIVAL);
        var plant = (CropBlock) block("cucumber");
        var seeds = item("cucumber_seeds");
        var fruit = item("cucumber");
        var rope = vectorwing.farmersdelight.common.registry.ModBlocks.ROPE.get();
        var soil = new BlockPos(1, 1, 1);
        var root = soil.above();
        var pos = helper.absolutePos(root);
        var rooted = (net.minecraft.world.level.block.state.properties.BooleanProperty) plant.getStateDefinition().getProperty("rooted");
        var roped = (net.minecraft.world.level.block.state.properties.BooleanProperty) plant.getStateDefinition().getProperty("ropelogged");
        var taiga = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.TAIGA).value();
        var features = taiga.getGenerationSettings().features().get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal());
        helper.assertTrue(features.stream().anyMatch(feature -> feature.is(YoukaisHomecoming.id("cucumber"))),
                "Wild cucumbers are missing from taiga generation");
        var wild = root.east();
        helper.setBlock(wild.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(wild, block("wild_cucumber"));
        level.destroyBlock(helper.absolutePos(wild), true);
        helper.assertItemEntityPresent(fruit, wild, 1);
        expectCraft(helper, 1, 1, List.of(fruit.getDefaultInstance()), seeds, 1);

        helper.setBlock(soil, Blocks.GRASS_BLOCK);
        plant(helper, survival, soil, seeds);
        helper.assertBlockPresent(Blocks.AIR, root);
        helper.setBlock(soil, Blocks.FARMLAND);
        plant(helper, player, soil, seeds);
        helper.assertBlockProperty(root, rooted, true);
        var planted = level.getServer().getAdvancements().get(YoukaisHomecoming.id("main/cucumber"));
        helper.assertTrue(planted != null && player.getAdvancements().getOrStartProgress(planted).isDone(),
                "Planting did not trigger the cucumber advancement");

        useKitchenBlock(helper, survival, root, new ItemStack(rope, 2));
        helper.assertBlockProperty(root, roped, true);
        helper.assertTrue(survival.getMainHandItem().getCount() == 1, "Logging a rope did not consume exactly one rope");
        for (int layer = 1; layer <= 3; layer++) helper.setBlock(root.above(layer), rope);
        var random = net.minecraft.util.RandomSource.create(42);
        for (int layer = 0; layer <= 2; layer++) {
            var at = pos.above(layer);
            helper.assertBlockPresent(plant, root.above(layer));
            if (layer > 0) helper.assertBlockProperty(root.above(layer), rooted, false);
            for (int attempt = 0; attempt < 40; attempt++) {
                var state = level.getBlockState(at);
                if (plant.isMaxAge(state)) state.randomTick(level, at, random);
                else plant.performBonemeal(level, random, at, state);
            }
            helper.assertBlockProperty(root.above(layer), CropBlock.AGE, 7);
            helper.assertBlockProperty(root.above(layer), roped, true);
        }
        helper.assertBlockPresent(rope, root.above(3));
        useKitchenBlock(helper, player, root.above(2), ItemStack.EMPTY);
        helper.assertBlockProperty(root.above(2), CropBlock.AGE, 4);
        helper.assertBlockProperty(root.above(), CropBlock.AGE, 7);
        var top = level.getServer().getAdvancements().get(YoukaisHomecoming.id("main/cucumber_top"));
        helper.assertTrue(top != null && player.getAdvancements().getOrStartProgress(top).isDone(),
                "Harvesting the highest layer did not trigger the top harvest advancement");
        helper.assertItemEntityPresent(fruit, root.above(2), 1);

        var oldRoot = level.getBlockState(pos);
        level.removeBlock(pos, false);
        plant.playerDestroy(level, survival, pos, oldRoot, null, ItemStack.EMPTY);
        helper.assertBlockPresent(rope, root);
        helper.runAfterDelay(5, () -> {
            helper.assertBlockPresent(rope, root.above());
            helper.assertBlockPresent(rope, root.above(2));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cucumber")
    public void establishedCucumberKeepsDryFarmland(GameTestHelper helper) {
        var level = helper.getLevel();
        var soil = new BlockPos(1, 1, 1);
        var root = soil.above();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var crop = (CropBlock) block("cucumber");
        var rope = vectorwing.farmersdelight.common.registry.ModBlocks.ROPE.get();
        var roped = (net.minecraft.world.level.block.state.properties.BooleanProperty) crop.getStateDefinition().getProperty("ropelogged");
        helper.setBlock(soil, Blocks.FARMLAND);
        plant(helper, player, soil, item("cucumber_seeds"));
        helper.setBlock(root, crop.getStateForAge(4));
        useKitchenBlock(helper, player, root, rope.asItem().getDefaultInstance());
        helper.setBlock(root.above(), rope);
        var pos = helper.absolutePos(root);
        var random = net.minecraft.util.RandomSource.create(42);
        for (int attempts = 0; attempts < 40 && level.getBlockState(pos.above()).is(rope); attempts++) {
            crop.performBonemeal(level, random, pos, level.getBlockState(pos));
        }
        helper.assertBlockProperty(root.above(), roped, true);
        var farmland = helper.absolutePos(soil);
        level.getBlockState(farmland).randomTick(level, farmland, random);
        helper.runAfterDelay(5, () -> {
            helper.assertBlockPresent(Blocks.FARMLAND, soil);
            helper.assertBlockProperty(root, roped, true);
            helper.assertBlockProperty(root.above(), roped, true);
            helper.assertItemEntityNotPresent(item("cucumber_seeds"), root, 2);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cucumber")
    public void cucumberSlicesMakeFourSushiRolls(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        var kitchen = new BlockPos(1, 2, 1);
        helper.setBlock(kitchen.below(), Blocks.OAK_PLANKS);
        helper.setBlock(kitchen, vectorwing.farmersdelight.common.registry.ModBlocks.CUTTING_BOARD.get());
        var knife = vectorwing.farmersdelight.common.registry.ModItems.IRON_KNIFE.get();
        cut(helper, player, kitchen, item("cucumber"), knife);
        helper.assertItemEntityCountIs(item("cucumber_slice"), kitchen, 2, 2);
        helper.setBlock(kitchen, CuisineBoard.BLOCK);
        var board = (CuisineBoardEntity) level.getBlockEntity(helper.absolutePos(kitchen));
        var kelp = Items.DRIED_KELP;
        var rice = vectorwing.farmersdelight.common.registry.ModItems.COOKED_RICE.get();
        var cucumber = item("cucumber_slice");
        var soy = item("soy_sauce_bottle");
        var crab = item("imitation_crab");
        var egg = item("tamagoyaki_slice");
        var recipes = List.of(
                List.of(kelp, rice, soy, cucumber),
                List.of(kelp, rice, rice, soy, Items.SALMON, crab, Items.CARROT, cucumber),
                List.of(kelp, rice, rice, soy, crab, Items.SALMON, Items.BEETROOT, egg, cucumber),
                List.of(rice, rice, kelp, item("mayonnaise_bottle"), egg, crab, cucumber));
        var rolls = List.of("kappa_maki", "salmon_futomaki", "rainbow_futomaki", "california_roll");
        int[] wholeHunger = {12, 20, 24, 20};
        int[] slicedHunger = {6, 5, 6, 5};
        int[] saturationTicks = {26, 70, 88, 64};
        for (int i = 0; i < rolls.size(); i++) {
            var name = rolls.get(i);
            var whole = item(name);
            var sliced = item(name + "_slice");
            for (var ingredient : recipes.get(i)) useKitchenBlock(helper, player, kitchen, ingredient.getDefaultInstance());
            helper.assertTrue(board.hints().size() == 1 && board.hints().getFirst().isEmpty(), "Missing finish hint for " + name);
            useKitchenBlock(helper, player, kitchen, ItemStack.EMPTY);
            helper.assertTrue(board.completed().is(whole), "Unexpected result for " + name + ": " + board.completed());
            var food = whole.getDefaultInstance().get(DataComponents.FOOD);
            var slice = sliced.getDefaultInstance().get(DataComponents.FOOD);
            helper.assertTrue(food.nutrition() == wholeHunger[i] && slice.nutrition() == slicedHunger[i]
                            && slice.eatSeconds() < food.eatSeconds() && slice.effects().isEmpty(),
                    "Food values or eating speed changed for " + name);
            int duration = saturationTicks[i];
            helper.assertTrue(food.effects().stream().anyMatch(e -> e.effect().is(MobEffects.SATURATION)
                    && e.effect().getDuration() == duration), "Whole-roll saturation duration changed for " + name);
            useKitchenBlock(helper, player, kitchen, knife.getDefaultInstance());
            helper.assertItemEntityCountIs(sliced, kitchen, 2, i == 0 ? 3 : 6);
            helper.assertTrue(board.stage() == CuisineBoardEntity.Stage.EMPTY, "Cutting left food on the board");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cucumber")
    public void shortBasketStoresProduceWithoutLosingCount(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(1, 2, 1);
        var empty = block("short_basket");
        var fruit = item("cucumber");
        var full = block("cucumber_basket");
        var count = (net.minecraft.world.level.block.state.properties.IntegerProperty) full.getStateDefinition().getProperty("count");
        helper.setBlock(pos, empty.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        var canvas = vectorwing.farmersdelight.common.registry.ModItems.CANVAS.get();
        expectCraft(helper, 3, 2, List.of(Items.BAMBOO.getDefaultInstance(), ItemStack.EMPTY, Items.BAMBOO.getDefaultInstance(),
                canvas.getDefaultInstance(), canvas.getDefaultInstance(), canvas.getDefaultInstance()), empty.asItem(), 1);
        for (int i = 1; i <= 11; i++) {
            useKitchenBlock(helper, player, pos, fruit.getDefaultInstance());
            helper.assertBlockProperty(pos, count, i);
        }
        useKitchenBlock(helper, player, pos, fruit.getDefaultInstance());
        helper.assertTrue(player.getMainHandItem().is(fruit), "Full basket accepted another crop");
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        helper.assertBlockProperty(pos, count, 10);
        helper.assertBlockProperty(pos, BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        helper.assertItemEntityCountIs(fruit, pos, 2, 10);
        helper.assertItemEntityCountIs(empty.asItem(), pos, 2, 1);
        helper.succeed();
    }



    @GameTest(template = EMPTY_STRUCTURE, batch = "bamboo_meals", timeoutTicks = 270)
    public void bambooCongeeMovesFromCuisineBoardToSteamerAndCanBeServed(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var boardPos = new BlockPos(1, 2, 1);
        var potPos = new BlockPos(2, 2, 1);
        var serving = new BlockPos(1, 2, 2);
        var cookingPos = new BlockPos(2, 2, 2);
        var rice = vectorwing.farmersdelight.common.registry.ModItems.RICE.get();
        var raw = item("raw_tutu_congee");
        var cooked = item("tutu_congee");
        helper.setBlock(boardPos, CuisineBoard.BLOCK);
        var board = (CuisineBoardEntity) level.getBlockEntity(helper.absolutePos(boardPos));
        useKitchenBlock(helper, player, boardPos, Items.BAMBOO.getDefaultInstance());
        helper.assertTrue(board.stage() == CuisineBoardEntity.Stage.BAMBOO && board.hints().getFirst().test(rice.getDefaultInstance()),
                "Bamboo stage must suggest the raw rice");
        useKitchenBlock(helper, player, boardPos, rice.getDefaultInstance());
        helper.assertTrue(board.stage() == CuisineBoardEntity.Stage.BAMBOO_RICE && board.completed().isEmpty()
                && board.hints().getFirst().isEmpty(), "Rice must be pressed into the bamboo before taking it");
        var serialized = board.saveWithoutMetadata(level.registryAccess());
        board.loadWithComponents(serialized, level.registryAccess());
        useKitchenBlock(helper, player, boardPos, ItemStack.EMPTY);
        helper.assertTrue(board.completed().is(raw), "Empty hand did not finish the raw bamboo congee");
        useKitchenBlock(helper, player, boardPos, ItemStack.EMPTY);
        helper.assertTrue(player.getInventory().contains(raw.getDefaultInstance()), "Could not retrieve the raw congee");
        useKitchenBlock(helper, player, boardPos, raw.getDefaultInstance());
        helper.assertTrue(board.completed().is(raw) && !player.getInventory().contains(Items.BAMBOO.getDefaultInstance()),
                "Placing the raw congee back returned an extra bamboo");
        useKitchenBlock(helper, player, boardPos, ItemStack.EMPTY);
        helper.setBlock(cookingPos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(cookingPos, vectorwing.farmersdelight.common.registry.ModBlocks.COOKING_POT.get());
        var cooking = (vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity)
                level.getBlockEntity(helper.absolutePos(cookingPos));
        cooking.getInventory().setStackInSlot(0, rice.getDefaultInstance());
        cooking.getInventory().setStackInSlot(1, Items.BAMBOO.getDefaultInstance());
        helper.setBlock(potPos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(potPos, Steamer.POT);
        useSteamer(helper, player, potPos, Items.WATER_BUCKET.getDefaultInstance());
        useSteamer(helper, player, potPos, Steamer.RACK.asItem().getDefaultInstance());
        useSteamer(helper, player, potPos, raw.getDefaultInstance());
        helper.assertTrue(steamer(helper, potPos).item(0, 0).is(raw), "Whole dish did not occupy the first rack slot");
        useSteamer(helper, player, potPos, Items.POTATO.getDefaultInstance());
        helper.assertTrue(player.getMainHandItem().is(Items.POTATO) && steamer(helper, potPos).item(0, 1).isEmpty(),
                "A whole dish must reserve its rack");
        useSteamer(helper, player, potPos, Steamer.LID.asItem().getDefaultInstance());
        var vessel = steamer(helper, potPos);
        helper.assertTrue(vessel.diagnostic() == null, "Congee steamer setup: " + vessel.diagnostic());
        helper.runAfterDelay(220, () -> {
            helper.assertTrue(cooking.getMeal().is(cooked), "The Farmer's Delight cooking pot did not make congee");
            var bambooServing = Items.BAMBOO.getDefaultInstance();
            helper.assertTrue(cooking.useHeldItemOnMeal(bambooServing).is(cooked) && bambooServing.isEmpty(),
                    "The cooking pot did not serve the congee into bamboo");
            helper.assertTrue(vessel.item(0, 0).is(cooked), "Steam did not cook the raw congee: "
                    + vessel.saveWithoutMetadata(level.registryAccess()));
            useSteamer(helper, player, potPos, ItemStack.EMPTY);
            useSteamer(helper, player, potPos, ItemStack.EMPTY);
            helper.assertTrue(player.getInventory().contains(cooked.getDefaultInstance()), "Cooked congee could not be taken");

            player.getFoodData().setFoodLevel(10);
            var carried = cooked.getDefaultInstance().finishUsingItem(level, player);
            var comfort = vectorwing.farmersdelight.common.registry.ModEffects.COMFORT;
            helper.assertTrue(carried.is(Items.BAMBOO) && player.getFoodData().getFoodLevel() == 18
                    && player.getEffect(comfort) != null && player.getEffect(comfort).getDuration() == 1200,
                    "Eating cooked congee must restore eight hunger, give comfort and return bamboo");

            helper.setBlock(serving.below(), Blocks.OAK_PLANKS);
            plant(helper, player, serving.below(), cooked);
            helper.assertBlockPresent(Blocks.AIR, serving);
            player.setShiftKeyDown(true);
            plant(helper, player, serving.below(), cooked);
            player.setShiftKeyDown(false);
            helper.assertBlockPresent(block("tutu_congee"), serving);
            player.getFoodData().setFoodLevel(10);
            useKitchenBlock(helper, player, serving, ItemStack.EMPTY);
            helper.assertBlockPresent(block("bamboo_bowl"), serving);
            helper.assertTrue(player.getFoodData().getFoodLevel() == 18, "Eating from the placed bowl did not restore hunger");
            var picked = AttackBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND,
                    helper.absolutePos(serving), Direction.UP);
            helper.assertTrue(picked.consumesAction() && player.getInventory().contains(Items.BAMBOO.getDefaultInstance()),
                    "Left-clicking the empty bowl did not reclaim bamboo");
            helper.assertBlockPresent(Blocks.AIR, serving);
            helper.succeed();
        });
    }



    @GameTest(template = EMPTY_STRUCTURE, batch = "bamboo_meals", timeoutTicks = 270)
    public void ricePowderPorkUsesSoyPorkAndRice(GameTestHelper helper) {
        checkBambooMeal(helper, "rice_powder_pork", List.of(item("soybean"), Items.PORKCHOP,
                        vectorwing.farmersdelight.common.registry.ModItems.RICE.get()),
                List.of("farmersdelight:nourishment", "farmersdelight:comfort"), List.of(3000, 6000));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "grape_harvest_advancement")
    public void bestBunchRequiresHarvestingRipeHangingFruit(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var advancement = player.server.getAdvancements().get(YoukaisHomecoming.id("main/grape_harvest"));
        helper.assertTrue(advancement != null, "The Best Bunch advancement is missing");
        var progress = player.getAdvancements().getOrStartProgress(advancement);
        var blacklist = net.minecraft.tags.TagKey.create(Registries.BLOCK,
                ResourceLocation.fromNamespaceAndPath("ftbultimine", "single_crop_harvesting_blacklist"));
        var centerPos = new BlockPos(2, 4, 2);
        var branchPos = centerPos.east();
        var fruitPos = branchPos.below();
        for (String name : List.of("red_grape", "black_grape", "white_grape")) {
            var center = block(name + "_vines");
            var branch = block(name + "_branches");
            var fruit = block(name + "_fruits");
            var vineAge = (net.minecraft.world.level.block.state.properties.IntegerProperty) branch.getStateDefinition().getProperty("age");
            var fruitAge = (net.minecraft.world.level.block.state.properties.IntegerProperty) fruit.getStateDefinition().getProperty("age");
            var ripeCenter = center.defaultBlockState().setValue(vineAge, 9);
            var ripeBranch = branch.defaultBlockState().setValue(vineAge, 9);
            var ripeFruit = fruit.defaultBlockState().setValue(fruitAge, 9);
            helper.assertTrue(ripeCenter.is(blacklist) && ripeBranch.is(blacklist) && ripeFruit.is(blacklist),
                    "Ultimine must defer the single-crop harvest for " + name);

            helper.setBlock(centerPos, ripeCenter);
            useKitchenBlock(helper, player, centerPos, ItemStack.EMPTY);
            helper.assertBlockProperty(centerPos, vineAge, 6);
            helper.assertTrue(!progress.isDone(), "Picking a center vine should not award The Best Bunch");
            helper.setBlock(branchPos, ripeBranch);
            useKitchenBlock(helper, player, branchPos, ItemStack.EMPTY);
            helper.assertBlockProperty(branchPos, vineAge, 6);
            helper.assertTrue(!progress.isDone(), "Picking a branch with no fruit should not award The Best Bunch");

            helper.setBlock(fruitPos, ripeFruit.setValue(fruitAge, 8));
            useKitchenBlock(helper, player, fruitPos, ItemStack.EMPTY);
            helper.assertBlockProperty(fruitPos, fruitAge, 8);
            helper.assertTrue(!progress.isDone(), "Picking unripe fruit should not award The Best Bunch");

            helper.setBlock(fruitPos, ripeFruit);
            useKitchenBlock(helper, player, fruitPos, ItemStack.EMPTY);
            helper.assertBlockProperty(fruitPos, fruitAge, 6);
            helper.assertTrue(progress.isDone(), "Picking ripe hanging fruit should award The Best Bunch for " + name);
            player.getAdvancements().revoke(advancement, "0");

            helper.setBlock(branchPos, ripeBranch);
            helper.setBlock(fruitPos, ripeFruit);
            useKitchenBlock(helper, player, branchPos, ItemStack.EMPTY);
            helper.assertBlockProperty(fruitPos, fruitAge, 6);
            helper.assertTrue(progress.isDone(), "Picking a branch that also harvests its ripe hanging fruit should award The Best Bunch");
            player.getAdvancements().revoke(advancement, "0");
            helper.setBlock(fruitPos, Blocks.AIR);
        }
        level.getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "grapes")
    public void redGrapesGrowAndPress(GameTestHelper helper) { checkGrapes(helper, "red"); }

    @GameTest(template = EMPTY_STRUCTURE, batch = "grapes")
    public void blackGrapesGrowAndPress(GameTestHelper helper) { checkGrapes(helper, "black"); }

    @GameTest(template = EMPTY_STRUCTURE, batch = "grapes")
    public void whiteGrapesGrowAndPress(GameTestHelper helper) { checkGrapes(helper, "white"); }

    private static void checkGrapes(GameTestHelper helper, String color) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        String name = color + "_grape";
        var root = new BlockPos(1, 2, 1);
        var trunk = helper.absolutePos(root);
        var vine = root.above();
        var branch = vine.east();
        var basinPos = new BlockPos(3, 2, 1);
        var crop = block(name);
        var seed = item(name + "_seeds");
        var grape = item(name);
        var rope = vectorwing.farmersdelight.common.registry.ModBlocks.ROPE.get();
        var age = (net.minecraft.world.level.block.state.properties.IntegerProperty) crop.getStateDefinition().getProperty("age");
        var rooted = (net.minecraft.world.level.block.state.properties.BooleanProperty) crop.getStateDefinition().getProperty("rooted");
        helper.setBlock(root.below(), Blocks.FARMLAND);
        plant(helper, player, root.below(), seed);
        helper.assertBlockPresent(crop, root);
        var plant = (net.minecraft.world.level.block.BonemealableBlock) crop;
        for (int i = 0; i < 4; i++) plant.performBonemeal(level, level.random, trunk, level.getBlockState(trunk));
        helper.assertBlockProperty(root, age, 1);
        useKitchenBlock(helper, player, root, rope.asItem().getDefaultInstance());
        helper.setBlock(vine, rope);
        for (int i = 1; i < 9; i++) plant.performBonemeal(level, level.random, trunk, level.getBlockState(trunk));
        helper.assertBlockProperty(root, age, 9);
        helper.assertBlockProperty(vine, rooted, false);
        useKitchenBlock(helper, player, vine, ItemStack.EMPTY);
        helper.assertBlockProperty(root, age, 6);
        helper.assertBlockProperty(vine, age, 6);
        helper.assertItemEntityPresent(grape, root, 2);
        var harvestAdvancement = player.server.getAdvancements().get(YoukaisHomecoming.id("main/grape_harvest"));
        helper.assertTrue(harvestAdvancement != null && !player.getAdvancements().getOrStartProgress(harvestAdvancement).isDone(),
                "Picking an unpruned crop should not award The Best Bunch");
        var shears = Items.SHEARS.getDefaultInstance();
        useKitchenBlock(helper, player, vine, shears);
        helper.assertTrue(shears.getDamageValue() == 1, "Pruning did not wear the shears");
        var trunkBlock = block(name + "_trunk");
        helper.assertBlockPresent(trunkBlock, root);
        helper.assertBlockPresent(rope, vine);
        helper.assertBlockPresent(Blocks.DIRT, root.below());
        helper.setBlock(branch, rope);
        var grower = (net.minecraft.world.level.block.BonemealableBlock) trunkBlock;
        grower.performBonemeal(level, level.random, trunk, level.getBlockState(trunk));
        grower.performBonemeal(level, level.random, trunk, level.getBlockState(trunk));
        helper.assertBlockPresent(block(name + "_vines"), vine);
        var branchBlock = block(name + "_branches");
        helper.assertBlockPresent(branchBlock, branch);
        var branchAge = (net.minecraft.world.level.block.state.properties.IntegerProperty) branchBlock.getStateDefinition().getProperty("age");
        var branchAbsolute = helper.absolutePos(branch);
        level.setBlock(branchAbsolute, level.getBlockState(branchAbsolute).setValue(branchAge, 8), Block.UPDATE_CLIENTS);
        var fruit = block(name + "_fruits");
        var fruitAge = (net.minecraft.world.level.block.state.properties.IntegerProperty) fruit.getStateDefinition().getProperty("age");
        var random = new net.minecraft.world.level.levelgen.LegacyRandomSource(0) {
            @Override public int nextInt(int bound) { return 0; }
        };
        for (int i = 0; i < 30; i++) {
            grower.performBonemeal(level, random, trunk, level.getBlockState(trunk));
            if (level.getBlockState(branchAbsolute).getValue(branchAge) == 9
                    && level.getBlockState(branchAbsolute.below()).is(fruit)) break;
        }
        helper.assertBlockPresent(fruit, branch.below());
        level.setBlock(branchAbsolute.below(), level.getBlockState(branchAbsolute.below()).setValue(fruitAge, 9), Block.UPDATE_CLIENTS);
        useKitchenBlock(helper, player, branch.below(), ItemStack.EMPTY);
        helper.assertBlockProperty(branch.below(), fruitAge, 6);
        helper.assertBlockProperty(branch, branchAge, 6);
        helper.assertTrue(player.getAdvancements().getOrStartProgress(harvestAdvancement).isDone(),
                "Picking the hanging fruit should award The Best Bunch");

        var basinBlock = dev.xkmc.youkaishomecoming.fabric.WoodBasin.BLOCK;
        helper.setBlock(basinPos, basinBlock);
        var absolute = helper.absolutePos(basinPos);
        var basin = (dev.xkmc.youkaishomecoming.fabric.WoodBasinEntity) level.getBlockEntity(absolute);
        for (int i = 0; i < 10; i++) {
            useKitchenBlock(helper, player, basinPos, grape.getDefaultInstance());
            basinBlock.fallOn(level, level.getBlockState(absolute), absolute, player, 0.5F);
        }
        helper.assertTrue(basin.inventory().isEmpty() && basin.tank().getAmount() == FluidConstants.BUCKET / 2, "Basin did not press 50 mB per grape");
        useKitchenBlock(helper, player, basinPos, grape.getDefaultInstance());
        basinBlock.fallOn(level, level.getBlockState(absolute), absolute, player, 0.5F);
        helper.assertTrue(basin.inventory().getItem(0).getCount() == 1, "Full basin consumed another grape");
        basin.loadWithComponents(basin.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
        var juice = item(name + "_juice");
        var fluid = FluidVariant.of(BuiltInRegistries.FLUID.get(YoukaisHomecoming.id(name + "_juice")));
        helper.assertTrue(basin.tank().getResource().equals(fluid) && basin.tank().getAmount() == FluidConstants.BUCKET / 2
                && basin.inventory().getItem(0).is(grape), "Basin lost input or fluid on reload");
        useKitchenBlock(helper, player, basinPos, new ItemStack(Items.GLASS_BOTTLE, 2));
        helper.assertTrue(player.getInventory().contains(juice.getDefaultInstance()) && basin.tank().getAmount() == KitchenFluid.BOTTLE,
                "Basin did not fill a bottle");
        var sided = FluidStorage.SIDED.find(level, absolute, Direction.DOWN);
        try (var tx = Transaction.openOuter()) {
            helper.assertTrue(sided != null && sided.extract(fluid, KitchenFluid.BOTTLE, tx) == KitchenFluid.BOTTLE,
                    "Basin did not expose its output to fluid pipes");
        }
        helper.assertTrue(basin.tank().getAmount() == KitchenFluid.BOTTLE, "Aborted pipe extraction lost fluid");
        helper.assertTrue(juice.getDefaultInstance().finishUsingItem(level, player).is(Items.GLASS_BOTTLE), "Juice did not return its glass bottle");
        level.getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bamboo_meals", timeoutTicks = 270)
    public void kaguyaHimeUsesCarrotMushroomOnionAndRice(GameTestHelper helper) {
        checkBambooMeal(helper, "kaguya_hime", List.of(Items.CARROT, Items.BROWN_MUSHROOM,
                        vectorwing.farmersdelight.common.registry.ModItems.ONION.get(),
                        vectorwing.farmersdelight.common.registry.ModItems.RICE.get()),
                List.of("farmersdelight:comfort", "youkaishomecoming:smoothing"), List.of(3000, 3000));
    }

    private static void checkBambooMeal(GameTestHelper helper, String name, List<Item> inputs,
                                        List<String> effects, List<Integer> durations) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var boardPos = new BlockPos(1, 2, 1);
        var potPos = new BlockPos(2, 2, 1);
        var raw = item("raw_" + name);
        var cooked = item(name);
        helper.setBlock(boardPos, CuisineBoard.BLOCK);
        var board = (CuisineBoardEntity) level.getBlockEntity(helper.absolutePos(boardPos));
        useKitchenBlock(helper, player, boardPos, Items.BAMBOO.getDefaultInstance());
        for (var input : inputs) {
            helper.assertTrue(board.hints().stream().anyMatch(hint -> hint.test(input.getDefaultInstance())), "Wrong hint for " + input);
            var wrong = Items.DIAMOND.getDefaultInstance();
            useKitchenBlock(helper, player, boardPos, wrong);
            helper.assertTrue(!wrong.isEmpty() && board.completed().isEmpty(), "Incorrect ingredient changed the dish");
            var stack = input.getDefaultInstance();
            useKitchenBlock(helper, player, boardPos, stack);
            helper.assertTrue(stack.isEmpty() && board.completed().isEmpty(), "Failed to consume " + input);
        }
        board.loadWithComponents(board.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
        useKitchenBlock(helper, player, boardPos, ItemStack.EMPTY);
        helper.assertTrue(board.completed().is(raw), "Could not close " + name);
        useKitchenBlock(helper, player, boardPos, ItemStack.EMPTY);
        helper.assertTrue(player.getInventory().contains(raw.getDefaultInstance()), "Could not take the uncooked dish");
        useKitchenBlock(helper, player, boardPos, raw.getDefaultInstance());
        helper.assertTrue(board.completed().is(raw) && !player.getInventory().contains(Items.BAMBOO.getDefaultInstance()),
                "Putting raw dish back duplicated its container");
        helper.setBlock(potPos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(potPos, Steamer.POT);
        useSteamer(helper, player, potPos, Items.WATER_BUCKET.getDefaultInstance());
        useSteamer(helper, player, potPos, Steamer.RACK.asItem().getDefaultInstance());
        useSteamer(helper, player, potPos, raw.getDefaultInstance());
        useSteamer(helper, player, potPos, Items.POTATO.getDefaultInstance());
        helper.assertTrue(player.getMainHandItem().is(Items.POTATO), "Dish did not reserve the rack");
        useSteamer(helper, player, potPos, Steamer.LID.asItem().getDefaultInstance());
        helper.runAfterDelay(220, () -> {
            helper.assertTrue(steamer(helper, potPos).item(0, 0).is(cooked), "Steam did not finish " + name);
            player.getFoodData().setFoodLevel(2);
            helper.assertTrue(cooked.getDefaultInstance().finishUsingItem(level, player).is(Items.BAMBOO)
                    && player.getFoodData().getFoodLevel() == 16, "Wrong hunger or leftover container");
            for (int i = 0; i < effects.size(); i++) {
                var type = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(effects.get(i))).orElseThrow();
                var effect = player.getEffect(type);
                helper.assertTrue(effect != null && effect.getDuration() == durations.get(i), "Wrong food effect " + effects.get(i));
            }
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cooked_foods", timeoutTicks = 270)
    public void misoSoupUsesTheCookingPotAndServesInWood(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var cookingPos = new BlockPos(1, 2, 1);
        var servingPos = new BlockPos(2, 2, 1);
        var soup = item("miso_soup");
        helper.setBlock(cookingPos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(cookingPos, vectorwing.farmersdelight.common.registry.ModBlocks.COOKING_POT.get());
        var pot = (vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity)
                level.getBlockEntity(helper.absolutePos(cookingPos));
        var ingredients = List.of(item("tofu"), item("soybean"), Items.DRIED_KELP, Items.BROWN_MUSHROOM);
        for (int i = 0; i < ingredients.size(); i++) pot.getInventory().setStackInSlot(i, ingredients.get(i).getDefaultInstance());
        helper.runAfterDelay(220, () -> {
            var bowl = Items.BOWL.getDefaultInstance();
            helper.assertTrue(pot.useHeldItemOnMeal(bowl).is(soup) && bowl.isEmpty(), "Cooking pot failed to serve miso soup");
            player.getFoodData().setFoodLevel(10);
            helper.assertTrue(soup.getDefaultInstance().finishUsingItem(level, player).is(Items.BOWL)
                    && player.getFoodData().getFoodLevel() == 18, "Carried miso soup did not restore hunger and return the bowl");
            helper.setBlock(servingPos.below(), Blocks.OAK_PLANKS);
            player.setShiftKeyDown(true);
            plant(helper, player, servingPos.below(), soup);
            player.setShiftKeyDown(false);
            helper.assertBlockPresent(block("miso_soup"), servingPos);
            player.getFoodData().setFoodLevel(10);
            useKitchenBlock(helper, player, servingPos, ItemStack.EMPTY);
            helper.assertBlockPresent(block("wood_bowl"), servingPos);
            var comfort = player.getEffect(vectorwing.farmersdelight.common.registry.ModEffects.COMFORT);
            helper.assertTrue(player.getFoodData().getFoodLevel() == 18 && comfort != null && comfort.getDuration() == 6000,
                    "Wrong placed meal food properties");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "fermented_teas", timeoutTicks = 1850)
    public void yellowTeaFermentsGreenLeavesAndDandelion(GameTestHelper helper) {
        checkFermentedTea(helper, "yellow_tea", "green_tea_leaves", Items.DANDELION, "breathing", 1810);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "fermented_teas", timeoutTicks = 2450)
    public void darkTeaFermentsBlackLeavesAndMushroom(GameTestHelper helper) {
        checkFermentedTea(helper, "dark_tea", "black_tea_leaves", Items.BROWN_MUSHROOM, "smoothing", 2410);
    }

    private static void checkFermentedTea(GameTestHelper helper, String tea, String leaves, Item catalyst,
                                          String effectName, int finishTick) {
        var level = helper.getLevel();
        var pos = new BlockPos(1, 2, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(pos, FermentationTank.BLOCK);
        var tank = (FermentationTankEntity) level.getBlockEntity(helper.absolutePos(pos));
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        useKitchenBlock(helper, player, pos, Items.WATER_BUCKET.getDefaultInstance());
        useKitchenBlock(helper, player, pos, item(leaves).getDefaultInstance());
        useKitchenBlock(helper, player, pos, item(leaves).getDefaultInstance());
        useKitchenBlock(helper, player, pos, catalyst.getDefaultInstance());
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        helper.runAfterDelay(finishTick, () -> {
            var fluid = FluidVariant.of(BuiltInRegistries.FLUID.get(YoukaisHomecoming.id(tea)));
            helper.assertTrue(tank.tank().getResource().equals(fluid) && tank.tank().getAmount() == FluidConstants.BUCKET,
                    "Wrong fluid or amount after fermentation");
            useKitchenBlock(helper, player, pos, new ItemStack(Items.GLASS_BOTTLE, 2));
            var drink = item(tea);
            helper.assertTrue(player.getInventory().contains(drink.getDefaultInstance()) && tank.tank().getAmount() == 3 * KitchenFluid.BOTTLE,
                    "Bottling failed");
            helper.assertTrue(drink.getDefaultInstance().finishUsingItem(level, player).is(Items.GLASS_BOTTLE), "Empty bottle was not returned");
            var type = BuiltInRegistries.MOB_EFFECT.getHolder(YoukaisHomecoming.id(effectName)).orElseThrow();
            var effect = player.getEffect(type);
            helper.assertTrue(effect != null && effect.getDuration() == 1200, "Drink did not apply " + effectName);
            if (effectName.equals("smoothing")) {
                player.setHealth(10);
                player.heal(2);
                helper.assertTrue(player.getHealth() == 13 && !player.addEffect(new MobEffectInstance(MobEffects.POISON, 100)),
                        "Smoothing did not improve healing and block poison");
            }
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsMio(GameTestHelper helper) {
        checkAlcohol(helper, "mio", null, Items.GLASS_BOTTLE, 1200, 0, "farmersdelight:rice", "farmersdelight:rice", "farmersdelight:rice", "farmersdelight:rice");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsMead(GameTestHelper helper) {
        checkAlcohol(helper, "mead", null, Items.GLASS_BOTTLE, 1200, 0, "farmersdelight:rice", "farmersdelight:rice", "farmersdelight:rice", "farmersdelight:rice", "minecraft:honey_bottle");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsSparrowSake(GameTestHelper helper) {
        checkAlcohol(helper, "sparrow_sake", null, Items.BAMBOO, 1200, 0, "farmersdelight:rice", "farmersdelight:rice", "farmersdelight:rice", "minecraft:feather", "minecraft:rabbit_foot");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsKiku(GameTestHelper helper) {
        checkAlcohol(helper, "kiku", null, Items.BOWL, 1200, 0, "farmersdelight:rice", "farmersdelight:rice", "farmersdelight:rice", "minecraft:brown_mushroom");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsHakutsuru(GameTestHelper helper) {
        checkAlcohol(helper, "hakutsuru", null, Items.BOWL, 1200, 0, "farmersdelight:rice", "farmersdelight:rice", "farmersdelight:rice", "minecraft:brown_mushroom", "minecraft:egg");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsKappaVillage(GameTestHelper helper) {
        checkAlcohol(helper, "kappa_village", null, Items.BOWL, 1200, 0, "farmersdelight:rice", "farmersdelight:rice", "farmersdelight:rice", "minecraft:brown_mushroom", "minecraft:seagrass");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsSuigei(GameTestHelper helper) {
        checkAlcohol(helper, "suigei", null, Items.BOWL, 1200, 0, "farmersdelight:rice", "farmersdelight:rice", "farmersdelight:rice", "minecraft:sea_pickle", "minecraft:kelp", "minecraft:pufferfish");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsDaiginjo(GameTestHelper helper) {
        checkAlcohol(helper, "daiginjo", null, Items.BOWL, 1200, 1, "farmersdelight:rice", "farmersdelight:rice", "farmersdelight:rice", "minecraft:nether_wart", "minecraft:blaze_powder");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsDassai(GameTestHelper helper) {
        checkAlcohol(helper, "dassai", null, Items.BOWL, 1200, 1, "farmersdelight:rice", "farmersdelight:rice", "farmersdelight:rice", "minecraft:nether_wart", "minecraft:nautilus_shell");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsTenguTango(GameTestHelper helper) {
        checkAlcohol(helper, "tengu_tango", null, Items.BOWL, 1200, 1, "farmersdelight:rice", "farmersdelight:rice", "farmersdelight:rice", "minecraft:nether_wart", "minecraft:phantom_membrane");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsRedWine(GameTestHelper helper) {
        checkAlcohol(helper, "red_wine", "red_grape_juice", Items.GLASS_BOTTLE, 2000, 0);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsWhiteWine(GameTestHelper helper) {
        checkAlcohol(helper, "white_wine", "white_grape_juice", Items.GLASS_BOTTLE, 2000, 0);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsBurgundy(GameTestHelper helper) {
        checkAlcohol(helper, "burgundy", "black_grape_juice", Items.GLASS_BOTTLE, 3000, 0, "minecraft:sweet_berries");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsChampagne(GameTestHelper helper) {
        checkAlcohol(helper, "champagne", "white_grape_juice", Items.GLASS_BOTTLE, 3000, 0, "minecraft:sweet_berries", "minecraft:sugar");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsVanAllen(GameTestHelper helper) {
        checkAlcohol(helper, "van_allen", "red_grape_juice", Items.GLASS_BOTTLE, 3000, 0, "minecraft:sweet_berries");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 2500)
    public void fermentsFullMoonsEve(GameTestHelper helper) {
        checkAlcohol(helper, "full_moons_eve", null, Items.BOWL, 1200, 0, "farmersdelight:rice", "farmersdelight:rice",
                "farmersdelight:rice", "minecraft:nether_wart", "youkaishomecoming:udumbara_flower");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 3660)
    public void fermentsWindPriestesses(GameTestHelper helper) {
        checkAlcohol(helper, "wind_priestesses", null, Items.GLASS_BOTTLE, 1200, 0, "farmersdelight:rice", "farmersdelight:rice",
                "farmersdelight:rice", "youkaishomecoming:lime_circle_danmaku", "minecraft:dandelion",
                "youkaishomecoming:green_tea_leaves", "youkaishomecoming:matcha");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alcohol", timeoutTicks = 3660)
    public void fermentsScarletMist(GameTestHelper helper) {
        checkAlcohol(helper, "scarlet_mist", "blood_bottle", Items.GLASS_BOTTLE, 1200, 1,
                "minecraft:rose_bush", "minecraft:rose_bush", "minecraft:poppy",
                "youkaishomecoming:red_circle_danmaku", "youkaishomecoming:red_circle_danmaku");
    }

    private static void checkAlcohol(GameTestHelper helper, String name, String juice, Item container,
                                     int drunkDuration, int drunkAmplifier, String... ingredients) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, FermentationTank.BLOCK);
        var tank = (FermentationTankEntity) level.getBlockEntity(helper.absolutePos(pos));
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        if (juice == null) {
            useKitchenBlock(helper, player, pos, Items.WATER_BUCKET.getDefaultInstance());
        } else {
            for (int i = 0; i < 4; i++) useKitchenBlock(helper, player, pos, item(juice).getDefaultInstance());
        }
        helper.assertTrue(tank.tank().getAmount() == FluidConstants.BUCKET, "Fermentation input failed to fill vessel");
        for (String ingredient : ingredients) {
            useKitchenBlock(helper, player, pos, BuiltInRegistries.ITEM.get(ResourceLocation.parse(ingredient)).getDefaultInstance());
        }
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        int recipeTicks = switch (name) {
            case "red_wine", "white_wine" -> 1800;
            case "scarlet_mist", "wind_priestesses" -> 3600;
            default -> 2400;
        };
        helper.runAfterDelay(recipeTicks - 2, () -> helper.assertBlockProperty(pos, BlockStateProperties.OPEN, false));
        helper.runAfterDelay(recipeTicks + 5, () -> {
            var fermented = FluidVariant.of(BuiltInRegistries.FLUID.get(YoukaisHomecoming.id(name)));
            helper.assertTrue(tank.tank().getResource().equals(fermented) && tank.tank().getAmount() == FluidConstants.BUCKET,
                    "Wrong fermentation result for " + name);
            var serving = container.getDefaultInstance();
            useKitchenBlock(helper, player, pos, serving);
            var drink = item(name);
            helper.assertTrue(serving.isEmpty() && player.getInventory().contains(drink.getDefaultInstance()), "Wrong serving container");
            var effectType = dev.xkmc.youkaishomecoming.fabric.AlcoholDrinks.DRUNK;
            helper.assertTrue(drink.getDefaultInstance().finishUsingItem(level, player).is(container), "Drink did not return the container");
            var drunk = player.getEffect(effectType);
            helper.assertTrue(drunk != null && drunk.getDuration() == drunkDuration && drunk.getAmplifier() == drunkAmplifier,
                    "Wrong drunkenness duration or strength");
            if (name.equals("full_moons_eve")) {
                var phantom = BuiltInRegistries.MOB_EFFECT.getHolder(YoukaisHomecoming.id("phantom")).orElseThrow();
                var effect = player.getEffect(phantom);
                helper.assertTrue(effect != null && effect.getDuration() == 1200 && effect.getAmplifier() == 1,
                        "Full Moon's Eve did not grant the lunar effect");
            }
            if (name.equals("scarlet_mist")) helper.assertTrue(player.hasEffect(DanmakuGraze.YOUKAIFIED), "Scarlet Mist did not transform the drinker");
            if (name.equals("wind_priestesses")) {
                var nativeBlessing = BuiltInRegistries.MOB_EFFECT.getHolder(YoukaisHomecoming.id("native_god_bless")).orElseThrow();
                helper.assertTrue(player.hasEffect(nativeBlessing), "Wind Priestesses did not grant the reach and speed blessing");
            }
            drink.getDefaultInstance().finishUsingItem(level, player);
            drunk = player.getEffect(effectType);
            helper.assertTrue(drunk != null && drunk.getDuration() == drunkDuration * 2
                    && drunk.getAmplifier() == Math.min(4, drunkAmplifier * 2 + 1), "Drunkenness did not stack");
            if (juice != null && juice.endsWith("_juice")) {
                var shelf = dev.xkmc.youkaishomecoming.fabric.WineShelf.BLOCK;
                var shelfPos = pos.east();
                helper.setBlock(shelfPos, shelf);
                var absShelf = helper.absolutePos(shelfPos);
                var bottle = item(name + "_bottle");
                var full = bottle.getDefaultInstance();
                var partial = full.finishUsingItem(level, player);
                helper.assertTrue(partial.getItem() == bottle
                        && partial.getUseDuration(player) == 10 && partial.isBarVisible(), "Large wine bottle did not retain a partial serving");
                player.setItemInHand(InteractionHand.MAIN_HAND, partial);
                var hit = new BlockHitResult(Vec3.atCenterOf(absShelf).add(0, 0, -0.5), Direction.NORTH, absShelf, false);
                helper.useBlock(shelfPos, player, hit);
                var entity = (dev.xkmc.youkaishomecoming.fabric.WineShelf.ShelfEntity) level.getBlockEntity(absShelf);
                helper.assertTrue(entity.item(4).is(bottle), "Bottle did not enter center shelf slot");
                entity.loadWithComponents(entity.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
                helper.useBlock(shelfPos, player, hit);
                var returned = player.getMainHandItem();
                helper.assertTrue(returned.is(bottle) && returned.isBarVisible(), "Shelf load lost bottle contents");
                var context = ContainerItemContext.ofPlayerHand(player, InteractionHand.MAIN_HAND);
                try (var tx = Transaction.openOuter()) {
                    var contents = context.find(FluidStorage.ITEM);
                    long expected = FluidConstants.BUCKET - FluidConstants.BUCKET / 20;
                    helper.assertTrue(contents.extract(fermented, FluidConstants.BUCKET, tx) == expected, "Large bottle lost more than 50 mB");
                }
            }
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "herbs")
    public void mandrakeCanBePlantedCutAndBrewed(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var soil = new BlockPos(1, 1, 1);
        helper.setBlock(soil, Blocks.FARMLAND);
        plant(helper, player, soil, item("mandrake_root"));
        helper.assertBlockPresent(block("mandrake"), soil.above());
        var cut = level.getRecipeManager().byKey(YoukaisHomecoming.id("cutting/mandrake_root_cutting")).orElseThrow();
        helper.assertTrue(cut.value().getIngredients().getFirst().test(item("mandrake_root").getDefaultInstance())
                && cut.value().getResultItem(level.registryAccess()).is(item("stripped_mandrake_root")), "Wrong root cutting recipe");
        for (var type : List.of(RecipeType.SMELTING, RecipeType.SMOKING)) {
            var input = new SingleRecipeInput(item("stripped_mandrake_root").getDefaultInstance());
            var recipe = level.getRecipeManager().getRecipeFor(type, input, level).orElseThrow();
            helper.assertTrue(recipe.value().getResultItem(level.registryAccess()).is(item("cooked_mandrake_root")), "Wrong cooked root");
        }
        var drying = level.getRecipeManager().byKey(YoukaisHomecoming.id("dried_mandrake_flower_from_mandrake_flower_drying")).orElseThrow();
        helper.assertTrue(drying.value().getResultItem(level.registryAccess()).is(item("dried_mandrake_flower")), "Wrong dried flower");
        var potion = new ItemStack(Items.POTION);
        potion.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.HEALING));
        var brewing = level.potionBrewing();
        var brewed = brewing.mix(item("dried_mandrake_flower").getDefaultInstance(), potion);
        var extended = brewing.mix(Items.REDSTONE.getDefaultInstance(), brewed);
        var aphrodisiac = BuiltInRegistries.MOB_EFFECT.getHolder(YoukaisHomecoming.id("aphrodisiac")).orElseThrow();
        helper.assertTrue(brewed.get(DataComponents.POTION_CONTENTS).getAllEffects().iterator().next().getDuration() == 3600
                && extended.get(DataComponents.POTION_CONTENTS).getAllEffects().iterator().next().getDuration() == 9600,
                "Wrong potion brew or extension");
        var cow = helper.spawn(net.minecraft.world.entity.EntityType.COW, new BlockPos(2, 2, 1));
        cow.addEffect(new MobEffectInstance(aphrodisiac, 80));
        helper.succeedWhen(() -> helper.assertTrue(cow.isInLove(), "Mandrake potion did not affect an adult animal"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "herbs", timeoutTicks = 240)
    public void udumbaraFlowersUnderLanternAndWilts(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(1, 2, 1);
        var absolute = helper.absolutePos(pos);
        var crop = (CropBlock) block("udumbara");
        helper.setBlock(pos.below(), Blocks.FARMLAND);
        plant(helper, player, pos.below(), item("udumbara_seeds"));
        helper.assertBlockPresent(crop, pos);
        var lantern = block("moon_lantern");
        helper.setBlock(pos.above(2), Blocks.OAK_PLANKS);
        var lanternState = lantern.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
        level.setBlockAndUpdate(absolute.above(), lanternState);
        level.setBlockAndUpdate(absolute, crop.getStateForAge(6));
        helper.assertTrue(!crop.isValidBonemealTarget(level, absolute, level.getBlockState(absolute)), "Lunar crop accepted bone meal");
        long originalTime = level.getDayTime();
        level.setDayTime(37000);
        level.updateSkyBrightness();
        var alwaysGrow = new net.minecraft.world.level.levelgen.LegacyRandomSource(0) {
            @Override public int nextInt(int bound) { return 0; }
        };
        level.getBlockState(absolute).randomTick(level, absolute, alwaysGrow);
        level.setDayTime(originalTime);
        level.updateSkyBrightness();
        helper.assertBlockProperty(pos, CropBlock.AGE, 7);
        helper.runAfterDelay(205, () -> {
            helper.assertBlockProperty(pos, CropBlock.AGE, 6);
            useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
            helper.assertBlockProperty(pos, CropBlock.AGE, 2);
            helper.assertItemEntityPresent(item("udumbara_seeds"), pos, 2);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cuisine")
    public void tobikoGunkanUsesSalmonRoe(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, CuisineBoard.BLOCK);
        var board = (CuisineBoardEntity) level.getBlockEntity(helper.absolutePos(pos));
        useKitchenBlock(helper, player, pos, vectorwing.farmersdelight.common.registry.ModItems.COOKED_RICE.get().getDefaultInstance());
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        useKitchenBlock(helper, player, pos, Items.DRIED_KELP.getDefaultInstance());
        useKitchenBlock(helper, player, pos, item("roe").getDefaultInstance());
        var meal = item("tobiko_gunkan");
        helper.assertTrue(board.completed().is(meal) && board.completed().getCount() == 2, "Wrong salmon roe gunkan result");
        var food = meal.getDefaultInstance().get(DataComponents.FOOD);
        helper.assertTrue(food.nutrition() == 8 && food.effects().size() == 2
                && food.effects().getFirst().probability() == 0.3F, "Wrong gunkan food properties");
        var cutting = level.getRecipeManager().byKey(YoukaisHomecoming.id("cutting/salmon_bucket")).orElseThrow();
        helper.assertTrue(cutting.value().getIngredients().getFirst().test(Items.SALMON_BUCKET.getDefaultInstance())
                && cutting.value() instanceof vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe recipe
                && recipe.getRollableResults().size() == 4, "Missing salmon roe source");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cooked_foods")
    public void tarteLuneCanBePlacedCutAndEaten(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.OAK_PLANKS);
        var pie = item("tarte_lune");
        var slice = item("tarte_lune_slice");
        plant(helper, player, pos.below(), pie);
        helper.assertBlockPresent(block("tarte_lune"), pos);
        useKitchenBlock(helper, player, pos, vectorwing.farmersdelight.common.registry.ModItems.IRON_KNIFE.get().getDefaultInstance());
        helper.assertItemEntityPresent(slice, pos, 2);
        player.getFoodData().setFoodLevel(10);
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        helper.assertTrue(player.getFoodData().getFoodLevel() == 14, "Eating from the tart restored the wrong hunger");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "red_velvet")
    public void redVelvetSlicesAdvanceYoukaificationAndAssembleSevenToOne(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var slice = item("red_velvet_slice");
        var cake = item("red_velvet");
        var manager = level.getRecipeManager();
        var recipe = manager.byKey(YoukaisHomecoming.id("red_velvet_assemble")).orElseThrow().value();
        helper.assertTrue(recipe.getIngredients().size() == 7
                && recipe.getIngredients().stream().allMatch(input -> input.test(slice.getDefaultInstance()))
                && recipe.getResultItem(level.registryAccess()).is(cake), "Red velvet must assemble from seven slices");
        var cutting = manager.byKey(YoukaisHomecoming.id("cutting/red_velvet")).orElseThrow().value();
        helper.assertTrue(cutting.getResultItem(level.registryAccess()).is(slice)
                && cutting.getResultItem(level.registryAccess()).getCount() == 7, "Full cake cutting does not return seven slices");
        var effect = dev.xkmc.youkaishomecoming.fabric.FleshFoods.YOUKAIFYING;
        player.addEffect(new MobEffectInstance(effect, 1200));
        player.getFoodData().setFoodLevel(10);
        slice.getDefaultInstance().finishUsingItem(level, player);
        helper.assertTrue(player.getFoodData().getFoodLevel() == 12 && player.getEffect(effect).getDuration() == 2400,
                "Carried slice did not apply transforming nutrition or advance the effect");
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.OAK_PLANKS);
        plant(helper, player, pos.below(), cake);
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        helper.assertTrue(player.getEffect(effect).getDuration() == 3600, "Eating directly from the cake did not advance the effect");
        helper.assertBlockProperty(pos, net.minecraft.world.level.block.CakeBlock.BITES, 1);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "red_velvet")
    public void redVelvetSupportsCandlesAndKnives(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var cake = block("red_velvet");
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, cake);
        useKitchenBlock(helper, player, pos, Items.BLUE_CANDLE.getDefaultInstance());
        helper.assertBlockPresent(block("blue_red_velvet_candle_cake"), pos);
        var absolute = helper.absolutePos(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.3, 0), Direction.UP, absolute, false);
        var flint = Items.FLINT_AND_STEEL.getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, flint);
        flint.useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertBlockProperty(pos, BlockStateProperties.LIT, true);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(pos, player, hit);
        helper.assertBlockProperty(pos, BlockStateProperties.LIT, false);
        player.getFoodData().setFoodLevel(5);
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        helper.assertBlockProperty(pos, net.minecraft.world.level.block.CakeBlock.BITES, 1);
        helper.assertItemEntityPresent(Items.BLUE_CANDLE, pos, 2);
        var knife = vectorwing.farmersdelight.common.registry.ModItems.IRON_KNIFE.get();
        for (int i = 0; i < 6; i++) useKitchenBlock(helper, player, pos, knife.getDefaultInstance());
        helper.assertBlockPresent(Blocks.AIR, pos);
        helper.assertItemEntityPresent(item("red_velvet_slice"), pos, 2);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tea", timeoutTicks = 1150)
    public void scarletTeaUsesTwoBlackLeavesAndTwoBloodBottles(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, Kettle.BLOCK);
        useKitchenBlock(helper, player, pos, Items.WATER_BUCKET.getDefaultInstance());
        for (int i = 0; i < 2; i++) useKitchenBlock(helper, player, pos, item("black_tea_leaves").getDefaultInstance());
        for (int i = 0; i < 2; i++) useKitchenBlock(helper, player, pos, item("blood_bottle").getDefaultInstance());
        helper.runAfterDelay(1120, () -> {
            var kettle = (KettleEntity) level.getBlockEntity(helper.absolutePos(pos));
            var tea = item("scarlet_tea");
            helper.assertTrue(kettle.tank().getResource().isOf(BuiltInRegistries.FLUID.get(YoukaisHomecoming.id("scarlet_tea")))
                    && kettle.tank().getAmount() == FluidConstants.BUCKET, "Scarlet tea did not brew");
            useKitchenBlock(helper, player, pos, new ItemStack(Items.GLASS_BOTTLE, 2));
            helper.assertTrue(player.getInventory().contains(tea.getDefaultInstance()), "Could not bottle Scarlet tea");
            helper.assertTrue(tea.getDefaultInstance().finishUsingItem(level, player).is(Items.GLASS_BOTTLE)
                    && player.hasEffect(dev.xkmc.youkaishomecoming.fabric.FleshFoods.YOUKAIFYING), "Scarlet tea effect or container is wrong");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pots", timeoutTicks = 460)
    public void stockpotMakesFourServingsOfMisoSoup(GameTestHelper helper) {
        checkIronPot(helper, "stockpot", "pot_of_miso_soup", "youkaishomecoming:miso_soup", Items.BOWL, 4, 400,
                "youkaishomecoming:soy_sauce_flask", "youkaishomecoming:soybean", "youkaishomecoming:tofu",
                "youkaishomecoming:tofu", "youkaishomecoming:tofu", "minecraft:dried_kelp", "minecraft:dried_kelp",
                "minecraft:brown_mushroom");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pots", timeoutTicks = 260)
    public void shortPotMakesTwoServingsOfCodStew(GameTestHelper helper) {
        checkIronPot(helper, "short_iron_pot", "pot_of_cod_stew", "farmersdelight:baked_cod_stew", Items.BOWL, 2, 200,
                "minecraft:cod", "minecraft:egg", "farmersdelight:tomato", "minecraft:potato");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pots", timeoutTicks = 260)
    public void smallPotMakesHiganSoup(GameTestHelper helper) {
        checkIronPot(helper, "small_iron_pot", "higan_soup", "youkaishomecoming:higan_soup", null, 1, 200,
                "minecraft:soul_sand", "farmersdelight:rice");
    }

    private static void checkIronPot(GameTestHelper helper, String potName, String resultName, String dish, Item container,
                                     int servings, int duration, String... ingredients) {
        var level = helper.getLevel();
        var cook = resultName.equals("pot_of_miso_soup") ? helper.makeMockServerPlayerInLevel() : null;
        var player = cook == null ? helper.makeMockPlayer(GameType.SURVIVAL) : cook;
        if (cook != null) cook.setGameMode(GameType.SURVIVAL);
        var pos = new BlockPos(1, 2, 1);
        var absolute = helper.absolutePos(pos);
        var pot = block(potName);
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, pot);
        var water = Items.WATER_BUCKET.getDefaultInstance();
        useKitchenBlock(helper, player, pos, water);
        helper.assertBlockPresent(block("cooking_" + potName), pos);
        helper.assertTrue(cook != null || player.getMainHandItem().is(Items.BUCKET)
                || player.getInventory().contains(Items.BUCKET.getDefaultInstance()), "Empty water bucket was not returned");
        var entity = (dev.xkmc.youkaishomecoming.fabric.IronPotEntity) level.getBlockEntity(absolute);
        for (String ingredient : ingredients) {
            useKitchenBlock(helper, player, pos, BuiltInRegistries.ITEM.get(ResourceLocation.parse(ingredient)).getDefaultInstance());
        }
        helper.assertTrue(entity.overlayItems().stream().filter(stack -> !stack.isEmpty()).count() == ingredients.length,
                "Cooking pot did not accept the original ingredients");
        helper.runAfterDelay(20, () -> {
            var packed = entity.saveWithoutMetadata(level.registryAccess());
            entity.loadWithComponents(packed, level.registryAccess());
            helper.assertTrue(entity.status() != null, "Cooking progress was lost after loading");
        });
        helper.runAfterDelay(duration + 8, () -> {
            helper.assertBlockPresent(block(resultName), pos);
            if (cook != null) assertAdvancement(helper, cook, "small_pot");
            var meal = BuiltInRegistries.ITEM.get(ResourceLocation.parse(dish));
            if (container != null) {
                var serve = (net.minecraft.world.level.block.state.properties.IntegerProperty) block(resultName).getStateDefinition().getProperty("serve");
                int served = 0;
                for (int i = 0; i < servings; i++) {
                    helper.assertBlockProperty(pos, serve, servings - i);
                    int before = player.getInventory().countItem(meal);
                    boolean heldPreviousServing = player.getMainHandItem().is(meal);
                    var bowl = container.getDefaultInstance();
                    useKitchenBlock(helper, player, pos, bowl);
                    helper.assertTrue(cook != null || bowl.isEmpty(), "Taking serving did not consume the correct bowl");
                    served += player.getInventory().countItem(meal) - before + (heldPreviousServing ? 1 : 0);
                }
                helper.assertTrue(served == servings, "Wrong number of servings");
            } else {
                player.getFoodData().setFoodLevel(10);
                useKitchenBlock(helper, player, pos, item("big_spoon").getDefaultInstance());
                helper.assertTrue(player.getFoodData().getFoodLevel() == 18, "The spoon did not serve from the small pot");
            }
            helper.assertBlockPresent(pot, pos);
            if (cook != null) assertAdvancement(helper, cook, "pot_grab");
            helper.succeed();
        });
    }

    private static void assertAdvancement(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player, String path) {
        var advancement = player.server.getAdvancements().get(YoukaisHomecoming.id("main/" + path));
        helper.assertTrue(advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone(),
                "Expected the player's action to complete " + path);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksTofu(GameTestHelper helper) {
        checkCookingPot(helper, "tofu", 4, null, 1, 0, "youkaishomecoming:soybean", "youkaishomecoming:soybean");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksMapoTofu(GameTestHelper helper) {
        checkCookingPot(helper, "mapo_tofu", 12, Items.BOWL, 1, 3, "youkaishomecoming:tofu", "youkaishomecoming:tofu", "youkaishomecoming:tofu", "minecraft:porkchop", "minecraft:blaze_powder");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksMochi(GameTestHelper helper) {
        checkCookingPot(helper, "mochi", 4, null, 2, 0, "farmersdelight:rice", "youkaishomecoming:redbean");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksTsukimiDango(GameTestHelper helper) {
        checkCookingPot(helper, "tsukimi_dango", 3, null, 2, 0, "farmersdelight:rice", "youkaishomecoming:soybean");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksCoffeeMochi(GameTestHelper helper) {
        checkCookingPot(helper, "coffee_mochi", 4, null, 2, 2, "farmersdelight:rice", "youkaishomecoming:coffee_powder");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksMatchaMochi(GameTestHelper helper) {
        checkCookingPot(helper, "matcha_mochi", 4, null, 2, 1, "farmersdelight:rice", "youkaishomecoming:matcha");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksSakuraMochi(GameTestHelper helper) {
        checkCookingPot(helper, "sakura_mochi", 4, null, 2, 0, "farmersdelight:rice", "youkaishomecoming:redbean", "minecraft:cherry_leaves");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksYashoumaDango(GameTestHelper helper) {
        checkCookingPot(helper, "yashouma_dango", 6, null, 1, 0, "farmersdelight:rice", "minecraft:pink_dye", "minecraft:green_dye");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksMitarashiDango(GameTestHelper helper) {
        checkCookingPot(helper, "mitarashi_dango", 12, Items.STICK, 1, 1, "youkaishomecoming:mochi", "youkaishomecoming:mochi", "youkaishomecoming:mochi", "youkaishomecoming:soybean", "youkaishomecoming:soy_sauce_bottle", "minecraft:sugar");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksOnigili(GameTestHelper helper) {
        checkCookingPot(helper, "onigili", 6, null, 1, 0, "farmersdelight:rice", "minecraft:carrot", "minecraft:kelp");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksSenbei(GameTestHelper helper) {
        checkCookingPot(helper, "senbei", 4, null, 3, 0, "farmersdelight:rice", "youkaishomecoming:butter", "minecraft:kelp");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksSekibankiyaki(GameTestHelper helper) {
        checkCookingPot(helper, "sekibankiyaki", 6, null, 1, 0, "farmersdelight:rice", "youkaishomecoming:redbean", "youkaishomecoming:butter");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksYakumoInari(GameTestHelper helper) {
        checkCookingPot(helper, "yakumo_inari", 6, null, 3, 0, "farmersdelight:rice", "minecraft:egg", "minecraft:carrot", "youkaishomecoming:oily_bean_curd", "youkaishomecoming:oily_bean_curd", "youkaishomecoming:oily_bean_curd");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksPorkRiceBall(GameTestHelper helper) {
        checkCookingPot(helper, "pork_rice_ball", 8, null, 1, 0, "farmersdelight:rice", "minecraft:porkchop");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksSteamedEggInBamboo(GameTestHelper helper) {
        checkCookingPot(helper, "steamed_egg_in_bamboo", 6, null, 1, 0, "minecraft:egg", "minecraft:bamboo");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksCandyApple(GameTestHelper helper) {
        checkCookingPot(helper, "candy_apple", 4, Items.STICK, 1, 0, "minecraft:apple", "minecraft:sugar", "minecraft:sugar", "minecraft:sugar");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksApaki(GameTestHelper helper) {
        checkCookingPot(helper, "apaki", 12, Items.BOWL, 1, 1, "minecraft:porkchop", "minecraft:porkchop", "minecraft:pink_petals");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksAvgolemono(GameTestHelper helper) {
        checkCookingPot(helper, "avgolemono", 8, Items.BOWL, 1, 2, "minecraft:egg", "minecraft:glow_berries", "minecraft:glow_berries");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksTuscanSalmon(GameTestHelper helper) {
        checkCookingPot(helper, "tuscan_salmon", 12, Items.BOWL, 1, 2, "minecraft:salmon", "farmersdelight:tomato", "farmersdelight:cabbage", "youkaishomecoming:bowl_of_cream");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void cooksHoneyGlazedCucumber(GameTestHelper helper) {
        checkCookingPot(helper, "honey_glazed_cucumber", 10, Items.BOWL, 1, 2, "youkaishomecoming:cucumber",
                "youkaishomecoming:cucumber", "youkaishomecoming:cucumber", "youkaishomecoming:raw_venison", "minecraft:honey_bottle");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "plated_cooking", timeoutTicks = 240)
    public void checksBambooMizuyokan(GameTestHelper helper) {
        checkCookingPot(helper, "bamboo_mizuyokan", 6, item("saucer"), 1, 1,
                "youkaishomecoming:redbean", "minecraft:bamboo", "minecraft:sugar");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "plated_cooking", timeoutTicks = 240)
    public void checksDriedFish(GameTestHelper helper) {
        checkCookingPot(helper, "dried_fish", 8, item("saucer"), 1, 1,
                "minecraft:cod", "minecraft:cod", "minecraft:cod");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "plated_cooking", timeoutTicks = 240)
    public void checksImitationBearPaw(GameTestHelper helper) {
        checkCookingPot(helper, "imitation_bear_paw", 12, item("saucer"), 1, 4,
                "minecraft:pufferfish", "minecraft:bamboo", "minecraft:porkchop", "farmersdelight:onion", "youkaishomecoming:raw_lamprey", "youkaishomecoming:soy_sauce_bottle");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "plated_cooking", timeoutTicks = 240)
    public void checksPastitsio(GameTestHelper helper) {
        checkCookingPot(helper, "pastitsio", 12, item("saucer"), 1, 2,
                "farmersdelight:raw_pasta", "youkaishomecoming:butter", "farmersdelight:tomato_sauce", "minecraft:beef", "farmersdelight:onion");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "plated_cooking", timeoutTicks = 240)
    public void checksSauceGrilledFish(GameTestHelper helper) {
        checkCookingPot(helper, "sauce_grilled_fish", 12, item("saucer"), 1, 2,
                "minecraft:cod", "youkaishomecoming:soy_sauce_bottle", "youkaishomecoming:cucumber", "farmersdelight:tomato", "farmersdelight:onion");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "plated_cooking", timeoutTicks = 240)
    public void checksSevenColoredYokan(GameTestHelper helper) {
        checkCookingPot(helper, "seven_colored_yokan", 8, item("saucer"), 1, 3,
                "youkaishomecoming:redbean", "youkaishomecoming:soybean", "minecraft:cherry_leaves", "minecraft:chorus_fruit", "youkaishomecoming:matcha", "youkaishomecoming:udumbara_flower");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "plated_cooking", timeoutTicks = 240)
    public void checksStinkyTofu(GameTestHelper helper) {
        checkCookingPot(helper, "stinky_tofu", 8, item("saucer"), 1, 1,
                "youkaishomecoming:tofu", "youkaishomecoming:tofu", "minecraft:brown_mushroom");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "plated_cooking", timeoutTicks = 240)
    public void checksTofuBurger(GameTestHelper helper) {
        checkCookingPot(helper, "tofu_burger", 8, item("saucer"), 1, 1,
                "youkaishomecoming:tofu", "youkaishomecoming:butter", "minecraft:sweet_berries");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void checksBlazingRedCurry(GameTestHelper helper) {
        checkCookingPot(helper, "blazing_red_curry", 10, Items.BOWL, 1, 2,
                "farmersdelight:rice", "minecraft:crimson_fungus", "minecraft:crimson_fungus", "minecraft:blaze_powder", "minecraft:potato", "minecraft:chicken");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void checksCannedFlesh(GameTestHelper helper) {
        checkCookingPot(helper, "canned_flesh", 4, item("can"), 1, 0,
                "youkaishomecoming:flesh", "farmersdelight:onion", "youkaishomecoming:soy_sauce_bottle");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void checksFleshDumplings(GameTestHelper helper) {
        checkCookingPot(helper, "flesh_dumplings", 2, null, 2, 2,
                "farmersdelight:wheat_dough", "youkaishomecoming:flesh_slice", "minecraft:carrot");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void checksFleshStew(GameTestHelper helper) {
        checkCookingPot(helper, "flesh_stew", 7, Items.BOWL, 1, 2,
                "youkaishomecoming:flesh", "youkaishomecoming:flesh", "youkaishomecoming:raw_lamprey", "minecraft:carrot", "minecraft:carrot", "youkaishomecoming:soy_sauce_bottle");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void checksKoishiMousse(GameTestHelper helper) {
        checkCookingPot(helper, "koishi_mousse", 8, null, 1, 1,
                "minecraft:cornflower", "minecraft:allium", "farmersdelight:wheat_dough", "minecraft:honey_bottle", "youkaishomecoming:bowl_of_cream");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void checksLionsHead(GameTestHelper helper) {
        checkCookingPot(helper, "lions_head", 12, Items.BOWL, 1, 3,
                "minecraft:porkchop", "minecraft:porkchop", "minecraft:carrot", "farmersdelight:cabbage");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void checksLongevityNoodles(GameTestHelper helper) {
        checkCookingPot(helper, "longevity_noodles", 12, Items.BOWL, 1, 2,
                "farmersdelight:raw_pasta", "youkaishomecoming:cucumber", "minecraft:brown_mushroom", "minecraft:porkchop");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "individual_cooking", timeoutTicks = 240)
    public void checksSweetOrmosiaMochiMixedBoiled(GameTestHelper helper) {
        checkCookingPot(helper, "sweet_ormosia_mochi_mixed_boiled", 8, Items.BOWL, 1, 1,
                "youkaishomecoming:mochi", "minecraft:carrot", "youkaishomecoming:cucumber");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pots", timeoutTicks = 430)
    public void checksPotOfBorscht(GameTestHelper helper) {
        checkIronPot(helper, "stockpot", "pot_of_borscht", "youkaishomecoming:borscht", item("small_iron_pot"), 4, 400,
                "youkaishomecoming:bowl_of_cream", "minecraft:beetroot", "minecraft:beetroot", "minecraft:beetroot", "farmersdelight:tomato", "farmersdelight:tomato", "minecraft:potato", "farmersdelight:onion", "minecraft:beef");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pots", timeoutTicks = 430)
    public void checksPotOfMushroomSoup(GameTestHelper helper) {
        checkIronPot(helper, "stockpot", "pot_of_mushroom_soup", "youkaishomecoming:mushroom_soup", item("small_iron_pot"), 4, 400,
                "youkaishomecoming:bowl_of_cream", "minecraft:brown_mushroom", "minecraft:brown_mushroom", "minecraft:brown_mushroom", "farmersdelight:onion");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pots", timeoutTicks = 430)
    public void checksPotOfPotatoSoup(GameTestHelper helper) {
        checkIronPot(helper, "stockpot", "pot_of_potato_soup", "youkaishomecoming:potato_soup", item("small_iron_pot"), 4, 400,
                "youkaishomecoming:bowl_of_cream", "minecraft:potato", "minecraft:potato", "minecraft:potato", "minecraft:porkchop", "farmersdelight:onion");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pots", timeoutTicks = 430)
    public void checksPotOfPowerSoup(GameTestHelper helper) {
        checkIronPot(helper, "stockpot", "pot_of_power_soup", "youkaishomecoming:power_soup", item("small_iron_pot"), 4, 400,
                "youkaishomecoming:soy_sauce_flask", "youkaishomecoming:soybean", "youkaishomecoming:raw_boarchop", "youkaishomecoming:raw_venison", "minecraft:kelp", "minecraft:carrot", "farmersdelight:tomato", "farmersdelight:cabbage", "farmersdelight:onion");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pots", timeoutTicks = 430)
    public void checksPotOfSeafoodMisoSoup(GameTestHelper helper) {
        checkIronPot(helper, "stockpot", "pot_of_seafood_miso_soup", "youkaishomecoming:seafood_miso_soup", Items.BOWL, 4, 400,
                "youkaishomecoming:soy_sauce_flask", "youkaishomecoming:soybean", "youkaishomecoming:tofu", "youkaishomecoming:tofu", "minecraft:dried_kelp", "minecraft:dried_kelp", "minecraft:brown_mushroom", "farmersdelight:onion", "minecraft:cod", "minecraft:salmon");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pots", timeoutTicks = 230)
    public void checksPotOfHanPalace(GameTestHelper helper) {
        checkIronPot(helper, "short_iron_pot", "pot_of_han_palace", "youkaishomecoming:han_palace", Items.BOWL, 2, 200,
                "youkaishomecoming:tofu", "youkaishomecoming:tofu", "youkaishomecoming:raw_lamprey");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pots", timeoutTicks = 230)
    public void checksPotOfShirayuki(GameTestHelper helper) {
        checkIronPot(helper, "short_iron_pot", "pot_of_shirayuki", "youkaishomecoming:shirayuki", Items.BOWL, 2, 200,
                "youkaishomecoming:tofu", "minecraft:kelp", "youkaishomecoming:cucumber", "minecraft:pufferfish", "youkaishomecoming:raw_lamprey");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pots", timeoutTicks = 230)
    public void checksPotOfTofuCrabStew(GameTestHelper helper) {
        checkIronPot(helper, "short_iron_pot", "pot_of_tofu_crab_stew", "youkaishomecoming:tofu_crab_stew", Items.BOWL, 2, 200,
                "youkaishomecoming:tofu", "youkaishomecoming:crab_meat", "youkaishomecoming:crab");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "kitchen_racks")
    public void ingredientRackStoresAndReturnsTopRowStack(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.OAK_PLANKS);
        helper.setBlock(pos, block("oak_ingredient_rack"));
        var absolute = helper.absolutePos(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.25, 0), Direction.NORTH, absolute, false);
        var rack = (dev.xkmc.youkaishomecoming.fabric.KitchenRacks.Rack) level.getBlockEntity(absolute);
        var soybeans = new ItemStack(item("soybean"), 64);
        player.setItemInHand(InteractionHand.MAIN_HAND, soybeans);
        helper.useBlock(pos, player, hit);
        helper.assertTrue(rack.item(1).getCount() == 32 && soybeans.getCount() == 32, "The upper slot must hold up to 32 items");
        rack.loadWithComponents(rack.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
        helper.assertTrue(rack.item(1).is(item("soybean")) && rack.item(1).getCount() == 32, "Rack contents changed on reload");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(pos, player, hit);
        helper.assertTrue(rack.item(1).isEmpty() && player.getInventory().getItem(9).getCount() == 32, "The stack must return to the backpack");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "kitchen_racks")
    public void sauceRackPreservesPartialFlask(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.OAK_PLANKS);
        helper.setBlock(pos, block("oak_sauce_rack"));
        var absolute = helper.absolutePos(pos);
        var rack = (dev.xkmc.youkaishomecoming.fabric.KitchenRacks.Rack) level.getBlockEntity(absolute);
        useKitchenBlock(helper, player, pos, Items.APPLE.getDefaultInstance());
        helper.assertTrue(rack.item(1).isEmpty(), "The sauce rack must reject ordinary food ingredients");
        var flask = item("soy_sauce_flask").getDefaultInstance();
        var storage = ContainerItemContext.withConstant(flask).find(FluidStorage.ITEM);
        var soy = FluidVariant.of(BuiltInRegistries.FLUID.get(YoukaisHomecoming.id("soy_sauce")));
        try (var transaction = Transaction.openOuter()) {
            helper.assertTrue(storage != null && storage.extract(soy, KitchenFluid.BOTTLE, transaction) == KitchenFluid.BOTTLE,
                    "Could not prepare a partially used flask");
            transaction.commit();
        }
        var expected = flask.copy();
        useKitchenBlock(helper, player, pos, flask);
        rack.loadWithComponents(rack.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
        helper.assertTrue(ItemStack.matches(rack.item(1), expected), "The rack must save the flask and its exact fluid content");
        useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
        helper.assertTrue(rack.item(1).isEmpty() && player.getInventory().contains(expected), "The player must get the same flask back");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "feast", timeoutTicks = 240)
    public void surpriseChestOpensAndServesFourBowls(GameTestHelper helper) {
        checkFeast(helper, "chest_of_heart_throbbing_surprise", "heart_throbbing_surprise", Items.CHEST,
                "bowl_of_heart_throbbing_surprise", 12, 3, "minecraft:red_mushroom", "minecraft:red_mushroom",
                "minecraft:honey_bottle", "youkaishomecoming:bowl_of_cream", "youkaishomecoming:udumbara_flower", "minecraft:purple_banner");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "feast", timeoutTicks = 240)
    public void fleshFeastServesFourBowls(GameTestHelper helper) {
        checkFeast(helper, "flesh_feast", "flesh_feast", Items.BOWL, "bowl_of_flesh_feast", 5, 2,
                "youkaishomecoming:raw_flesh_feast", "youkaishomecoming:flesh", "youkaishomecoming:blood_bottle",
                "youkaishomecoming:blood_bottle", "youkaishomecoming:soy_sauce_bottle");
    }

    private static void checkFeast(GameTestHelper helper, String cooked, String served, Item cookingContainer, String meal,
                                   int nutrition, int effects, String... ingredients) {
        var level = helper.getLevel();
        var pos = new BlockPos(1, 2, 1);
        var absolute = helper.absolutePos(pos);
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, vectorwing.farmersdelight.common.registry.ModBlocks.COOKING_POT.get());
        var pot = (vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity) level.getBlockEntity(absolute);
        for (int i = 0; i < ingredients.length; i++) pot.getInventory().setStackInSlot(i,
                BuiltInRegistries.ITEM.get(ResourceLocation.parse(ingredients[i])).getDefaultInstance());
        helper.runAfterDelay(220, () -> {
            helper.assertTrue(pot.useHeldItemOnMeal(cookingContainer.getDefaultInstance()).is(item(cooked)), "Wrong cooked feast");
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            var facing = vectorwing.farmersdelight.common.block.FeastBlock.FACING;
            var servings = vectorwing.farmersdelight.common.block.FeastBlock.SERVINGS;
            helper.setBlock(pos, block(cooked).defaultBlockState().setValue(facing, Direction.EAST));
            if (!cooked.equals(served)) useKitchenBlock(helper, player, pos, ItemStack.EMPTY);
            helper.assertBlockPresent(block(served), pos);
            helper.assertBlockProperty(pos, facing, Direction.EAST);
            var food = item(meal).getDefaultInstance().get(DataComponents.FOOD);
            helper.assertTrue(food != null && food.nutrition() == nutrition && food.effects().size() == effects, "Wrong serving properties");
            for (int i = 4; i > 0; i--) {
                helper.assertBlockProperty(pos, servings, i);
                useKitchenBlock(helper, player, pos, Items.BOWL.getDefaultInstance());
                helper.assertTrue(player.getInventory().contains(item(meal).getDefaultInstance()), "No portion was given");
            }
            helper.assertBlockProperty(pos, servings, 0);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "seafood_cuisine")
    public void preparesTunaNigiri(GameTestHelper helper) {
        checkCuisine(helper, "tuna_nigiri", 2, 0,
                "farmersdelight:cooked_rice", null, "youkaishomecoming:raw_tuna");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "seafood_cuisine")
    public void preparesOtoroNigiri(GameTestHelper helper) {
        checkCuisine(helper, "otoro_nigiri", 2, 0,
                "farmersdelight:cooked_rice", null, "youkaishomecoming:otoro");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "seafood_cuisine")
    public void preparesLoreleiNigiri(GameTestHelper helper) {
        checkCuisine(helper, "lorelei_nigiri", 2, 0,
                "farmersdelight:cooked_rice", null, "youkaishomecoming:kabayaki", "minecraft:dried_kelp");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "seafood_cuisine")
    public void preparesTobikoGunkan(GameTestHelper helper) {
        checkCuisine(helper, "tobiko_gunkan", 2, 0,
                "farmersdelight:cooked_rice", null, "minecraft:dried_kelp", "youkaishomecoming:roe");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "seafood_cuisine")
    public void preparesTekkaMaki(GameTestHelper helper) {
        checkCuisine(helper, "tekka_maki", 1, 3,
                "minecraft:dried_kelp", "farmersdelight:cooked_rice", "youkaishomecoming:soy_sauce_bottle", "youkaishomecoming:raw_tuna", null);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "seafood_cuisine")
    public void preparesRoeCaliforniaRoll(GameTestHelper helper) {
        checkCuisine(helper, "roe_california_roll", 1, 6,
                "youkaishomecoming:california_roll", "youkaishomecoming:crab_roe");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "seafood_cuisine")
    public void preparesSalmonLoverRoll(GameTestHelper helper) {
        checkCuisine(helper, "salmon_lover_roll", 1, 6,
                "youkaishomecoming:california_roll", "youkaishomecoming:crab_roe", "minecraft:salmon", "minecraft:salmon", "minecraft:salmon", null);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "seafood_cuisine")
    public void preparesVolcanoRoll(GameTestHelper helper) {
        checkCuisine(helper, "volcano_roll", 1, 6,
                "youkaishomecoming:california_roll", "youkaishomecoming:soy_sauce_bottle", "youkaishomecoming:raw_tuna", "youkaishomecoming:otoro", "youkaishomecoming:raw_tuna_slice", null);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "seafood_cuisine")
    public void preparesRainbowRoll(GameTestHelper helper) {
        checkCuisine(helper, "rainbow_roll", 1, 6,
                "youkaishomecoming:california_roll", "youkaishomecoming:crab_roe", "minecraft:salmon", "minecraft:cod", "youkaishomecoming:raw_tuna", null);
    }

    private static void checkCuisine(GameTestHelper helper, String name, int count, int slices, String... ingredients) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.OAK_PLANKS);
        helper.setBlock(pos, CuisineBoard.BLOCK);
        var board = (CuisineBoardEntity) level.getBlockEntity(helper.absolutePos(pos));
        for (String ingredient : ingredients) {
            var stack = ingredient == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.get(ResourceLocation.parse(ingredient)).getDefaultInstance();
            useKitchenBlock(helper, player, pos, stack);
            helper.assertTrue(stack.isEmpty(), "The board rejected an ingredient for " + name + ": " + ingredient);
        }
        board.loadWithComponents(board.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
        helper.assertTrue(board.completed().is(item(name)) && board.completed().getCount() == count, "Wrong board result for " + name);
        if (slices > 0) {
            var knife = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:iron_knife")).getDefaultInstance();
            useKitchenBlock(helper, player, pos, knife);
            helper.assertItemEntityCountIs(item(name + "_slice"), pos, 2, slices);
            helper.assertTrue(board.stage() == CuisineBoardEntity.Stage.EMPTY && knife.getDamageValue() == 1, "Incorrect knife behavior");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "food_effects")
    public void koishiMousseBlocksTargetingUntilAttack(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var effect = dev.xkmc.youkaishomecoming.fabric.UnconsciousEffect.EFFECT;
        player.getFoodData().setFoodLevel(4);
        item("koishi_mousse").getDefaultInstance().finishUsingItem(level, player);
        helper.assertTrue(player.hasEffect(effect) && player.getEffect(effect).getDuration() == 400 && !player.canBeSeenAsEnemy(),
                "The mousse must hide the player from targeting for 400 ticks");
        var zombie = helper.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, 2, 2, 2);
        zombie.hurt(level.damageSources().playerAttack(player), 2);
        helper.assertTrue(!player.hasEffect(effect) && player.canBeSeenAsEnemy(), "Attacking must end the mousse effect");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "food_effects")
    public void higiDoughnutImprovesAttributesAndCannotBeCuredWithMilk(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var damage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        var speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        player.getFoodData().setFoodLevel(1);
        item("higi_doughnut").getDefaultInstance().finishUsingItem(level, player);
        var effect = dev.xkmc.youkaishomecoming.fabric.HigiEffect.EFFECT;
        helper.assertTrue(player.hasEffect(effect) && player.getEffect(effect).getDuration() == 1200
                && player.hasEffect(vectorwing.farmersdelight.common.registry.ModEffects.NOURISHMENT), "Incorrect doughnut effects");
        helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.ATTACK_DAMAGE) - damage * 1.1) < 0.00001
                && Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed * 1.1) < 0.00001, "The boosts must be 10%");
        Items.MILK_BUCKET.getDefaultInstance().finishUsingItem(level, player);
        helper.assertTrue(player.hasEffect(effect) && !player.hasEffect(vectorwing.farmersdelight.common.registry.ModEffects.NOURISHMENT),
                "Milk did not preserve Higi or failed to clear Nourishment");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "food_effects")
    public void craftsHigiChocolateWithOriginalIngredients(GameTestHelper helper) {
        expectCraft(helper, 3, 3, List.of(item("matcha").getDefaultInstance(), Items.TWISTING_VINES.getDefaultInstance(),
                Items.PINK_PETALS.getDefaultInstance(), Items.HONEY_BOTTLE.getDefaultInstance(), Items.BLAZE_POWDER.getDefaultInstance(),
                Items.BLUE_ORCHID.getDefaultInstance(), Items.COCOA_BEANS.getDefaultInstance(), Items.COCOA_BEANS.getDefaultInstance(),
                Items.COCOA_BEANS.getDefaultInstance()), item("higi_chocolate"), 3);
        var food = item("higi_chocolate").getDefaultInstance().get(DataComponents.FOOD);
        helper.assertTrue(food != null && food.nutrition() == 4 && food.effects().size() == 1
                && food.effects().getFirst().effect().is(dev.xkmc.youkaishomecoming.fabric.HigiEffect.EFFECT), "Wrong chocolate properties");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "food_effects")
    public void craftsHigiDoughnutWithOriginalIngredients(GameTestHelper helper) {
        expectCraft(helper, 2, 1, List.of(item("doughnut").getDefaultInstance(), item("higi_chocolate").getDefaultInstance()),
                item("higi_doughnut"), 1);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "food_crafting")
    public void podsBagPacksAndUnpacksNinePods(GameTestHelper helper) {
        var pods = item("pods");
        var bag = item("pods_bag");
        expectCraft(helper, 3, 3, Collections.nCopies(9, pods.getDefaultInstance()), bag, 1);
        expectCraft(helper, 1, 1, List.of(bag.getDefaultInstance()), pods, 9);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "food_crafting")
    public void tarteLuneReassemblesFromFourSlices(GameTestHelper helper) {
        expectCraft(helper, 2, 2, Collections.nCopies(4, item("tarte_lune_slice").getDefaultInstance()), item("tarte_lune"), 1);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pot_hints")
    public void stockpotHintsChangeAsIngredientsAndHeatAreAdded(GameTestHelper helper) {
        var pos = new BlockPos(1, 2, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(pos, block("stockpot"));
        var water = dev.xkmc.youkaishomecoming.fabric.IronCookware.hintedItem(block("stockpot").defaultBlockState());
        helper.assertTrue(water == Items.WATER_BUCKET, "Empty stockpot did not suggest a water bucket");
        var serving = dev.xkmc.youkaishomecoming.fabric.IronCookware.hintedItem(block("pot_of_miso_soup").defaultBlockState());
        helper.assertTrue(serving == Items.BOWL, "Finished soup did not suggest a bowl");
        useKitchenBlock(helper, player, pos, Items.WATER_BUCKET.getDefaultInstance());
        var pot = (dev.xkmc.youkaishomecoming.fabric.IronPotEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        helper.assertTrue(pot.hints().stream().flatMap(java.util.Arrays::stream)
                .anyMatch(stack -> stack.is(item("soy_sauce_flask"))), "Stockpot did not suggest an ingredient flask");
        useKitchenBlock(helper, player, pos, item("soy_sauce_flask").getDefaultInstance());
        helper.assertTrue(pot.hints().stream().flatMap(java.util.Arrays::stream)
                .noneMatch(stack -> stack.is(item("soy_sauce_flask"))), "Stockpot suggested already added soy sauce");
        helper.assertTrue(pot.hints().stream().flatMap(java.util.Arrays::stream)
                .anyMatch(stack -> stack.is(item("tofu"))), "Stockpot did not suggest the remaining tofu");
        for (var ingredient : List.of(item("soybean"), item("tofu"), item("tofu"), item("tofu"),
                Items.DRIED_KELP, Items.DRIED_KELP, Items.BROWN_MUSHROOM)) {
            useKitchenBlock(helper, player, pos, ingredient.getDefaultInstance());
        }
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(pot.status() != null && pot.hints().isEmpty(), "Cooking progress did not replace hints");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "iron_pots", timeoutTicks = 150)
    public void stockpotBlendsSoyBrothIntoMiso(GameTestHelper helper) {
        var pos = new BlockPos(1, 2, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, block("stockpot"));
        useKitchenBlock(helper, player, pos, Items.WATER_BUCKET.getDefaultInstance());
        for (var ingredient : List.of(item("soy_sauce_flask"), item("soybean"), item("tofu"), item("tofu"), item("tofu"),
                Items.DRIED_KELP, Items.DRIED_KELP, Items.BROWN_MUSHROOM)) {
            useKitchenBlock(helper, player, pos, ingredient.getDefaultInstance());
        }
        var pot = (dev.xkmc.youkaishomecoming.fabric.IronPotEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        helper.runAfterDelay(50, () -> {
            var soup = pot.soup(0);
            helper.assertTrue(soup.current().sprite().getPath().endsWith("/soy_sauce")
                    && soup.next() != null && soup.next().sprite().getPath().endsWith("/miso")
                    && soup.progress() > 0.35F && soup.progress() < 0.65F, "Soy and miso layers were not blending halfway");
        });
        helper.runAfterDelay(110, () -> {
            var soup = pot.soup(0);
            helper.assertTrue(soup.current().sprite().getPath().endsWith("/miso") && soup.next() == null, "Miso did not finish blending");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "ingredient_animals")
    public void lampreyDropsRawFishAndKeepsBucketData(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(2, 2, 2);
        var lamprey = helper.spawn(dev.xkmc.youkaishomecoming.fabric.LampreyFishing.LAMPREY, pos);
        lamprey.setHealth(2);
        var bucket = lamprey.getBucketItemStack();
        lamprey.saveToBucketTag(bucket);
        var stored = bucket.get(DataComponents.BUCKET_ENTITY_DATA);
        var released = dev.xkmc.youkaishomecoming.fabric.LampreyFishing.LAMPREY.create(level);
        released.loadFromBucketTag(stored.copyTag());
        helper.assertTrue(bucket.is(item("lamprey_bucket")) && released.getHealth() == 2 && released.getMaxHealth() == 3,
                "Wrong lamprey bucket or saved health");
        lamprey.die(level.damageSources().generic());
        helper.assertItemEntityCountIs(item("raw_lamprey"), pos, 2, 1);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "ingredient_animals")
    public void deerDropsVenison(GameTestHelper helper) {
        checkAnimalDrops(helper, dev.xkmc.youkaishomecoming.fabric.animals.GameAnimals.DEER, "raw_venison", 1, 2);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "ingredient_animals")
    public void boarDropsBoarchops(GameTestHelper helper) {
        checkAnimalDrops(helper, dev.xkmc.youkaishomecoming.fabric.animals.GameAnimals.BOAR, "raw_boarchop", 1, 2);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "ingredient_animals")
    public void tunaDropsRawFishAndOtoro(GameTestHelper helper) {
        var pos = checkAnimalDrops(helper, dev.xkmc.youkaishomecoming.fabric.TunaFishing.TUNA, "raw_tuna", 3, 6);
        helper.assertItemEntityCountIs(item("otoro"), pos, 2, 1);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "ingredient_animals")
    public void crabDropsMeatAndDigsInSandAndGravel(GameTestHelper helper) {
        var pos = new BlockPos(2, 2, 2);
        var crab = helper.spawn(dev.xkmc.youkaishomecoming.fabric.crab.CrabFishing.CRAB, pos);
        crab.dig(Blocks.SAND.defaultBlockState());
        var sandItem = crab.getMainHandItem().getItem();
        helper.assertTrue(List.of(Items.STICK, Items.CLAY_BALL, Items.FLINT, Items.IRON_NUGGET).contains(sandItem),
                "Crab did not dig up an item from the sand table");
        crab.dig(Blocks.GRAVEL.defaultBlockState());
        var gravelItem = crab.getMainHandItem().getItem();
        helper.assertTrue(List.of(Items.FLINT, Items.RAW_COPPER, Items.IRON_NUGGET).contains(gravelItem),
                "Crab did not dig up an item from the gravel table");
        crab.die(helper.getLevel().damageSources().generic());
        helper.assertItemEntityCountIs(item("crab"), pos, 2, 1);
        helper.succeed();
    }

    private static BlockPos checkAnimalDrops(GameTestHelper helper, net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob> type,
                                             String name, int minimum, int maximum) {
        var pos = new BlockPos(2, 2, 2);
        var level = helper.getLevel();
        var mob = helper.spawn(type, pos);
        mob.die(level.damageSources().generic());
        var expected = item(name);
        int count = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mob.getBoundingBox().inflate(2),
                entity -> entity.getItem().is(expected)).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        helper.assertTrue(count >= minimum && count <= maximum, "Loot amount for " + name + " was " + count);
        return pos;
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "ingredients")
    public void ancientCityChestHasUdumbaraSeeds(GameTestHelper helper) {
        checkUdumbaraChestLoot(helper, "chests/ancient_city");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "ingredients")
    public void ancientCityIceBoxHasUdumbaraSeeds(GameTestHelper helper) {
        checkUdumbaraChestLoot(helper, "chests/ancient_city_ice_box");
    }

    private static void checkUdumbaraChestLoot(GameTestHelper helper, String path) {
        var level = helper.getLevel();
        var key = net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace(path));
        var table = level.getServer().reloadableRegistries().getLootTable(key);
        var loot = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        boolean found = false;
        for (long seed = 1; seed <= 40; seed++) {
            for (var stack : table.getRandomItems(loot, seed)) {
                if (!stack.is(item("udumbara_seeds"))) continue;
                helper.assertTrue(stack.getCount() >= 2 && stack.getCount() <= 4, "Original chests give two to four seeds");
                found = true;
            }
        }
        helper.assertTrue(found, "No seeds found in " + path);
        helper.succeed();
    }

    private static void checkCookingPot(GameTestHelper helper, String name, int nutrition, Item container, int count,
                                        int effectCount, String... ingredients) {
        var level = helper.getLevel();
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, vectorwing.farmersdelight.common.registry.ModBlocks.COOKING_POT.get());
        var pot = (vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity) level.getBlockEntity(helper.absolutePos(pos));
        for (int i = 0; i < ingredients.length; i++) pot.getInventory().setStackInSlot(i,
                BuiltInRegistries.ITEM.get(ResourceLocation.parse(ingredients[i])).getDefaultInstance());
        helper.runAfterDelay(220, () -> {
            var expected = item(name);
            var meal = container == null ? pot.getInventory().getStackInSlot(
                    vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity.OUTPUT_SLOT)
                    : pot.useHeldItemOnMeal(container.getDefaultInstance());
            helper.assertTrue(meal.is(expected) && (container == null ? meal.getCount() == count : meal.getCount() == 1),
                    "Unexpected output from the Farmer's Delight cooking pot for " + name + ": " + meal);
            var food = meal.get(DataComponents.FOOD);
            helper.assertTrue(food != null && food.nutrition() == nutrition && food.effects().size() == effectCount,
                    "Mismatched food properties for " + name);
            if (container != null) {
                var player = helper.makeMockPlayer(GameType.SURVIVAL);
                player.getFoodData().setFoodLevel(0);
                helper.assertTrue(meal.finishUsingItem(level, player).is(container), "Eating did not return " + container);
                if (container == item("saucer")) {
                    var platePos = new BlockPos(3, 2, 1);
                    helper.setBlock(platePos.below(), Blocks.OAK_PLANKS);
                    helper.setBlock(platePos, block(name));
                    player.getFoodData().setFoodLevel(0);
                    useKitchenBlock(helper, player, platePos, ItemStack.EMPTY);
                    helper.assertBlockPresent(block("saucer"), platePos);
                    helper.assertTrue(player.getFoodData().getFoodLevel() == nutrition
                            && player.getActiveEffects().size() == effectCount, "Eating from the placed plate did not match the item");
                }
            }
            helper.succeed();
        });
    }

    private static void useKitchenBlock(GameTestHelper helper, Player player, BlockPos pos, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var absolute = helper.absolutePos(pos);
        helper.useBlock(pos, player, new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tea", timeoutTicks = 1200)
    public void kettleBoilsAndBottlesTeaAfterReload(GameTestHelper helper) {
        var level = helper.getLevel();
        var relative = new BlockPos(1, 2, 1);
        var absolute = helper.absolutePos(relative);
        helper.setBlock(relative.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(relative, Kettle.BLOCK);
        var kettle = (KettleEntity) level.getBlockEntity(absolute);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, PotionContents.createItemStack(Items.POTION, Potions.WATER));
        helper.useBlock(relative, player);
        helper.assertTrue(kettle.tank().getAmount() == KitchenFluid.BOTTLE, "A water bottle did not add 250 mB");
        var storage = FluidStorage.SIDED.find(level, absolute, Direction.NORTH);
        var water = FluidVariant.of(Fluids.WATER);
        try (var transaction = Transaction.openOuter()) {
            helper.assertTrue(storage != null && storage.insert(water, FluidConstants.BUCKET, transaction) == FluidConstants.BUCKET - KitchenFluid.BOTTLE,
                    "Tank did not expose a reusable one-bucket transfer capacity");
            transaction.commit();
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CORNFLOWER, 5));
        for (int i = 0; i < 5; i++) helper.useBlock(relative, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1
                && kettle.overlayItems().subList(0, 4).stream().allMatch(stack -> stack.is(Items.CORNFLOWER) && stack.getCount() == 1),
                "The kettle must take exactly one ingredient per slot");
        helper.runAfterDelay(440, () -> {
            var tag = kettle.saveWithoutMetadata(level.registryAccess());
            int heat = kettle.heat();
            kettle.loadWithComponents(tag, level.registryAccess());
            helper.assertTrue(heat > 400 && heat < 460 && kettle.heat() == heat && kettle.progress() == 0
                    && kettle.tank().getAmount() == FluidConstants.BUCKET && kettle.tank().getResource().equals(water),
                    "Reload lost heating or kettle fluid");
        });
        helper.runAfterDelay(1040, () -> helper.assertTrue(kettle.heat() == 1000 && kettle.progress() > 0,
                "Brewing did not start after a full bucket reached temperature"));
        helper.runAfterDelay(1110, () -> {
            var tea = item("cornflower_tea");
            var variant = FluidVariant.of(BuiltInRegistries.FLUID.get(YoukaisHomecoming.id("cornflower_tea")));
            helper.assertTrue(kettle.tank().getResource().equals(variant) && kettle.tank().getAmount() == FluidConstants.BUCKET
                    && kettle.heat() == 0 && kettle.overlayItems().getLast().getCount() == 4, "Recipe did not produce four servings");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 4));
            helper.useBlock(relative, player);
            helper.assertTrue(kettle.tank().getAmount() == 3 * KitchenFluid.BOTTLE && player.getInventory().contains(tea.getDefaultInstance()),
                    "A glass bottle did not fill from the kettle");
            player.setItemInHand(InteractionHand.MAIN_HAND, tea.getDefaultInstance());
            var container = ContainerItemContext.ofPlayerHand(player, InteractionHand.MAIN_HAND);
            var bottled = container.find(FluidStorage.ITEM);
            try (var transaction = Transaction.openOuter()) {
                helper.assertTrue(bottled != null && bottled.extract(variant, KitchenFluid.BOTTLE - 1, transaction) == 0
                        && bottled.extract(variant, KitchenFluid.BOTTLE, transaction) == KitchenFluid.BOTTLE,
                        "A bottled drink did not expose its exact volume through Fabric transfer");
                transaction.commit();
            }
            helper.assertTrue(container.getItemVariant().isOf(Items.GLASS_BOTTLE), "Fluid extraction did not leave an empty bottle");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.assertTrue(AttackBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, absolute, Direction.UP)
                    == InteractionResult.SUCCESS && player.getMainHandItem().is(Kettle.ITEM), "Empty-hand click did not pack the kettle");
            helper.assertBlockPresent(Blocks.AIR, relative);
            var packed = player.getMainHandItem().copy();
            helper.setBlock(relative, Kettle.BLOCK);
            Kettle.BLOCK.setPlacedBy(level, absolute, level.getBlockState(absolute), player, packed);
            var placed = (KettleEntity) level.getBlockEntity(absolute);
            helper.assertTrue(placed.tank().getResource().equals(variant) && placed.tank().getAmount() == 3 * KitchenFluid.BOTTLE,
                    "Placing a packed kettle changed its fluid");
            player.removeAllEffects();
            helper.assertTrue(tea.getDefaultInstance().finishUsingItem(level, player).is(Items.GLASS_BOTTLE)
                    && player.getEffect(MobEffects.REGENERATION).getDuration() == 200, "Cornflower tea lost its original effect");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tea")
    public void teaBushHarvestsLeavesFlowersAndSeeds(GameTestHelper helper) {
        var level = helper.getLevel();
        var wilds = level.registryAccess().registryOrThrow(Registries.BIOME)
                .getHolderOrThrow(Biomes.MEADOW).value().getGenerationSettings().features()
                .get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal());
        helper.assertTrue(wilds.stream().anyMatch(feature -> feature.is(YoukaisHomecoming.id("tea"))), "Missing wild tea generation");
        var soil = new BlockPos(1, 1, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var crop = (CropBlock) TeaGarden.TEA;
        helper.setBlock(soil, Blocks.FARMLAND);
        plant(helper, player, soil, item("tea_seeds"));
        helper.assertBlockPresent(Blocks.AIR, soil.above());
        helper.setBlock(soil, Blocks.PODZOL);
        plant(helper, player, soil, item("tea_seeds"));
        helper.assertBlockPresent(crop, soil.above());
        String[] harvests = {"tea_leaves", "camellia", "tea_seeds"};
        for (int i = 0; i < harvests.length; i++) {
            var base = soil.above();
            var mature = crop.getStateForAge(6 + i);
            helper.setBlock(base, mature);
            helper.setBlock(base.above(), mature.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.useBlock(base.above(), player);
            helper.assertItemEntityPresent(item(harvests[i]), base, 2);
            helper.assertBlockPresent(Blocks.AIR, base.above());
            helper.assertTrue(crop.getAge(level.getBlockState(helper.absolutePos(base))) == 4, "Tea harvest did not reset the crop");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tea", timeoutTicks = 270)
    public void teaLeavesAndFilledBreadsUseTheirOriginalProcesses(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipes = level.getRecipeManager();
        for (String name : List.of("black_tea", "cornflower_tea", "genmai_tea", "green_tea", "green_water",
                "oolong_tea", "saidi_tea", "sakura_honey_tea", "tea_mocha", "white_tea")) {
            var recipe = recipes.byKey(YoukaisHomecoming.id("kettle/" + name)).orElseThrow();
            helper.assertTrue(recipe.value() instanceof dev.xkmc.youkaishomecoming.fabric.KettleRecipe tea
                    && tea.time() == 100 && tea.result().amount() == 1000
                    && BuiltInRegistries.FLUID.getKey(tea.result().fluid()).equals(YoukaisHomecoming.id(name)), "Wrong kettle recipe for " + name);
        }
        for (String id : List.of("cooking/bun", "cooking/oyaki", "cutting/green_tea_leaves")) {
            helper.assertTrue(recipes.byKey(YoukaisHomecoming.id(id)).isPresent(), "Missing recipe " + id);
        }
        var raw = item("tea_leaves");
        expectCraft(helper, 3, 3, Collections.nCopies(9, raw.getDefaultInstance()), item("tea_leaf_bag"), 1);
        expectCraft(helper, 1, 1, List.of(item("tea_leaf_bag").getDefaultInstance()), raw, 9);
        var dough = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:wheat_dough")).getDefaultInstance();
        var cabbage = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:cabbage")).getDefaultInstance();
        var onion = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:onion")).getDefaultInstance();
        expectCraft(helper, 3, 2, List.of(dough, dough, cabbage, onion, item("soybean").getDefaultInstance(), ItemStack.EMPTY),
                item("raw_bun"), 4);
        expectCraft(helper, 2, 2, List.of(dough, dough, onion, Items.BROWN_MUSHROOM.getDefaultInstance()), item("raw_oyaki"), 4);
        var pos = new BlockPos(1, 2, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, Steamer.POT);
        useSteamer(helper, player, pos, Items.WATER_BUCKET.getDefaultInstance());
        useSteamer(helper, player, pos, Steamer.RACK.asItem().getDefaultInstance());
        useSteamer(helper, player, pos, raw.getDefaultInstance());
        useSteamer(helper, player, pos, item("raw_bun").getDefaultInstance());
        useSteamer(helper, player, pos, item("raw_oyaki").getDefaultInstance());
        useSteamer(helper, player, pos, Steamer.LID.asItem().getDefaultInstance());
        helper.runAfterDelay(190, () -> {
            var steamer = steamer(helper, pos);
            helper.assertTrue(steamer.item(0, 0).is(item("green_tea_leaves")) && steamer.item(0, 1).is(item("bun"))
                    && steamer.item(0, 2).is(item("oyaki")), "Steam did not process the tea leaves and breads");
            helper.assertTrue(steamer.item(0, 1).get(DataComponents.FOOD).nutrition() == 8
                    && steamer.item(0, 2).get(DataComponents.FOOD).nutrition() == 6, "Breads lost their original nutrition");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tea", timeoutTicks = 30)
    public void teaEffectsKeepTheirDefensiveAndDrinkingRules(GameTestHelper helper) {
        var level = helper.getLevel();
        var cow = helper.spawn(net.minecraft.world.entity.EntityType.COW, 1, 2, 1);
        var black = item("black_tea").getDefaultInstance();
        black.finishUsingItem(level, cow);
        helper.assertTrue(!cow.addEffect(new MobEffectInstance(MobEffects.WITHER, 200)), "Black tea did not block wither");
        float health = cow.getHealth();
        cow.hurt(level.damageSources().generic(), 3);
        helper.assertTrue(Math.abs(health - cow.getHealth() - 2) < 0.01F, "Black tea should block one point of applicable damage");

        var sheep = helper.spawn(net.minecraft.world.entity.EntityType.SHEEP, 2, 2, 1);
        item("white_tea").getDefaultInstance().finishUsingItem(level, sheep);
        sheep.igniteForSeconds(4);
        float sheepHealth = sheep.getHealth();
        helper.assertTrue(!sheep.hurt(level.damageSources().onFire(), 3) && sheep.getHealth() == sheepHealth,
                "White tea should prevent fire damage");

        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var attributes = player.getAttributeValue(Attributes.ATTACK_SPEED);
        var tea = item("green_tea").getDefaultInstance();
        tea.finishUsingItem(level, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, item("oolong_tea").getDefaultInstance());
        helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.ATTACK_SPEED) / attributes - 1.1) < 0.001
                && player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL,
                "Green tea lost its attack speed or allowed another sobering drink");
        var juice = item("green_water").getDefaultInstance().get(DataComponents.FOOD);
        helper.assertTrue(juice.effects().getFirst().probability() == 0.1F
                && juice.effects().getFirst().effect().getDuration() == 600, "Green water lost its original effect chance or duration");
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(!sheep.isOnFire(), "White tea did not put out existing fire");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "moka", timeoutTicks = 350)
    public void mokaBrewsDuplicateIngredientsAfterHeatAndReload(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, MokaPot.BLOCK);
        var pot = (MokaEntity) level.getBlockEntity(helper.absolutePos(pos));
        var powder = item("coffee_powder");
        pot.inventory().setItem(2, new ItemStack(powder, 2));
        helper.runAfterDelay(24, () -> {
            helper.assertTrue(pot.progress() > 0 && pot.total() == 200, "A single occupied input should brew espresso");
            pot.inventory().setItem(1, powder.getDefaultInstance());
        });
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(pot.progress() >= 32 && pot.progress() <= 38, "Changing the brew retained the previous recipe's progress");
            helper.setBlock(pos.below(), Blocks.STONE);
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(pot.progress() == 0 && pot.meal().isEmpty(), "Cooling should reduce brewing progress by two each tick");
            helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        });
        helper.runAfterDelay(115, () -> {
            var data = pot.saveWithoutMetadata(level.registryAccess());
            int progress = pot.progress();
            pot.loadWithComponents(data, level.registryAccess());
            helper.assertTrue(progress > 0 && pot.progress() == progress
                    && pot.inventory().getItem(1).is(powder) && pot.inventory().getItem(2).getCount() == 2
                    && pot.inventory().getItem(0).isEmpty(), "Reload lost brewing progress or sparse inputs");
        });
        helper.runAfterDelay(285, () -> {
            helper.assertTrue(pot.meal().is(item("ristretto")) && pot.inventory().getItem(2).getCount() == 1,
                    "Ristretto did not consume one portion of powder per occupied input");
            helper.assertTrue(level.getBlockState(pot.getBlockPos()).getAnalogOutputSignal(level, pot.getBlockPos()) > 0,
                    "The moka pot did not update its comparator signal");
            var clone = MokaPot.BLOCK.getCloneItemStack(level, pot.getBlockPos(), pot.getBlockState());
            level.destroyBlock(pot.getBlockPos(), true);
            helper.assertItemEntityPresent(powder, pos, 2);
            helper.assertItemEntityNotPresent(item("ristretto"), pos, 2);
            var boxes = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(pot.getBlockPos()).inflate(2), entity -> entity.getItem().is(MokaPot.ITEM));
            helper.assertTrue(boxes.size() == 1, "Breaking did not drop the moka pot");
            var dropped = boxes.getFirst().getItem();
            helper.assertTrue(ItemStack.isSameItemSameComponents(clone, dropped), "Pick block and loot disagreed about stored coffee");
            helper.setBlock(pos, MokaPot.BLOCK);
            var replaced = (MokaEntity) level.getBlockEntity(pot.getBlockPos());
            replaced.applyComponentsFromItemStack(dropped);
            helper.assertTrue(replaced.meal().is(item("ristretto")) && replaced.servingContainer().is(Items.GLASS_BOTTLE),
                    "Moving the pot lost the unbottled drink or container");
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 2));
            helper.useBlock(pos, player);
            helper.assertTrue(player.getMainHandItem().getCount() == 1 && replaced.meal().isEmpty()
                    && player.getInventory().contains(item("ristretto").getDefaultInstance()),
                    "Using a bottle directly on the moka pot did not serve the drink");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "moka", timeoutTicks = 240)
    public void mokaCanBeAutomatedAndReturnsReusedContainers(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, MokaPot.BLOCK);
        var pot = (MokaEntity) level.getBlockEntity(helper.absolutePos(pos));
        var input = ItemStorage.SIDED.find(level, pot.getBlockPos(), Direction.NORTH);
        var output = ItemStorage.SIDED.find(level, pot.getBlockPos(), Direction.UP);
        var bottle = ItemVariant.of(Items.GLASS_BOTTLE);
        var espresso = ItemVariant.of(item("espresso"));
        helper.assertTrue(input != null && output != null, "Moka pot did not expose item transfer");
        try (var transaction = Transaction.openOuter()) {
            helper.assertTrue(input.insert(bottle, 2, transaction) == 2
                    && input.insert(espresso, 1, transaction) == 1 && input.extract(espresso, 1, transaction) == 0
                    && output.insert(espresso, 1, transaction) == 0, "Wrong sided storage or routing");
            transaction.commit();
        }
        helper.assertTrue(pot.inventory().getItem(MokaEntity.CONTAINER_SLOT).getCount() == 2
                && pot.inventory().getItem(0).is(item("espresso")), "Automation put containers or ingredients in the wrong slot");
        helper.runAfterDelay(205, () -> {
            var americano = ItemVariant.of(item("americano"));
            helper.assertTrue(pot.meal().isEmpty() && pot.inventory().getItem(MokaEntity.OUTPUT_SLOT).getCount() == 2,
                    "The stored bottles did not portion the two servings");
            try (var transaction = Transaction.openOuter()) {
                helper.assertTrue(output.extract(americano, 2, transaction) == 2, "Automation could not extract brewed coffee");
            }
            helper.assertTrue(pot.inventory().getItem(MokaEntity.OUTPUT_SLOT).getCount() == 2,
                    "An aborted transfer changed the output");
            helper.assertItemEntityCountIs(Items.GLASS_BOTTLE, pos, 8, 1);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "moka", timeoutTicks = 30)
    public void coffeeMatchesDrinkEffectsAndServingCounts(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipes = level.getRecipeManager().getAllRecipesFor(MokaPot.RECIPE);
        helper.assertTrue(recipes.size() == 16 && recipes.stream().allMatch(recipe -> recipe.value().time() == 200),
                "Moka recipe set or brewing time differs from the original");
        helper.assertTrue(level.getRecipeManager().byKey(YoukaisHomecoming.id("cooking/bowl_of_cream")).isPresent(), "Missing the cream cooking pot recipe");
        expectCraft(helper, 3, 3, List.of(Items.IRON_NUGGET.getDefaultInstance(), item("coffee_powder").getDefaultInstance(),
                Items.IRON_NUGGET.getDefaultInstance(), Items.IRON_INGOT.getDefaultInstance(), Items.WATER_BUCKET.getDefaultInstance(),
                Items.IRON_INGOT.getDefaultInstance(), Items.IRON_NUGGET.getDefaultInstance(), Items.DEEPSLATE.getDefaultInstance(),
                Items.IRON_NUGGET.getDefaultInstance()), MokaPot.ITEM, 1);
        expectCraft(helper, 3, 1, List.of(item("espresso").getDefaultInstance(), item("ice_cube").getDefaultInstance(),
                item("bowl_of_cream").getDefaultInstance()), item("affogato"), 1);
        var attack = Attributes.ATTACK_DAMAGE;
        var caffeinated = BuiltInRegistries.MOB_EFFECT.getHolder(YoukaisHomecoming.id("caffeinated")).orElseThrow();
        var sober = BuiltInRegistries.MOB_EFFECT.getHolder(YoukaisHomecoming.id("sober")).orElseThrow();
        String[] drinks = {"espresso", "americano", "ristretto", "latte", "affogato", "con_panna", "cappuccino", "macchiato", "mocha"};
        int[] strengths = {2, 1, 3, 1, 1, 2, 1, 1, 1};
        int[] nutrition = {0, 0, 0, 4, 2, 2, 5, 5, 6};
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        double damage = player.getAttributeValue(attack);
        for (int i = 0; i < drinks.length; i++) {
            var coffee = item(drinks[i]).getDefaultInstance();
            var food = coffee.get(DataComponents.FOOD);
            helper.assertTrue(coffee.getUseAnimation() == UseAnim.DRINK && coffee.getMaxStackSize() == 16 && food != null
                    && food.nutrition() == nutrition[i] && food.canAlwaysEat()
                    && food.eatDurationTicks() == (nutrition[i] >= strengths[i] ? 16 : 32),
                    "Wrong drink properties for " + drinks[i]);
            var remainder = coffee.finishUsingItem(level, player);
            helper.assertTrue(remainder.is(Items.GLASS_BOTTLE) && player.getEffect(caffeinated).getAmplifier() == strengths[i] - 1
                    && player.getEffect(caffeinated).getDuration() == 1200 && player.getEffect(sober).getDuration() == strengths[i] * 1200
                    && Math.abs(player.getAttributeValue(attack) / damage - (1 + strengths[i] * 0.1)) < 0.001,
                    "Wrong caffeine, sobriety, or bottle behavior for " + drinks[i]);
            player.setItemInHand(InteractionHand.MAIN_HAND, item(drinks[i]).getDefaultInstance());
            helper.assertTrue(player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL,
                    "Player could drink another coffee while sober");
            var comfort = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse("farmersdelight:comfort"));
            if (comfort.isPresent()) helper.assertTrue(player.hasEffect(comfort.get()) == (i >= 4), "Wrong cream effect");
            player.removeAllEffects();
        }
        var cow = helper.spawn(net.minecraft.world.entity.EntityType.COW, 1, 2, 1);
        cow.addEffect(new MobEffectInstance(DanmakuGraze.YOUKAIFIED, 40));
        cow.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 40));
        cow.addEffect(new MobEffectInstance(sober, 40));
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(!cow.hasEffect(DanmakuGraze.YOUKAIFIED) && !cow.hasEffect(MobEffects.CONFUSION)
                    && !cow.addEffect(new MobEffectInstance(DanmakuGraze.YOUKAIFIED, 40)),
                    "Sobriety failed to remove or block transformation and nausea");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "moka")
    public void mokaKitCraftsAndWaterlogsAsFurniture(GameTestHelper helper) {
        var kit = MokaPot.KIT.asItem();
        expectCraft(helper, 3, 3, List.of(Items.IRON_NUGGET.getDefaultInstance(), Items.BLACK_DYE.getDefaultInstance(),
                Items.IRON_NUGGET.getDefaultInstance(), Items.IRON_INGOT.getDefaultInstance(), ItemStack.EMPTY,
                Items.IRON_INGOT.getDefaultInstance(), Items.TERRACOTTA.getDefaultInstance(), Items.DEEPSLATE.getDefaultInstance(),
                Items.TERRACOTTA.getDefaultInstance()), kit, 1);
        var soil = new BlockPos(1, 1, 1);
        helper.setBlock(soil, Blocks.STONE);
        helper.setBlock(soil.above(), Blocks.WATER);
        plant(helper, helper.makeMockPlayer(GameType.SURVIVAL), soil, kit);
        helper.assertBlockPresent(MokaPot.KIT, soil.above());
        helper.assertBlockProperty(soil.above(), BlockStateProperties.WATERLOGGED, true);
        var level = helper.getLevel();
        var pos = helper.absolutePos(soil.above());
        helper.assertTrue(level.getBlockEntity(pos) == null && level.getFluidState(pos).isSource(),
                "The display kit should be decorative and preserve its source water");
        level.destroyBlock(pos, true);
        helper.assertItemEntityPresent(kit, soil.above(), 2);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "steamer", timeoutTicks = 1050)
    public void steamerCooksAfterHeatingThroughOneConductor(GameTestHelper helper) {
        var level = helper.getLevel();
        var location = new BlockPos(1, 3, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(location, Steamer.POT);
        var steamer = steamer(helper, location);
        helper.assertTrue("no_heat".equals(steamer.diagnostic()), "Missing cold-pot hint");
        helper.setBlock(location.below(2), Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false));
        helper.setBlock(location.east().below(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(location.below(), Blocks.HOPPER);
        helper.assertBlockProperty(location.below(), BlockStateProperties.ENABLED, false);
        helper.assertTrue("no_heat".equals(steamer.diagnostic()), "An unlit source heated through the hopper");
        helper.setBlock(location.below(2), Blocks.CAMPFIRE);
        helper.assertTrue("no_water".equals(steamer.diagnostic()), "Heat did not conduct through the hopper");
        useSteamer(helper, player, location, Items.WATER_BUCKET.getDefaultInstance());
        helper.assertTrue(steamer.hasWater() && player.getMainHandItem().is(Items.BUCKET)
                && "no_rack".equals(steamer.diagnostic()), "Filling pot did not return the bucket or update the hint");
        useSteamer(helper, player, location, Steamer.RACK.asItem().getDefaultInstance());
        helper.assertTrue("no_cap".equals(steamer.diagnostic()), "Missing open-rack hint");

        var storage = ItemStorage.SIDED.find(level, steamer.getBlockPos(), Direction.NORTH);
        helper.assertTrue(storage != null, "Steamer did not expose sided storage");
        var potato = ItemVariant.of(Items.POTATO);
        try (var transaction = Transaction.openOuter()) {
            helper.assertTrue(storage.insert(potato, 1, transaction) == 1, "Could not simulate insertion");
        }
        helper.assertTrue(steamer.item(0, 0).isEmpty(), "Aborted transaction added food");
        try (var transaction = Transaction.openOuter()) {
            helper.assertTrue(storage.insert(ItemVariant.of(Items.IRON_INGOT), 1, transaction) == 0
                    && storage.insert(potato, 1, transaction) == 1 && storage.extract(potato, 1, transaction) == 0,
                    "Automated storage admitted a non-food or extracted an uncooked potato");
            transaction.commit();
        }
        helper.runAfterDelay(80, () -> {
            var save = steamer.saveWithoutMetadata(level.registryAccess());
            var slot = save.getCompound("Processing").getCompound("0");
            double progress = slot.getDouble("Progress");
            helper.assertTrue(progress > 14 && progress < 18, "Unexpected open steamer progress " + progress);
            steamer.loadWithComponents(save, level.registryAccess());
            helper.assertTrue(steamer.item(0, 0).is(Items.POTATO)
                    && steamer.saveWithoutMetadata(level.registryAccess()).getCompound("Processing").getCompound("0")
                    .getDouble("Progress") == progress, "Reload lost contents or cooking progress");
        });
        helper.runAfterDelay(1010, () -> {
            try (var transaction = Transaction.openOuter()) {
                helper.assertTrue(storage.extract(ItemVariant.of(Items.BAKED_POTATO), 1, transaction) == 1,
                        "An open steamer did not finish cooking or allow extraction");
                transaction.commit();
            }
            helper.assertTrue(steamer.item(0, 0).isEmpty() && steamer.hasWater(), "Extraction lost water or retained food");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "steamer", timeoutTicks = 225)
    public void steamerAssemblesAndCooksCappedLayers(GameTestHelper helper) {
        var pos = new BlockPos(1, 2, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, Steamer.POT);
        useSteamer(helper, player, pos, Items.WATER_BUCKET.getDefaultInstance());
        useSteamer(helper, player, pos, Steamer.RACK.asItem().getDefaultInstance());
        useSteamer(helper, player, pos, Items.POTATO.getDefaultInstance());
        useSteamer(helper, player, pos, Steamer.LID.asItem().getDefaultInstance());
        helper.assertTrue(steamer(helper, pos).diagnostic() == null, "Attached lid did not cap the column");
        useSteamer(helper, player, pos, Steamer.RACK.asItem().getDefaultInstance());
        helper.assertBlockPresent(Steamer.LID, pos.above());
        useSteamer(helper, player, pos, Steamer.RACK.asItem().getDefaultInstance());
        helper.assertBlockPresent(Steamer.RACK, pos.above());
        helper.assertTrue(steamer(helper, pos).diagnostic() == null, "Expanding the rack lost its lid");
        player.setShiftKeyDown(true);
        useSteamer(helper, player, pos, ItemStack.EMPTY);
        player.setShiftKeyDown(false);
        helper.assertTrue(steamer(helper, pos).rackCount() == 2 && steamer(helper, pos).item(0, 0).is(Items.POTATO),
                "Removing a lower rack altered the column");
        helper.runAfterDelay(190, () -> {
            var steamer = steamer(helper, pos);
            helper.assertTrue(steamer.item(0, 0).is(Items.BAKED_POTATO), "Capped pot did not cook faster");
            helper.assertTrue(helper.getLevel().getServer().getAdvancements().get(YoukaisHomecoming.id("main/steamer")) != null
                    && helper.getLevel().getServer().getAdvancements().get(YoukaisHomecoming.id("main/max_steamer")) != null,
                    "Steaming advancement tree did not load");
            helper.getLevel().destroyBlock(steamer.getBlockPos(), true);
            helper.assertItemEntityPresent(Items.BAKED_POTATO, pos.above(), 2);
            helper.assertItemEntityPresent(Steamer.POT.asItem(), pos, 2);
            helper.assertBlockPresent(Blocks.AIR, pos.above());
            helper.assertItemEntityCountIs(Steamer.RACK.asItem(), pos, 2, 3);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "steamer")
    public void steamerUsesEighteenLayersAndReportsOverflow(GameTestHelper helper) {
        var pos = new BlockPos(1, 2, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, Steamer.POT);
        useSteamer(helper, player, pos, Items.WATER_BUCKET.getDefaultInstance());
        for (int i = 0; i < 18; i++) useSteamer(helper, player, pos, Steamer.RACK.asItem().getDefaultInstance());
        var top = steamer(helper, pos.above(4));
        helper.assertTrue(top.rackCount() == 4 && "no_cap".equals(top.diagnostic()), "The eighteenth rack was unavailable");
        var storage = ItemStorage.SIDED.find(helper.getLevel(), top.getBlockPos(), Direction.UP);
        helper.assertTrue(storage != null, "Top rack did not expose whole-column storage");
        try (var transaction = Transaction.openOuter()) {
            helper.assertTrue(storage.insert(ItemVariant.of(Items.POTATO), 73, transaction) == 72,
                    "The column did not expose four slots for each rack");
        }
        useSteamer(helper, player, pos, Steamer.RACK.asItem().getDefaultInstance());
        helper.assertTrue("too_many".equals(top.diagnostic()), "An oversized steamer did not display the warning");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "steamer")
    public void steamerRecipesLoadWithTheirDependencies(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        for (var id : List.of("steamer_pot", "steamer_rack_from_bamboo_block_stonecutting",
                "steamer_lid_from_planks_stonecutting", "baked_potato_from_potato_steaming")) {
            helper.assertTrue(recipes.byKey(YoukaisHomecoming.id(id)).isPresent(), "Missing recipe " + id);
        }
        for (var id : List.of("chicken_cuts", "cod_slice", "salmon_slice")) {
            var key = YoukaisHomecoming.id("cooked_" + id + "_from_" + id + "_steaming");
            var recipe = recipes.byKey(key).orElseThrow();
            var result = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:cooked_" + id));
            helper.assertTrue(recipe.value().getResultItem(helper.getLevel().registryAccess()).is(result),
                    "Wrong output for " + key);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "steamer", timeoutTicks = 225)
    public void mantouUsesTaggedDoughAndKeepsItsFoodProperties(GameTestHelper helper) {
        var level = helper.getLevel();
        var key = YoukaisHomecoming.id("mantou_from_foods_dough_steaming");
        var recipe = level.getRecipeManager().byKey(key);
        var doughTag = net.minecraft.tags.TagKey.create(Registries.ITEM, ResourceLocation.parse("c:foods/dough"));
        var grains = net.minecraft.tags.TagKey.create(Registries.ITEM, ResourceLocation.parse("diet:grains"));
        var mantou = item("mantou");
        helper.assertTrue(mantou.builtInRegistryHolder().is(grains), "Mantou lost its Diet grains tag");
        var tag = BuiltInRegistries.ITEM.getTag(doughTag);
        var dough = tag.flatMap(values -> values.stream().findFirst());
        helper.assertTrue(dough.isEmpty() || recipe.isPresent(), "Mantou recipe did not load with available dough");
        if (dough.isEmpty()) {
            helper.assertTrue(recipe.isEmpty() || recipe.orElseThrow().value().isIncomplete(),
                    "Mantou was craftable without a dough provider");
            helper.succeed();
            return;
        }
        var pos = new BlockPos(1, 2, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(pos.below(), Blocks.MAGMA_BLOCK);
        helper.setBlock(pos, Steamer.POT);
        useSteamer(helper, player, pos, Items.WATER_BUCKET.getDefaultInstance());
        useSteamer(helper, player, pos, Steamer.RACK.asItem().getDefaultInstance());
        useSteamer(helper, player, pos, dough.orElseThrow().value().getDefaultInstance());
        useSteamer(helper, player, pos, Steamer.LID.asItem().getDefaultInstance());
        helper.runAfterDelay(190, () -> {
            var cooked = steamer(helper, pos).item(0, 0);
            var food = cooked.get(DataComponents.FOOD);
            helper.assertTrue(cooked.is(mantou) && food != null && food.nutrition() == 6
                    && Math.abs(food.saturation() - 7.2F) < 0.001F && food.eatDurationTicks() == 32
                    && !food.canAlwaysEat() && food.effects().isEmpty(), "Mantou did not preserve its original food properties");
            helper.succeed();
        });
    }

    private static SteamerEntity steamer(GameTestHelper helper, BlockPos relative) {
        return (SteamerEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relative));
    }

    private static void useSteamer(GameTestHelper helper, Player player, BlockPos location, ItemStack stack) {
        var pos = helper.absolutePos(location);
        var steamer = steamer(helper, location);
        double y = (steamer.height() * 4
                + (steamer.getBlockState().getValues().entrySet().stream()
                .anyMatch(entry -> entry.getKey().getName().equals("capped") && Boolean.TRUE.equals(entry.getValue())) ? 1 : 0)) / 16.0;
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.useBlock(location, player, new BlockHitResult(new Vec3(pos.getX() + 0.3, pos.getY() + y, pos.getZ() + 0.3),
                Direction.UP, pos, false));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "coffea")
    public void wildCoffeeSpawnsAndDropsBerries(GameTestHelper helper) {
        var level = helper.getLevel();
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        var jungleFeatures = biomes.getHolderOrThrow(Biomes.JUNGLE).value().getGenerationSettings().features()
                .get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal());
        helper.assertTrue(jungleFeatures.stream().anyMatch(feature -> feature.is(YoukaisHomecoming.id("coffea"))),
                "Wild coffee must be attached to jungle generation");
        var relative = new BlockPos(1, 2, 1);
        helper.setBlock(relative.below(), Blocks.GRASS_BLOCK);
        var position = helper.absolutePos(relative);
        var wild = block("wild_coffea");
        DoublePlantBlock.placeAt(level, wild.defaultBlockState(), position, Block.UPDATE_ALL);
        helper.assertBlockPresent(wild, relative.above());
        level.destroyBlock(position, true);
        helper.assertBlockPresent(Blocks.AIR, relative.above());
        helper.assertItemEntityPresent(item("coffee_berries"), relative, 2);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "coffea")
    public void coffeaGrowsInTwoHalvesAndRegrowsAfterHarvest(GameTestHelper helper) {
        var level = helper.getLevel();
        var coffea = (CropBlock) block("coffea");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var soil = new BlockPos(1, 1, 1);
        var root = soil.above();
        var top = root.above();
        helper.setBlock(soil, Blocks.FARMLAND);
        plant(helper, player, soil, item("green_coffee_bean"));
        helper.assertBlockPresent(Blocks.AIR, root);
        helper.setBlock(soil, Blocks.PODZOL);
        plant(helper, player, soil, item("green_coffee_bean"));
        helper.assertBlockPresent(coffea, root);
        var rootPos = helper.absolutePos(root);
        helper.setBlock(root, coffea.getStateForAge(5));
        helper.setBlock(top, Blocks.STONE);
        coffea.growCrops(level, rootPos, level.getBlockState(rootPos));
        helper.assertTrue(coffea.getAge(level.getBlockState(rootPos)) == 5, "Coffee grew through a solid block");
        helper.setBlock(top, Blocks.AIR);
        for (int attempt = 0; attempt < 6; attempt++) coffea.growCrops(level, rootPos, level.getBlockState(rootPos));
        helper.assertTrue(coffea.getAge(level.getBlockState(rootPos)) == 11, "Coffee did not reach maturity");
        helper.assertBlockProperty(top, BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
        helper.assertTrue(coffea.getAge(level.getBlockState(rootPos.above())) == 11, "Top age did not match base");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(top, player);
        helper.assertTrue(coffea.getAge(level.getBlockState(rootPos)) == 8
                && coffea.getAge(level.getBlockState(rootPos.above())) == 8, "Harvest did not reset both coffee halves");
        helper.assertItemEntityPresent(item("coffee_berries"), root, 2);
        var seed = item("green_coffee_bean").getDefaultInstance();
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(seed), level).orElseThrow();
        helper.assertTrue(recipe.value().assemble(new SingleRecipeInput(seed), level.registryAccess()).is(item("coffee_beans")),
                "Furnace did not roast green coffee beans");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "drying_rack", timeoutTicks = 300)
    public void rackPausesUnderCoverAndPersistsProgress(GameTestHelper helper) {
        var level = helper.getLevel();
        level.setDayTime(6000);
        level.setWeatherParameters(6000, 0, false, false);
        var relative = new BlockPos(1, 2, 1);
        var absolute = helper.absolutePos(relative);
        helper.setBlock(relative, block("drying_rack"));
        helper.setBlock(relative.above(), Blocks.STONE);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(!level.canSeeSky(absolute), "Rack cover did not block skylight"))
                .thenExecute(() -> checkCoveredRack(helper, relative));
    }

    private static void checkCoveredRack(GameTestHelper helper, BlockPos relative) {
        var level = helper.getLevel();
        var absolute = helper.absolutePos(relative);
        var rack = (DryingRackEntity) level.getBlockEntity(absolute);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.KELP, 2));
        helper.useBlock(relative, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && rack.stackInSlot(0).is(Items.KELP),
                "Rack failed to transfer one item from the player's hand");
        var input = ItemStorage.SIDED.find(level, absolute, Direction.UP);
        helper.assertTrue(level.getBlockState(absolute).getAnalogOutputSignal(level, absolute) == 4,
                "One occupied input must emit comparator strength 4");
        helper.assertTrue(input != null && ItemStorage.SIDED.find(level, absolute, Direction.DOWN) == null,
                "Rack did not expose the original input sides");
        var kelp = ItemVariant.of(Items.KELP);
        try (var transaction = Transaction.openOuter()) {
            helper.assertTrue(input.insert(kelp, 4, transaction) == 3, "Rack did not enforce four total slots");
        }
        helper.assertTrue(rack.stackInSlot(1).isEmpty(), "Aborted transfer left items on the rack");
        try (var transaction = Transaction.openOuter()) {
            helper.assertTrue(input.insert(kelp, 2, transaction) == 2 && input.extract(kelp, 1, transaction) == 0,
                    "Rack did not support input-only automation");
            transaction.commit();
        }
        helper.runAfterDelay(20, () -> {
            var covered = rack.saveWithoutMetadata(level.registryAccess());
            helper.assertTrue(covered.getIntArray("CookingTimes")[0] == 0, "Covered rack dried items");
            helper.setBlock(relative.above(), Blocks.AIR);
        });
        helper.runAfterDelay(100, () -> {
            var partial = rack.saveWithoutMetadata(level.registryAccess());
            int time = partial.getIntArray("CookingTimes")[0];
            helper.assertTrue(time > 50 && time <= 80, "Wrong accumulated drying time: " + time);
            rack.loadWithComponents(partial, level.registryAccess());
            helper.assertTrue(rack.stackInSlot(2).is(Items.KELP)
                    && rack.saveWithoutMetadata(level.registryAccess()).getIntArray("CookingTimes")[0] == time,
                    "Reload changed drying inventory or elapsed time");
        });
        helper.runAfterDelay(225, () -> {
            helper.assertTrue(rack.stackInSlot(0).isEmpty() && rack.stackInSlot(2).isEmpty(), "Finished rack did not empty");
            helper.assertItemEntityCountIs(Items.DRIED_KELP, relative, 3, 3);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bean_crops")
    public void wildBeansGenerateAndDropCrops(GameTestHelper helper) {
        var level = helper.getLevel();
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        var step = GenerationStep.Decoration.VEGETAL_DECORATION.ordinal();
        var soybeanFeatures = biomes.getHolderOrThrow(Biomes.JUNGLE).value().getGenerationSettings().features().get(step);
        var redbeanFeatures = biomes.getHolderOrThrow(Biomes.BIRCH_FOREST).value().getGenerationSettings().features().get(step);
        helper.assertTrue(soybeanFeatures.stream().anyMatch(feature -> feature.is(YoukaisHomecoming.id("soybean"))),
                "Wild soybeans must generate in jungles");
        helper.assertTrue(redbeanFeatures.stream().anyMatch(feature -> feature.is(YoukaisHomecoming.id("redbean"))),
                "Wild redbeans must generate in birch forests");

        BlockPos weeds = new BlockPos(1, 2, 1);
        helper.setBlock(weeds.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(weeds, block("wild_soybean"));
        level.destroyBlock(helper.absolutePos(weeds), true);
        helper.assertItemEntityPresent(item("pods"), weeds, 1);
        helper.setBlock(weeds, block("wild_redbean"));
        level.destroyBlock(helper.absolutePos(weeds), true);
        helper.assertItemEntityPresent(item("redbean"), weeds, 1);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bean_crops")
    public void beansUseTheirOwnSoilAndHarvests(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var soybean = item("soybean");
        var redbean = item("redbean");
        BlockPos soySoil = new BlockPos(1, 1, 1);
        BlockPos redSoil = soySoil.east();

        helper.setBlock(soySoil, Blocks.FARMLAND);
        helper.setBlock(redSoil, Blocks.FARMLAND);
        plant(helper, player, soySoil, soybean);
        plant(helper, player, redSoil, redbean);
        helper.assertBlockPresent(block("soybean"), soySoil.above());
        helper.assertBlockPresent(Blocks.AIR, redSoil.above());

        helper.setBlock(redSoil, Blocks.CLAY);
        plant(helper, player, redSoil, soybean);
        helper.assertBlockPresent(Blocks.AIR, redSoil.above());
        plant(helper, player, redSoil, redbean);
        helper.assertBlockPresent(block("redbean"), redSoil.above());

        helper.setBlock(soySoil.above(), block("soybean").defaultBlockState().setValue(CropBlock.AGE, 7));
        helper.setBlock(redSoil.above(), block("redbean").defaultBlockState().setValue(CropBlock.AGE, 7));
        helper.getLevel().destroyBlock(helper.absolutePos(soySoil.above()), true);
        helper.getLevel().destroyBlock(helper.absolutePos(redSoil.above()), true);
        helper.assertItemEntityPresent(item("pods"), soySoil.above(), 1);
        helper.assertItemEntityPresent(redbean, redSoil.above(), 1);
        helper.assertTrue(CompostingChanceRegistry.INSTANCE.get(item("pods")) == 0.5F, "Pods should compost at 50%");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bean_crops")
    public void beanBagsPackAndUnpack(GameTestHelper helper) {
        for (String crop : List.of("soybean", "redbean")) {
            var seed = item(crop);
            var bag = item(crop + "_bag");
            expectCraft(helper, 3, 3, Collections.nCopies(9, seed.getDefaultInstance()), bag, 1);
            expectCraft(helper, 1, 1, List.of(bag.getDefaultInstance()), seed, 9);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "popsicles")
    public void popsiclesCraftAndReturnTheStick(GameTestHelper helper) {
        var ice = item("ice_cube");
        var sugar = Items.SUGAR.getDefaultInstance();
        var milk = Items.MILK_BUCKET.getDefaultInstance();
        var stick = Items.STICK.getDefaultInstance();
        var milkPopsicle = item("milk_popsicle");
        var bigPopsicle = item("big_popsicle");
        expectCraft(helper, 3, 3, List.of(ItemStack.EMPTY, milk, milk, sugar, ice.getDefaultInstance(), milk,
                stick, sugar, ItemStack.EMPTY), milkPopsicle, 1);
        expectCraft(helper, 3, 3, List.of(ItemStack.EMPTY, ice.getDefaultInstance(), ice.getDefaultInstance(),
                sugar, ice.getDefaultInstance(), ice.getDefaultInstance(), stick, sugar, ItemStack.EMPTY), bigPopsicle, 1);

        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (Item popsicle : List.of(milkPopsicle, bigPopsicle)) {
            player.getFoodData().setFoodLevel(10);
            var stack = popsicle.getDefaultInstance();
            var food = stack.get(DataComponents.FOOD);
            helper.assertTrue(food != null && food.eatDurationTicks() == 16 && stack.getMaxStackSize() == 16,
                    "Popsicles should be fast food and stack to 16");
            var remainder = stack.finishUsingItem(helper.getLevel(), player);
            int nutrition = popsicle == milkPopsicle ? 4 : 2;
            helper.assertTrue(remainder.is(Items.STICK) && player.getFoodData().getFoodLevel() == 10 + nutrition,
                    "Popsicle used the wrong nutrition or failed to return the stick");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "food_cutting")
    public void cuttingRecipesProcessIngredients(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        for (String recipe : List.of("cutting/pods_cutting", "cutting/ice", "cutting/coffee_berries_cutting",
                "cutting/coffee_beans", "shaved_ice_over_rice")) {
            helper.assertTrue(recipes.byKey(YoukaisHomecoming.id(recipe)).isPresent(),
                    "Missing Farmer's Delight recipe " + recipe);
        }
        var cuttingBoard = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("farmersdelight:cutting_board"));
        var knife = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:iron_knife"));
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(1.5, 1, 3.5)));
        BlockPos board = new BlockPos(1, 1, 1);
        helper.setBlock(board.below(), Blocks.STONE);
        helper.setBlock(board, cuttingBoard);
        cut(helper, player, board, item("pods"), knife);
        helper.assertItemEntityPresent(item("soybean"), board, 2);
        cut(helper, player, board, Items.ICE, Items.IRON_PICKAXE);
        helper.assertItemEntityCountIs(item("ice_cube"), board, 2, 8);
        cut(helper, player, board, item("coffee_berries"), knife);
        helper.assertItemEntityCountIs(item("green_coffee_bean"), board, 2, 1);
        cut(helper, player, board, item("coffee_beans"), Items.IRON_SHOVEL);
        helper.assertItemEntityCountIs(item("coffee_powder"), board, 2, 1);
        cut(helper, player, board, item("green_tea_leaves"), Items.IRON_SHOVEL);
        helper.assertItemEntityCountIs(item("matcha"), board, 2, 1);
        var rice = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:rice"));
        var roll = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:cod_roll"));
        var shavedIce = item("shaved_ice_over_rice");
        expectCraft(helper, 2, 2, List.of(rice.getDefaultInstance(), item("redbean").getDefaultInstance(),
                item("ice_cube").getDefaultInstance(), roll.getDefaultInstance()), shavedIce, 1);
        player.getFoodData().setFoodLevel(7);
        var remainder = shavedIce.getDefaultInstance().finishUsingItem(helper.getLevel(), player);
        var nourishment = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse("farmersdelight:nourishment")).orElseThrow();
        helper.assertTrue(remainder.is(Items.GLASS_BOTTLE) && player.getFoodData().getFoodLevel() == 17
                && player.getEffect(nourishment) != null && player.getEffect(nourishment).getDuration() == 2400,
                "Shaved ice must restore ten hunger, apply Nourishment for two minutes and return the bottle");
        helper.succeed();
    }

    private static void cut(GameTestHelper helper, Player player, BlockPos board,
                            Item ingredient, Item tool) {
        var absolute = helper.absolutePos(board);
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ingredient.getDefaultInstance());
        helper.useBlock(board, player, hit);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool.getDefaultInstance());
        helper.useBlock(board, player, hit);
    }

    private static void plant(GameTestHelper helper, Player player, BlockPos soil, Item seed) {
        var absolute = helper.absolutePos(soil);
        player.setItemInHand(InteractionHand.MAIN_HAND, seed.getDefaultInstance());
        helper.useBlock(soil, player, new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
    }

    private static void expectCraft(GameTestHelper helper, int width, int height, List<ItemStack> ingredients,
                                    Item expected, int count) {
        var level = helper.getLevel();
        var input = CraftingInput.of(width, height, ingredients);
        var result = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(result.is(expected) && result.getCount() == count, "Wrong crafting result: " + result);
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(YoukaisHomecoming.id(id));
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(YoukaisHomecoming.id(id));
    }
}
