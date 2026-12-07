package dev.xkmc.youkaishomecoming.fabric;

import com.github.tartaricacid.touhoulittlemaid.api.task.IRangedAttackTask;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.data.inner.AttackListData;
import com.github.tartaricacid.touhoulittlemaid.entity.misc.MonsterType;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskDanmakuAttack;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import com.github.tartaricacid.touhoulittlemaid.init.InitTaskData;
import dev.emi.trinkets.api.TrinketsApi;
import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.slot.SlotReference;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.stats.Stats;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;

public final class CompatibilityGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "accessories_integration")
    public void headEquipmentUsesAccessoryAndArmorSlots(GameTestHelper helper) {
        if (FabricLoader.getInstance().isModLoaded("accessories")) AccessoriesTest.check(helper);
        else {
            var player = helper.makeMockServerPlayerInLevel();
            player.setItemSlot(EquipmentSlot.HEAD, YoukaisHomecoming.REIMU_HAIRBAND.getDefaultInstance());
            helper.assertTrue(ReimuHairbandItem.wornCount(player) == 1, "Vanilla armor lost its effect without Accessories");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "maid_danmaku", timeoutTicks = 180)
    public void maidTargetsAndProjectilesEnforceTheSameRules(GameTestHelper helper) {
        if (FabricLoader.getInstance().isModLoaded("touhou_little_maid")) MaidTest.check(helper);
        else helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "maid_character_targets")
    public void maidKeepsNamedTouhouCharactersNeutralByDefault(GameTestHelper helper) {
        if (FabricLoader.getInstance().isModLoaded("touhou_little_maid")) MaidTest.checkCharacterTargets(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "trinkets_integration")
    public void trinketsHatAndBackSlotsUseItemSpecificEffects(GameTestHelper helper) {
        if (FabricLoader.getInstance().isModLoaded("trinkets")) TrinketsTest.check(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "maid_spell_and_range", timeoutTicks = 200)
    public void maidBrainAcquiresDistantTargetsAndCastsCards(GameTestHelper helper) {
        if (FabricLoader.getInstance().isModLoaded("touhou_little_maid")) MaidTest.checkDistantSpell(helper);
        else helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "maid_danmaku_memory", timeoutTicks = 2580)
    public void maidForgetsAnAuthorizedSpeciesAfterDisengagement(GameTestHelper helper) {
        if (FabricLoader.getInstance().isModLoaded("touhou_little_maid")) MaidTest.checkDisengagement(helper);
        else helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "koishi_equipment", timeoutTicks = 100)
    public void koishiHatRewardsBlockingAndConcealsOneResponse(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
        player.setNoGravity(true);
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        var type = registry.getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, YoukaisHomecoming.id("koishi_attack")));
        helper.runAfterDelay(65, () -> {
            player.setPos(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
            player.setYRot(0);
            player.setYHeadRot(0);
            player.setXRot(0);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            player.startUsingItem(InteractionHand.OFF_HAND);
            for (int tick = 0; tick < 6; tick++) player.doTick();
            var source = new DamageSource(type, player.position().add(0, 0, 2));
            helper.assertTrue(player.isDamageSourceBlocked(source), "The shield should face the ambush. Use ticks: " + player.getTicksUsingItem());
            float health = player.getHealth();
            for (int block = 0; block < Math.max(1, HomecomingConfig.koishiAttackBlockCount()); block++)
                player.hurt(source, 1);
            var hats = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(2),
                    item -> item.getItem().is(CharacterContent.KOISHI_HAT));
            helper.assertTrue(player.getHealth() == health && player.getCooldowns().isOnCooldown(Items.SHIELD) && hats.size() == 1,
                    "The shield did not block the ambush, enter cooldown, and award one hat");
            player.setItemSlot(EquipmentSlot.HEAD, hats.getFirst().getItem().copy());
            hats.getFirst().discard();
            KoishiHatItem.refreshEffect(player);
            helper.assertTrue(player.hasEffect(UnconsciousEffect.EFFECT) && KoishiHatItem.supports(player, DyeColor.BLUE)
                            && KoishiHatItem.supports(player, DyeColor.RED) && !KoishiHatItem.supports(player, DyeColor.BLACK),
                    "Koishi's hat should give Unconscious and support exactly blue and red danmaku");
            helper.assertTrue(KoishiHatItem.hideFromMaiden(player) && !KoishiHatItem.hideFromMaiden(player)
                    && !player.hasEffect(UnconsciousEffect.EFFECT), "Maiden protection did not consume the hat's cooldown");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "koishi_nether", timeoutTicks = 440)
    public void koishiRingsAndAttacksOnlyAfterNetherConditionsAreMet(GameTestHelper helper) {
        if (HomecomingConfig.koishiAttackChance() != 1) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var nether = level.getServer().getLevel(Level.NETHER);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        player.setPos(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
        player.addEffect(new MobEffectInstance(FleshFoods.YOUKAIFYING, 1200));
        var ring = player.server.getAdvancements().get(YoukaisHomecoming.id("main/mary_call"));
        var firstAttack = player.server.getAdvancements().get(YoukaisHomecoming.id("koishi_first"));
        helper.startSequence()
                .thenExecuteAfter(8, () -> {
                    helper.assertTrue(!player.getAdvancements().getOrStartProgress(ring).isDone(), "Koishi rang in the Overworld");
                    player.teleportTo(nether, 0.5, nether.getMaxBuildHeight() + 2, 0.5, 0, 0);
                    player.hasChangedDimension();
                })
                .thenWaitUntil(() -> helper.assertTrue(player.getAdvancements().getOrStartProgress(ring).isDone(), "Koishi did not ring in the Nether"))
                .thenWaitUntil(() -> helper.assertTrue(player.getAdvancements().getOrStartProgress(firstAttack).isDone(), "Koishi did not finish the ambush"))
                .thenExecute(() -> {
                    helper.assertTrue(player.isAlive() && player.getHealth() < player.getMaxHealth(), "The first ambush should hurt but not kill");
                    var origin = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
                    player.teleportTo(level, origin.x, origin.y, origin.z, 0, 0);
                    player.hasChangedDimension();
                })
                .thenSucceed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "frog_hat")
    public void frogHatCountsDifferentWitnessedRaiders(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        var frog = helper.spawnWithNoFreeWill(EntityType.FROG, 1, 2, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, FrogHats.STRAW.getDefaultInstance());
        helper.assertTrue(UseEntityCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, frog, null)
                == InteractionResult.CONSUME && FrogHats.hasHat(frog), "Straw hat interaction did not equip the frog");
        var pillager = EntityType.PILLAGER.create(level);
        FrogHats.onEat(frog, pillager);
        helper.assertTrue(!frog.saveWithoutId(new CompoundTag()).toString().contains("minecraft:pillager"),
                "An unwitnessed swallow counted towards Suwako's hat");
        var villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 2, 2, 2);
        helper.assertTrue(FrogHats.canEat(frog, pillager) && !FrogHats.canEat(frog, villager), "Frog prey classification is wrong");
        FrogHats.onEat(frog, pillager);
        FrogHats.onEat(frog, pillager);
        var snapshot = frog.saveWithoutId(new CompoundTag());
        frog.load(snapshot);
        helper.assertTrue(FrogHats.hasHat(frog) && snapshot.toString().contains("minecraft:pillager"), "Frog hat progress did not persist");
        FrogHats.onEat(frog, EntityType.VINDICATOR.create(level));
        FrogHats.onEat(frog, EntityType.EVOKER.create(level));
        var hats = level.getEntitiesOfClass(ItemEntity.class, frog.getBoundingBox().inflate(2), item -> item.getItem().is(FrogHats.SUWAKO));
        helper.assertTrue(hats.size() == 1 && !FrogHats.hasHat(frog), "Third distinct raider did not produce Suwako's hat");
        player.setItemSlot(EquipmentSlot.HEAD, hats.getFirst().getItem().copy());
        FrogHats.refreshBlessing(player);
        var magic = new DamageSource(level.damageSources().magic().typeHolder(), player);
        helper.assertTrue(player.hasEffect(AlcoholDrinks.NATIVE_BLESSING) && FrogHats.supports(player, DyeColor.CYAN)
                && FrogHats.supports(player, DyeColor.LIME) && FrogHats.modifyMagicDamage(magic, 4) == 5,
                "Suwako hat bonus did not apply from the head slot");
        hats.getFirst().discard();
        frog.discard();
        villager.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cirno_wings")
    public void wingsRequireFairyAndRestoreFlightState(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().mayfly = false;
        player.setItemSlot(EquipmentSlot.CHEST, CharacterContent.CIRNO_WINGS.getDefaultInstance());
        ReimuHairbandFlight.updateFlight(player);
        helper.assertTrue(!player.getAbilities().mayfly, "Wings granted flight without Fairy");
        player.addEffect(new MobEffectInstance(DanmakuGraze.FAIRY, 600));
        ReimuHairbandFlight.updateFlight(player);
        helper.assertTrue(player.getAbilities().mayfly, "Wings did not grant flight with Fairy");
        player.removeEffect(DanmakuGraze.FAIRY);
        ReimuHairbandFlight.updateFlight(player);
        helper.assertTrue(!player.getAbilities().mayfly, "Granted flight remained after Fairy ended");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "frog_hat_ai", timeoutTicks = 420)
    public void frogNaturallyHuntsRaidersAfterPuttingOnStrawHat(GameTestHelper helper) {
        for (int x = 0; x <= 6; x++) {
            for (int z = 0; z <= 6; z++) {
                helper.setBlock(x, 1, z, Blocks.STONE);
                if (x == 0 || x == 6 || z == 0 || z == 6) {
                    helper.setBlock(x, 2, z, Blocks.STONE);
                    helper.setBlock(x, 3, z, Blocks.STONE);
                }
            }
        }
        var frog = helper.spawn(EntityType.FROG, 2, 2, 3);
        var pillager = helper.spawnWithNoFreeWill(EntityType.PILLAGER, 3, 2, 3);
        pillager.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        var villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 4, 2, 4);
        var player = helper.makeMockServerPlayerInLevel();
        var advancement = player.server.getAdvancements().get(YoukaisHomecoming.id("main/suwako_wear"));
        var brain = frog.getBrain();
        brain.setMemory(MemoryModuleType.LONG_JUMP_COOLDOWN_TICKS, 1000);
        helper.startSequence()
                .thenExecuteAfter(40, () -> {
                    helper.assertTrue(pillager.getHealth() == pillager.getMaxHealth(), "A bare frog attacked a pillager");
                    player.setItemInHand(InteractionHand.MAIN_HAND, FrogHats.STRAW.getDefaultInstance());
                    helper.assertTrue(UseEntityCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, frog, null)
                            == InteractionResult.CONSUME, "Could not equip the straw hat");
                    helper.assertTrue(player.getAdvancements().getOrStartProgress(advancement).isDone(),
                            "Equipping the frog did not grant its advancement");
                    brain.setMemory(MemoryModuleType.UNREACHABLE_TONGUE_TARGETS, List.of(pillager.getUUID()));
                })
                .thenExecuteAfter(40, () -> {
                    helper.assertTrue(pillager.getHealth() == pillager.getMaxHealth(), "The straw hat retried an unreachable target");
                    brain.eraseMemory(MemoryModuleType.UNREACHABLE_TONGUE_TARGETS);
                })
                .thenWaitUntil(() -> helper.assertTrue(pillager.isRemoved(), "The hatted frog did not swallow the pillager (health="
                        + pillager.getHealth() + ", frog=" + helper.relativePos(frog.blockPosition()) + ")"))
                .thenExecute(() -> {
                    helper.assertTrue(villager.getHealth() == villager.getMaxHealth(), "The frog attacked the witnessing villager");
                    helper.assertTrue(frog.saveWithoutId(new CompoundTag()).toString().contains("minecraft:pillager"),
                            "The actual tongue attack did not record a witnessed raider");
                    frog.discard();
                    villager.discard();
                })
                .thenSucceed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "accessory_recipes")
    public void craftStrawHatAndCirnoWings(GameTestHelper helper) {
        var level = helper.getLevel();
        var canvas = BuiltInRegistries.ITEM.get(ResourceLocation.parse("farmersdelight:canvas")).getDefaultInstance();
        var crystal = CharacterContent.FAIRY_ICE.getDefaultInstance();
        var empty = ItemStack.EMPTY;
        var hatInput = CraftingInput.of(3, 2, List.of(empty, canvas, empty, canvas, Items.STRING.getDefaultInstance(), canvas));
        var wingsInput = CraftingInput.of(3, 3, List.of(crystal, empty, crystal, crystal, empty, crystal, crystal, empty, crystal));
        var manager = level.getRecipeManager();
        helper.assertTrue(manager.getRecipeFor(RecipeType.CRAFTING, hatInput, level).orElseThrow().value()
                .assemble(hatInput, level.registryAccess()).is(FrogHats.STRAW), "Canvas and string did not craft a straw hat");
        helper.assertTrue(manager.getRecipeFor(RecipeType.CRAFTING, wingsInput, level).orElseThrow().value()
                .assemble(wingsInput, level.registryAccess()).is(CharacterContent.CIRNO_WINGS), "Six fairy ice crystals did not craft Cirno wings");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "reimu_feed_feedback")
    public void reimuFeedingRecognizesOnlyNewAdvancementFoods(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var advancement = helper.getLevel().getServer().getAdvancements().get(YoukaisHomecoming.id("main/feed_reimu"));
        var id = ResourceLocation.parse(advancement.value().criteria().keySet().iterator().next());
        var food = BuiltInRegistries.ITEM.get(id).getDefaultInstance();
        helper.assertTrue(!ReimuFeeding.fed(player, Items.POISONOUS_POTATO.getDefaultInstance()), "Food outside the advancement gave feedback");
        helper.assertTrue(ReimuFeeding.fed(player, food) && !ReimuFeeding.fed(player, food), "Only the first valid food should give heart feedback");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "accessory_creative_tab")
    public void danmakuTabStartsWithAccessoriesInOrder(GameTestHelper helper) {
        var level = helper.getLevel();
        CreativeModeTabs.tryRebuildTabContents(level.enabledFeatures(), true, level.registryAccess());
        var tabs = BuiltInRegistries.CREATIVE_MODE_TAB;
        var danmaku = tabs.get(YoukaisHomecoming.id("danmaku")).getDisplayItems().stream().map(ItemStack::getItem).toList();
        var expected = List.of(YoukaisHomecoming.REIMU_HAIRBAND, CharacterContent.RUMIA_HAIRBAND, CharacterContent.CIRNO_HAIRBAND,
                CharacterContent.CIRNO_WINGS, CharacterContent.KOISHI_HAT, FrogHats.STRAW, FrogHats.SUWAKO, TeaGarden.CAMELLIA,
                YoukaisHomecoming.REIMU_SPELL);
        helper.assertTrue(danmaku.size() >= expected.size() && danmaku.subList(0, expected.size()).equals(expected),
                "Accessories or spells are out of order in the danmaku tab");
        var blocks = tabs.get(YoukaisHomecoming.id("block")).getDisplayItems();
        helper.assertTrue(blocks.stream().noneMatch(item -> expected.contains(item.getItem())), "Accessories leaked into the block tab");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "camellia_insomnia")
    public void camelliaBlocksNaturalPhantomSpawns(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        var origin = helper.absolutePos(BlockPos.ZERO).atY(160);
        player.setPos(Vec3.atCenterOf(origin));
        var difficulty = level.getDifficulty();
        long time = level.getDayTime();
        var chunk = level.getChunkAt(origin);
        long oldInhabitedTime = chunk.getInhabitedTime();
        try {
            level.getServer().setDifficulty(Difficulty.HARD, true);
            level.setDayTime(18000);
            level.updateSkyBrightness();
            chunk.setInhabitedTime(3600000);
            player.getStats().setValue(player, Stats.CUSTOM.get(Stats.TIME_SINCE_REST), Integer.MAX_VALUE);
            int control = 0;
            for (int trial = 0; trial < 8 && control == 0; trial++) control = new PhantomSpawner().tick(level, true, true);
            helper.assertTrue(control > 0, "The uncovered, sleep-deprived control did not spawn any phantoms");
            player.setItemSlot(EquipmentSlot.HEAD, TeaGarden.CAMELLIA.getDefaultInstance());
            for (int trial = 0; trial < 8; trial++) {
                helper.assertTrue(new PhantomSpawner().tick(level, true, true) == 0, "Phantoms spawned for a camellia wearer");
            }
        } finally {
            chunk.setInhabitedTime(oldInhabitedTime);
            level.setDayTime(time);
            level.updateSkyBrightness();
            level.getServer().setDifficulty(difficulty, true);
            level.getEntitiesOfClass(net.minecraft.world.entity.monster.Phantom.class,
                    new AABB(origin).inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
        }
        helper.succeed();
    }

    private static final class AccessoriesTest {
        static void check(GameTestHelper helper) {
            var player = helper.makeMockServerPlayerInLevel();
            var slot = SlotReference.of(player, "hat", 0);
            var bow = YoukaisHomecoming.REIMU_HAIRBAND.getDefaultInstance();
            helper.assertTrue(slot.isValid() && AccessoriesAPI.canInsertIntoSlot(bow, slot) && slot.setStack(bow),
                    "Accessories hat slot rejected Reimu's hairband");
            boolean enabled = HomecomingConfig.accessoriesSupportEnabled();
            helper.assertTrue(ReimuHairbandItem.wornCount(player) == (enabled ? 1 : 0), "Accessory-only count is wrong");
            player.setItemSlot(EquipmentSlot.HEAD, bow.copy());
            helper.assertTrue(ReimuHairbandItem.wornCount(player) == (enabled ? 2 : 1), "Two-slot bonuses did not stack");
            var band = CharacterContent.RUMIA_HAIRBAND.getDefaultInstance();
            helper.assertTrue(AccessoriesAPI.canInsertIntoSlot(band, slot) && slot.setStack(band), "Rumia hairband cannot equip");
            AccessoriesAPI.getAccessory(band.getItem()).tick(band, slot);
            helper.assertTrue(player.hasEffect(FleshFoods.YOUKAIFYING) == enabled, "Rumia accessory passive failed");
            helper.assertTrue(!enabled || RumiaHairbandItem.supports(player, DyeColor.BLACK), "Rumia accessory ammo failed");
            player.removeEffect(FleshFoods.YOUKAIFYING);
            var cirno = CharacterContent.CIRNO_HAIRBAND.getDefaultInstance();
            helper.assertTrue(AccessoriesAPI.canInsertIntoSlot(cirno, slot) && slot.setStack(cirno), "Cirno hairband cannot equip");
            AccessoriesAPI.getAccessory(cirno.getItem()).tick(cirno, slot);
            helper.assertTrue(player.hasEffect(DanmakuGraze.FAIRY) == enabled, "Cirno accessory passive failed");
            var flower = TeaGarden.CAMELLIA.getDefaultInstance();
            helper.assertTrue(AccessoriesAPI.canInsertIntoSlot(flower, slot) && slot.setStack(flower)
                    && TeaGarden.wearsCamellia(player) == enabled, "Camellia accessory effect failed");
            var hat = CharacterContent.KOISHI_HAT.getDefaultInstance();
            helper.assertTrue(AccessoriesAPI.canInsertIntoSlot(hat, slot) && slot.setStack(hat), "Koishi hat cannot equip");
            AccessoriesAPI.getAccessory(hat.getItem()).tick(hat, slot);
            helper.assertTrue(player.hasEffect(UnconsciousEffect.EFFECT) == enabled, "Koishi hat accessory passive failed");
            var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 2, 2, 2);
            zombie.hurt(zombie.damageSources().playerAttack(player), 1);
            AccessoriesAPI.getAccessory(hat.getItem()).tick(hat, slot);
            helper.assertTrue(!player.hasEffect(UnconsciousEffect.EFFECT)
                    && player.getCooldowns().isOnCooldown(hat.getItem()) == enabled, "Attacking did not suspend the accessory hat effect");
            zombie.discard();
            var suwako = FrogHats.SUWAKO.getDefaultInstance();
            helper.assertTrue(AccessoriesAPI.canInsertIntoSlot(suwako, slot) && slot.setStack(suwako), "Suwako hat cannot equip");
            AccessoriesAPI.getAccessory(suwako.getItem()).tick(suwako, slot);
            helper.assertTrue(player.hasEffect(AlcoholDrinks.NATIVE_BLESSING) == enabled, "Suwako hat accessory blessing failed");
            var back = SlotReference.of(player, "back", 0);
            var wings = CharacterContent.CIRNO_WINGS.getDefaultInstance();
            helper.assertTrue(back.isValid() && AccessoriesAPI.canInsertIntoSlot(wings, back) && back.setStack(wings)
                    && CirnoWingsItem.isWornBy(player) == enabled, "Cirno wings failed in the back accessory slot");
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            player.setGameMode(GameType.SURVIVAL);
            player.getAbilities().mayfly = false;
            ReimuHairbandFlight.updateFlight(player);
            helper.assertTrue(player.getAbilities().mayfly == enabled, "Cirno wings in the back slot did not provide Fairy flight");
            player.removeEffect(DanmakuGraze.FAIRY);
            ReimuHairbandFlight.updateFlight(player);
            helper.assertTrue(!player.getAbilities().mayfly, "Removing Fairy did not revoke back-slot flight");
        }
    }

    private static final class TrinketsTest {
        static void check(GameTestHelper helper) {
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            var inventory = TrinketsApi.getTrinketComponent(player).orElseThrow().getInventory();
            var head = inventory.get("head").get("hat");
            var back = inventory.get("chest").get("back");
            var headSlot = new dev.emi.trinkets.api.SlotReference(head, 0);
            var backSlot = new dev.emi.trinkets.api.SlotReference(back, 0);
            var hat = CharacterContent.KOISHI_HAT.getDefaultInstance();
            var wings = CharacterContent.CIRNO_WINGS.getDefaultInstance();
            helper.assertTrue(TrinketsApi.evaluatePredicateSet(head.getSlotType().getValidatorPredicates(), hat, headSlot, player)
                    && TrinketsApi.evaluatePredicateSet(back.getSlotType().getValidatorPredicates(), wings, backSlot, player),
                    "Trinkets rejected the hat or wings in their configured slot");
            head.setItem(0, hat);
            back.setItem(0, wings);
            var trinket = TrinketsApi.getTrinket(hat.getItem());
            trinket.tick(hat, headSlot, player);
            boolean enabled = HomecomingConfig.accessoriesSupportEnabled();
            helper.assertTrue(player.hasEffect(UnconsciousEffect.EFFECT) == enabled
                            && CirnoWingsItem.isWornBy(player) == enabled && !ReimuHairbandItem.isWornBy(player),
                    "Trinkets applied the wrong effect for the equipped items");
            var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 2, 2, 2);
            zombie.hurt(zombie.damageSources().playerAttack(player), 1);
            trinket.tick(hat, headSlot, player);
            helper.assertTrue(!player.hasEffect(UnconsciousEffect.EFFECT)
                    && player.getCooldowns().isOnCooldown(hat.getItem()) == enabled, "Trinkets Koishi hat did not respect cooldown");
            zombie.discard();
        }
    }

    private static final class MaidTest {
        static void checkCharacterTargets(GameTestHelper helper) {
            var level = helper.getLevel();
            var maidType = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("touhou_little_maid:maid"));
            var maid = (EntityMaid) maidType.create(level);
            var owner = helper.makeMockServerPlayerInLevel();
            maid.tame(owner);
            maid.setTask(TaskManager.findTask(MaidDanmakuCompat.TASK_ID).orElseThrow());
            for (var type : List.of(CharacterContent.RUMIA, CharacterContent.REIMU, CharacterContent.CIRNO,
                    CharacterContent.SUNNY, CharacterContent.LUNA, CharacterContent.STAR, CharacterContent.MYSTIA,
                    CharacterContent.YUKARI, CharacterContent.SANAE, CharacterContent.KOISHI,
                    CharacterContent.REMILIA, CharacterContent.MARISA)) {
                var character = type.create(level);
                helper.assertTrue(!maid.canAttack(character) && !CharacterTargets.canHit(maid, character),
                        "Unprovoked character was treated as hostile: " + EntityType.getKey(type));
            }

            var zombie = EntityType.ZOMBIE.create(level);
            helper.assertTrue(maid.canAttack(zombie) != HomecomingConfig.maidDanmakuAttackListOnly(),
                    "Ordinary hostile mobs should still use the default attack rule");
            var reimu = CharacterContent.REIMU.create(level);
            var reimuType = EntityType.getKey(CharacterContent.REIMU);
            MaidTargetRules.recordAttack(reimu, reimu.damageSources().playerAttack(owner), 2);
            helper.assertTrue(maid.canAttack(reimu) != HomecomingConfig.maidDanmakuAttackListOnly(),
                    "Player damage should still grant temporary authorization");
            maid.setData(InitTaskData.ATTACK_LIST, new AttackListData(Map.of(reimuType, MonsterType.FRIENDLY)));
            helper.assertTrue(!maid.canAttack(reimu) && !CharacterTargets.canHit(maid, reimu),
                    "The friendly entry should override authorization");
            maid.setData(InitTaskData.ATTACK_LIST, new AttackListData(Map.of(reimuType, MonsterType.HOSTILE)));
            helper.assertTrue(maid.canAttack(reimu) && CharacterTargets.canHit(maid, reimu),
                    "An explicit hostile entry should permit targeting and damage");
            level.getServer().getPlayerList().remove(owner);
        }

        static void checkDisengagement(GameTestHelper helper) {
            var level = helper.getLevel();
            var origin = helper.absolutePos(new BlockPos(3, 2, 3));
            for (var pos : BlockPos.betweenClosed(origin.offset(-5, -1, -3), origin.offset(5, -1, 8))) {
                level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
            for (var pos : BlockPos.betweenClosed(origin.offset(-5, 0, -3), origin.offset(5, 3, 8))) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            var maidType = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("touhou_little_maid:maid"));
            var maid = (EntityMaid) maidType.create(level);
            var owner = helper.makeMockServerPlayerInLevel();
            owner.setPos(Vec3.atBottomCenterOf(origin.west(3)));
            maid.setPos(Vec3.atBottomCenterOf(origin));
            maid.tame(owner);
            maid.setTask(TaskManager.findTask(MaidDanmakuCompat.TASK_ID).orElseThrow());
            maid.setSchedule(MaidSchedule.ALL);
            maid.setItemSlot(EquipmentSlot.MAINHAND, DanmakuItem.get(DanmakuShape.CIRCLE, DyeColor.CYAN).getDefaultInstance());
            level.addFreshEntity(maid);

            var type = EntityType.getKey(EntityType.COW);
            var cow = EntityType.COW.create(level);
            cow.setPos(Vec3.atBottomCenterOf(origin.south(5)));
            cow.setNoAi(true);
            level.addFreshEntity(cow);
            helper.assertTrue(!maid.canAttack(cow), "An unprovoked cow should be protected");
            cow.hurt(cow.damageSources().playerAttack(owner), 2);
            cow.setInvulnerable(true);
            helper.assertTrue(maid.canAttack(cow), "The owner's hit did not authorize the species");
            owner.setLastHurtMob(null);

            helper.runAtTickTime(1240, () -> {
                helper.assertTrue(maid.canAttack(cow)
                                && maid.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == cow,
                        "One minute of ongoing combat should keep the species authorized");
                maid.setNoAi(true);
                maid.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                cow.discard();
            });
            helper.runAtTickTime(2340, () -> helper.assertTrue(
                    MaidDanmakuMemory.canAttack(level, owner.getUUID(), type),
                    "Authorization should still exist 55 seconds after disengagement"));
            helper.runAtTickTime(2460, () -> {
                maid.teleportTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
                maid.setNoAi(false);
                maid.getBrain().setActiveActivityIfPossible(net.minecraft.world.entity.schedule.Activity.WORK);
                var replacement = EntityType.COW.create(level);
                replacement.setPos(Vec3.atBottomCenterOf(origin.south(5)));
                replacement.setNoAi(true);
                level.addFreshEntity(replacement);
                helper.assertTrue(!maid.canAttack(replacement) && !CharacterTargets.canHit(maid, replacement),
                        "The same species should be protected again after a minute out of combat");
                helper.runAfterDelay(40, () -> {
                    helper.assertTrue(replacement.getHealth() == replacement.getMaxHealth()
                                    && maid.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).isEmpty(),
                            "Maid automatically targeted the species after authorization expired");
                    replacement.hurt(replacement.damageSources().playerAttack(owner), 2);
                    helper.assertTrue(maid.canAttack(replacement) && CharacterTargets.canHit(maid, replacement),
                            "A fresh owner hit did not renew the species authorization");
                    maid.discard();
                    replacement.discard();
                    level.getServer().getPlayerList().remove(owner);
                    helper.succeed();
                });
            });
        }

        static void checkDistantSpell(GameTestHelper helper) {
            var level = helper.getLevel();
            var origin = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
            var end = origin.offset(0, 0, 28);
            for (var block : net.minecraft.core.BlockPos.betweenClosed(origin.offset(-3, -1, -2), end.offset(3, -1, 2)))
                level.setBlockAndUpdate(block, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            for (var block : net.minecraft.core.BlockPos.betweenClosed(origin.offset(-2, 0, 0), end.offset(2, 3, 1)))
                level.setBlockAndUpdate(block, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            var type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("touhou_little_maid:maid"));
            var maid = (EntityMaid) type.create(level);
            var owner = helper.makeMockServerPlayerInLevel();
            owner.setPos(Vec3.atBottomCenterOf(origin.west(3)));
            maid.setPos(Vec3.atBottomCenterOf(origin));
            maid.tame(owner);
            maid.setTask(TaskManager.findTask(MaidDanmakuCompat.TASK_ID).orElseThrow());
            maid.setSchedule(MaidSchedule.ALL);
            maid.getBrain().setActiveActivityIfPossible(net.minecraft.world.entity.schedule.Activity.WORK);
            maid.setItemSlot(EquipmentSlot.MAINHAND, YoukaisHomecoming.MARISA_SPELL.getDefaultInstance());
            level.addFreshEntity(maid);
            var cow = EntityType.COW.create(level);
            cow.setPos(Vec3.atBottomCenterOf(end));
            cow.setNoAi(true);
            level.addFreshEntity(cow);
            maid.setData(InitTaskData.ATTACK_LIST, new AttackListData(Map.of(EntityType.getKey(EntityType.COW), MonsterType.HOSTILE)));
            var sawLaser = new java.util.concurrent.atomic.AtomicBoolean();
            helper.succeedWhen(() -> {
                boolean correctTarget = maid.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET)
                        .filter(target -> target == cow).isPresent();
                helper.assertTrue(correctTarget, "Maid brain did not acquire the listed target 28 blocks away. Work="
                        + maid.getBrain().isActive(net.minecraft.world.entity.schedule.Activity.WORK) + ", distance=" + maid.distanceTo(cow)
                        + ", line of sight=" + maid.hasLineOfSight(cow) + ", available=" + maid.canAttack(cow));
                var arena = new AABB(Vec3.atBottomCenterOf(origin), Vec3.atBottomCenterOf(end)).inflate(6);
                if (!level.getEntitiesOfClass(DanmakuLaser.class, arena, laser -> laser.getOwner() == maid).isEmpty())
                    sawLaser.set(true);
                helper.assertTrue(sawLaser.get(), "The spell card did not cast a maid-owned laser");
                maid.discard();
                cow.discard();
            });
        }

        static void check(GameTestHelper helper) {
            var level = helper.getLevel();
            var maidType = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("touhou_little_maid:maid"));
            var maid = (EntityMaid) maidType.create(level);
            var origin = helper.absoluteVec(new Vec3(1.5, 3, 1.5));
            maid.setPos(origin);
            maid.setNoAi(true);
            maid.setNoGravity(true);
            level.addFreshEntity(maid);
            var owner = helper.makeMockServerPlayerInLevel();
            maid.tame(owner);

            var task = (IRangedAttackTask) TaskManager.findTask(MaidDanmakuCompat.TASK_ID).orElseThrow();
            helper.assertTrue(task.searchRadius(maid) == new TaskDanmakuAttack().searchRadius(maid) && task.searchRadius(maid) > 16,
                    "Danmaku Battle changed the native attack radius");
            var first = helper.spawnWithNoFreeWill(EntityType.COW, 2, 3, 4);
            var second = helper.spawnWithNoFreeWill(EntityType.COW, 1, 3, 7);
            var other = helper.spawnWithNoFreeWill(EntityType.PIG, 1, 3, 4);
            first.setNoGravity(true);
            second.setNoGravity(true);
            other.setNoGravity(true);
            var cow = EntityType.getKey(EntityType.COW);
            helper.assertTrue(!task.canAttack(maid, first), "Unlisted passive targets must start protected");
            first.hurt(first.damageSources().playerAttack(owner), 2);
            boolean onlyListed = HomecomingConfig.maidDanmakuAttackListOnly();
            helper.assertTrue(task.canAttack(maid, second) != onlyListed && !task.canAttack(maid, other),
                    "Player damage must authorize the whole type under the default rules");
            helper.assertTrue(MaidDanmakuMemory.canAttack(level, owner.getUUID(), cow),
                    "Owner's temporary type authorization must be recorded by UUID");
            maid.setData(InitTaskData.ATTACK_LIST, new AttackListData(Map.of(cow, MonsterType.FRIENDLY)));
            helper.assertTrue(!task.canAttack(maid, second) && !CharacterTargets.canHit(maid, second),
                    "Friendly list did not override prior authorization");
            maid.setData(InitTaskData.ATTACK_LIST, new AttackListData(Map.of(cow, MonsterType.HOSTILE)));
            helper.assertTrue(task.canAttack(maid, second) && CharacterTargets.canHit(maid, second)
                    && !task.canAttack(maid, owner), "Hostile list did not allow the passive species or overrode player protection");
            maid.setItemSlot(EquipmentSlot.MAINHAND, DanmakuItem.get(DanmakuShape.CIRCLE, DyeColor.CYAN).getDefaultInstance());
            float cowHealth = second.getHealth();
            float pigHealth = other.getHealth();
            helper.assertTrue(task.canSee(maid, second), "The fixture should give the maid a clear line of sight");
            task.performRangedAttack(maid, second, 1);
            helper.succeedWhen(() -> {
                helper.assertTrue(second.getHealth() < cowHealth && other.getHealth() == pigHealth,
                        "Expected only the listed cow to lose health: cow=" + second.getHealth() + ", pig=" + other.getHealth());
                for (LivingEntity entity : new LivingEntity[]{maid, first, second, other}) entity.discard();
            });
        }
    }
}
