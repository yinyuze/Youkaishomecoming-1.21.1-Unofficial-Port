package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class DeviceCompatibilityGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "create_fluids", timeoutTicks = 100)
    public void createLoadsBottlingRecipesAndPreservesVolume(GameTestHelper helper) throws ReflectiveOperationException {
        var level = helper.getLevel();
        var recipes = level.getRecipeManager().getRecipes();
        boolean loaded = FabricLoader.getInstance().isModLoaded("create");
        for (String type : new String[]{"filling", "emptying"}) {
            long count = recipes.stream().filter(recipe -> "youkaishomecoming".equals(recipe.id().getNamespace())
                    && ResourceLocation.fromNamespaceAndPath("create", type)
                    .equals(BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType()))).count();
            helper.assertTrue(count == (loaded ? 44 : 0), "Unexpected count for " + type + ": " + count);
        }
        if (loaded) checkCreateTransfer(helper);
        else helper.succeed();
    }

    private static void checkCreateTransfer(GameTestHelper helper) throws ReflectiveOperationException {
        var level = helper.getLevel();
        var fluid = BuiltInRegistries.FLUID.get(id("soy_sauce"));
        var fluidStack = Class.forName("io.github.fabricators_of_create.porting_lib_ufo.fluids.FluidStack");
        var fill = Class.forName("com.simibubi.create.content.fluids.spout.FillingBySpout");
        var empty = Class.forName("com.simibubi.create.content.fluids.transfer.GenericItemEmptying");
        var liquid = fluidStack.getConstructor(Fluid.class, long.class).newInstance(fluid, FluidConstants.BUCKET);
        var required = fill.getMethod("getRequiredAmountForItem", Level.class, ItemStack.class, fluidStack);
        var fillItem = fill.getMethod("fillItem", Level.class, long.class, ItemStack.class, fluidStack);
        var emptyItem = empty.getMethod("emptyItem", Level.class, ItemStack.class, boolean.class);
        long smallVolume = FluidConstants.BUCKET / 4;
        helper.assertTrue((long) required.invoke(null, level, new ItemStack(Items.GLASS_BOTTLE), liquid) == smallVolume,
                "Spout did not use the small bottle volume");
        var small = (ItemStack) fillItem.invoke(null, level, smallVolume, new ItemStack(Items.GLASS_BOTTLE), liquid);
        helper.assertTrue(small.is(BuiltInRegistries.ITEM.get(id("soy_sauce_bottle"))), "Spout did not bottle soy sauce");
        assertEmptying(helper, emptyItem.invoke(null, level, small.copy(), false), fluid, smallVolume, Items.GLASS_BOTTLE.getDefaultInstance());
        var flask = CondimentFlasks.EMPTY.getDefaultInstance();
        liquid = fluidStack.getConstructor(Fluid.class, long.class).newInstance(fluid, FluidConstants.BUCKET);
        helper.assertTrue((long) required.invoke(null, level, flask, liquid) == FluidConstants.BUCKET,
                "Spout did not use the flask volume");
        var full = (ItemStack) fillItem.invoke(null, level, FluidConstants.BUCKET, flask.copy(), liquid);
        helper.assertTrue(full.is(BuiltInRegistries.ITEM.get(id("soy_sauce_flask"))), "Spout did not fill the flask");
        assertEmptying(helper, emptyItem.invoke(null, level, full.copy(), false), fluid, FluidConstants.BUCKET, flask);
        var partial = CondimentFlasks.useServing(full);
        assertEmptying(helper, emptyItem.invoke(null, level, partial, false), fluid, FluidConstants.BUCKET - CondimentFlasks.SERVING, flask);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, flask.copy());
        var context = ContainerItemContext.ofPlayerHand(player, InteractionHand.MAIN_HAND);
        try (var transaction = Transaction.openOuter()) {
            var storage = context.find(FluidStorage.ITEM);
            helper.assertTrue(storage.insert(FluidVariant.of(fluid), CondimentFlasks.SERVING, transaction)
                    == CondimentFlasks.SERVING, "Could not prepare a partly filled empty flask");
            transaction.commit();
        }
        var partiallyFilled = context.getItemVariant().toStack();
        var filling = level.getRecipeManager().byKey(id("filling/soy_sauce_flask")).orElseThrow().value();
        helper.assertTrue(filling.getIngredients().getFirst().test(flask)
                        && !filling.getIngredients().getFirst().test(partiallyFilled),
                "A flask already holding liquid matched the empty-flask recipe");
        checkPlacedDrain(helper, fluid, small);
    }

    private static void checkPlacedDrain(GameTestHelper helper, Fluid fluid, ItemStack small)
            throws ReflectiveOperationException {
        var level = helper.getLevel();
        var position = helper.absolutePos(new BlockPos(1, 1, 1));
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("create", "item_drain"));
        helper.assertTrue(block != Blocks.AIR, "Missing Create Item Drain");
        level.setBlockAndUpdate(position, block.defaultBlockState());
        var drain = level.getBlockEntity(position);
        var transportClass = Class.forName("com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack");
        var held = transportClass.getConstructor(ItemStack.class).newInstance(small);
        drain.getClass().getMethod("setHeldItem", transportClass, Direction.class).invoke(drain, held, Direction.WEST);
        helper.runAfterDelay(45, () -> {
            var storage = FluidStorage.SIDED.find(level, position, Direction.DOWN);
            helper.assertTrue(storage != null, "Item Drain did not expose its tank");
            long amount = 0;
            for (var view : storage) {
                if (view.getResource().isOf(fluid)) amount += view.getAmount();
            }
            helper.assertTrue(amount == FluidConstants.BUCKET / 4, "Item Drain did not put the soy sauce into its tank: " + amount);
            helper.succeed();
        });
    }

    private static void assertEmptying(GameTestHelper helper, Object pair, Fluid fluid, long amount, ItemStack container)
            throws ReflectiveOperationException {
        var actualFluid = pair.getClass().getMethod("getFirst").invoke(pair);
        var actualItem = (ItemStack) pair.getClass().getMethod("getSecond").invoke(pair);
        helper.assertTrue(actualFluid.getClass().getMethod("getFluid").invoke(actualFluid) == fluid
                && (long) actualFluid.getClass().getMethod("getAmount").invoke(actualFluid) == amount
                && ItemStack.isSameItemSameComponents(actualItem, container), "Drain did not preserve fluid or return its container");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "civillis_flee")
    public void civillisExemptsYoukaiAndStillHandlesMonsters(GameTestHelper helper) throws ReflectiveOperationException {
        if (FabricLoader.getInstance().isModLoaded("civil")) {
            var selector = Mob.class.getDeclaredField(FabricLoader.getInstance().getMappingResolver().mapFieldName(
                    "intermediary", "net.minecraft.class_1308", "field_6201", "Lnet/minecraft/class_1355;"));
            selector.setAccessible(true);
            var rumia = CharacterContent.RUMIA.create(helper.getLevel());
            var zombie = EntityType.ZOMBIE.create(helper.getLevel());
            for (var entity : new Mob[]{rumia, zombie}) {
                var goals = ((GoalSelector) selector.get(entity)).getAvailableGoals();
                long fleeGoals = goals.stream().filter(goal -> goal.getGoal().getClass().getName()
                        .equals("civil.mob.FleeCivilizationGoal")).count();
                helper.assertTrue(fleeGoals == (entity == rumia ? 0 : 2), "Unexpected Civillis flee goal count on " + entity.getType());
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "create_harvester")
    public void createHarvesterPicksTeaAndLeavesRoots(GameTestHelper helper) throws Throwable {
        if (FabricLoader.getInstance().isModLoaded("create")) {
            var level = helper.getLevel();
            var root = helper.absolutePos(new BlockPos(2, 2, 2));
            var tea = (TeaCropBlock) TeaGarden.TEA;
            level.setBlockAndUpdate(root.below(), Blocks.PODZOL.defaultBlockState());
            level.setBlock(root, tea.getStateForAge(8), Block.UPDATE_CLIENTS);
            level.setBlockAndUpdate(root.above(), tea.getStateForAge(8)
                    .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));

            var info = new StructureTemplate.StructureBlockInfo(root, Blocks.STONE.defaultBlockState(), new CompoundTag());
            var contraptionClass = Class.forName("com.simibubi.create.content.contraptions.Contraption");
            var contraption = Class.forName("com.simibubi.create.content.contraptions.bearing.BearingContraption")
                    .getConstructor().newInstance();
            var storageField = contraptionClass.getDeclaredField("storage");
            storageField.setAccessible(true);
            var storage = storageField.get(contraption);
            storage.getClass().getMethod("createHandlers").invoke(storage);
            var contextClass = Class.forName("com.simibubi.create.content.contraptions.behaviour.MovementContext");
            var context = contextClass.getConstructor(Level.class, StructureTemplate.StructureBlockInfo.class, contraptionClass)
                    .newInstance(level, info, contraption);
            contextClass.getField("position").set(context, Vec3.atCenterOf(root));
            contextClass.getField("motion").set(context, new Vec3(0.1, 0, 0));
            var behaviour = Class.forName("com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour");
            var harvester = behaviour.getConstructor().newInstance();
            java.lang.invoke.MethodHandles.publicLookup().findVirtual(behaviour, "visitNewPosition",
                    java.lang.invoke.MethodType.methodType(void.class, contextClass, BlockPos.class)).invoke(harvester, context, root.above());
            helper.assertTrue(level.getBlockState(root).is(tea) && tea.getAge(level.getBlockState(root)) == 4
                    && level.getBlockState(root.above()).isAir(), "Create should harvest the tall tea without destroying its root");
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(root).inflate(1),
                    item -> item.getItem().is(TeaGarden.SEEDS)).size() == 1, "Create did not collect the harvested tea seeds");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "serene_seasons_crops")
    public void homecomingCropsMatchTheOriginalSeasons(GameTestHelper helper) {
        var crops = new String[][]{
                {"spring", "tea", "tea_seeds"}, {"summer", "coffea", "green_coffee_bean"},
                {"autumn", "soybean", "soybean"}, {"winter", "redbean", "redbean"}
        };
        for (var crop : crops) {
            var tag = ResourceLocation.fromNamespaceAndPath("sereneseasons", crop[0] + "_crops");
            helper.assertTrue(BuiltInRegistries.BLOCK.get(id(crop[1])).defaultBlockState().is(TagKey.create(Registries.BLOCK, tag))
                            && BuiltInRegistries.ITEM.get(id(crop[2])).getDefaultInstance().is(TagKey.create(Registries.ITEM, tag)),
                    "Missing seasonal block or seed tag for " + crop[1]);
        }
        helper.succeed();
    }


    @GameTest(template = EMPTY_STRUCTURE, batch = "legacy_world")
    public void neoForgeDanmakuIsSavedWithFabricIds(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        for (String namespace : List.of("danmaku_api", "youkaishomecoming_danmaku")) {
            var saved = new CompoundTag();
            saved.putString("id", namespace + ":red_circle_danmaku");
            saved.putInt("count", 17);
            var stack = ItemStack.parse(access, saved).orElseThrow();
            helper.assertTrue(stack.is(YoukaisHomecoming.redCircle()) && stack.getCount() == 17,
                    "Old danmaku did not keep its item and quantity");
            helper.assertTrue(stack.save(access) instanceof CompoundTag current
                            && current.getString("id").equals("youkaishomecoming:red_circle_danmaku"),
                    "The next save must use the current item ID");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "legacy_world")
    public void neoForgeFermentationTankKeepsItemsAndFluid(GameTestHelper helper) {
        var level = helper.getLevel();
        var access = level.registryAccess();
        var position = new BlockPos(1, 1, 1);
        helper.setBlock(position, FermentationTank.BLOCK);
        var tank = (FermentationTankEntity) helper.getBlockEntity(position);
        var saved = new CompoundTag();
        var old = new CompoundTag();
        var slot = new ListTag();
        slot.add(new ItemStack(Items.APPLE).save(access));
        old.put("items", slot);
        var fluid = new CompoundTag();
        fluid.putString("id", "youkaishomecoming:scarlet_mist");
        fluid.putInt("amount", 1000);
        var fluids = new ListTag();
        fluids.add(fluid);
        old.put("fluids", fluids);
        saved.put("auto-serial", old);
        tank.loadWithComponents(saved, access);
        helper.assertTrue(tank.inventory().getItem(0).is(Items.APPLE)
                        && tank.tank().getAmount() == FluidConstants.BUCKET
                        && tank.tank().getResource().isOf(BuiltInRegistries.FLUID.get(id("scarlet_mist"))),
                "NeoForge tank lost its inventory or converted the volume incorrectly");
        var migrated = tank.saveWithoutMetadata(access);
        tank.loadWithComponents(migrated, access);
        helper.assertTrue(tank.inventory().getItem(0).is(Items.APPLE) && tank.tank().getAmount() == FluidConstants.BUCKET,
                "Migrated fermentation tank changed after reloading");
        helper.succeed();
    }

}
