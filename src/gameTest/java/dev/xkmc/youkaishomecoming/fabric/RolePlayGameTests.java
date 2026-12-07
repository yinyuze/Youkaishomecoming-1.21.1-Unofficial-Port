package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.EmptyPoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class RolePlayGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "hypnosis", timeoutTicks = 460)
    public void brewingStandMakesLongSplashHypnosis(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, Blocks.BREWING_STAND);
        var stand = (net.minecraft.world.level.block.entity.BrewingStandBlockEntity) level.getBlockEntity(helper.absolutePos(pos));
        stand.setItem(0, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.WEAKNESS));
        stand.setItem(3, BuiltInRegistries.ITEM.get(id("stripped_mandrake_root")).getDefaultInstance());
        stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
        helper.runAfterDelay(410, () -> {
            var potion = stand.getItem(0).get(DataComponents.POTION_CONTENTS);
            helper.assertTrue(potion != null && potion.is(Hypnosis.POTION), "Brewing stand did not produce splash hypnosis");
            var extended = level.potionBrewing().mix(new ItemStack(Items.REDSTONE), stand.getItem(0));
            helper.assertTrue(extended.is(Items.SPLASH_POTION) && extended.get(DataComponents.POTION_CONTENTS).is(Hypnosis.LONG_POTION),
                    "Redstone did not extend splash hypnosis");
            helper.assertTrue(Hypnosis.POTION.value().getEffects().getFirst().getDuration() == 3600
                    && Hypnosis.LONG_POTION.value().getEffects().getFirst().getDuration() == 9600, "Brew durations differ");
            helper.assertTrue(level.potionBrewing().mix(new ItemStack(Items.DRAGON_BREATH), extended).is(Items.LINGERING_POTION),
                    "Extended hypnosis did not accept the normal lingering conversion");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "flesh_witness")
    public void hypnosisSuppressesFleshWarningThenSoberWitnessResponds(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
        var witness = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 3);
        var reimu = helper.spawn(CharacterContent.REIMU, 2, 2, 2);
        reimu.setNoAi(true);
        var level = helper.getLevel();
        var warning = level.getServer().getAdvancements().get(id("flesh_warn"));
        player.getAdvancements().revoke(warning, "flesh_warn");
        var flesh = BuiltInRegistries.ITEM.get(id("flesh"));
        witness.addEffect(new MobEffectInstance(Hypnosis.EFFECT, 200));
        player.eat(level, flesh.getDefaultInstance());
        helper.assertTrue(!player.getAdvancements().getOrStartProgress(warning).isDone() && reimu.getTarget() == null,
                "A hypnotized witness still called for a response");
        witness.removeEffect(Hypnosis.EFFECT);
        level.setBlockAndUpdate(helper.absolutePos(new BlockPos(1, 3, 2)), Blocks.STONE.defaultBlockState());
        player.eat(level, flesh.getDefaultInstance());
        helper.assertTrue(!player.getAdvancements().getOrStartProgress(warning).isDone(), "A witness saw through a wall");
        level.setBlockAndUpdate(helper.absolutePos(new BlockPos(1, 3, 2)), Blocks.AIR.defaultBlockState());
        player.eat(level, flesh.getDefaultInstance());
        helper.assertTrue(player.getAdvancements().getOrStartProgress(warning).isDone() && reimu.getTarget() == null
                && player.hasEffect(MobEffects.DARKNESS), "First public meal should warn only");
        player.eat(level, flesh.getDefaultInstance());
        helper.assertTrue(reimu.getTarget() == player, "Second public meal did not draw the nearby maiden");
        reimu.discard();
        witness.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "feeding_flesh")
    public void directlyFeedingReimuFleshTargetsPlayerWithoutEatingIt(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var reimu = helper.spawn(CharacterContent.REIMU, 1, 2, 1);
        reimu.setNoAi(true);
        var flesh = BuiltInRegistries.ITEM.get(id("cooked_flesh"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(flesh, 2));
        var offered = reimu.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(offered.consumesAction() && reimu.getTarget() == player && player.getMainHandItem().getCount() == 2,
                "Offering flesh failed: " + offered + ", target " + reimu.getTarget()
                        + ", hand " + player.getMainHandItem());
        reimu.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "maiden_absence")
    public void idleMaidensRespectTheirStructureAndLeaveWhenUnobserved(GameTestHelper helper) {
        var reimu = helper.spawn(CharacterContent.REIMU, 1, 2, 1);
        var marisa = helper.spawn(CharacterContent.MARISA, 2, 2, 1);
        var sanae = helper.spawn(CharacterContent.SANAE, 3, 2, 1);
        reimu.restrictTo(reimu.blockPosition(), 8);
        for (int tick = 1; tick <= 740; tick++) {
            reimu.tickCount = tick;
            marisa.tickCount = tick;
            sanae.tickCount = tick;
            reimu.customServerAiStep();
            if (!marisa.isRemoved()) marisa.customServerAiStep();
            sanae.customServerAiStep();
        }
        helper.assertTrue(reimu.isAlive() && sanae.isAlive() && marisa.isRemoved(),
                "An idle maiden ignored her leave condition");
        reimu.discard();
        sanae.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "legacy_reputation")
    public void reputationSwitchAndDamageHaveIndependentEffects(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var rumia = helper.spawn(CharacterContent.RUMIA, 1, 2, 1);
        rumia.setNoAi(true);
        rumia.hurt(rumia.damageSources().playerAttack(player), 3);
        boolean enabled = HomecomingConfig.reputationEnabled();
        helper.assertTrue(CharacterReputation.score(player, CharacterContent.RUMIA) == (enabled ? -5 : 0),
                "First weak hit reputation loss did not respect the switch");
        helper.assertTrue(CharacterReputation.score(player, CharacterContent.CIRNO) == 0,
                "A Rumia interaction altered Cirno's reputation");
        rumia.invulnerableTime = 0;
        float hp = rumia.getHealth();
        var danmaku = helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DanmakuDamage.ORDINARY);
        rumia.hurt(new DamageSource(danmaku, player), 4);
        helper.assertTrue(rumia.getHealth() < hp && CharacterReputation.score(player, CharacterContent.RUMIA) == (enabled ? -5 : 0),
                "Danmaku was blocked by reputation or caused the melee reputation penalty");
        CharacterReputation.gain(player, CharacterContent.REIMU, 150, 300);
        helper.assertTrue(CharacterReputation.state(player, CharacterContent.REIMU)
                == (enabled ? CharacterReputation.State.FRIEND : CharacterReputation.State.STRANGER), "Friend threshold did not respect the setting");
        var snapshot = player.saveWithoutId(new CompoundTag());
        helper.assertTrue(snapshot.toString().contains("legacy_reputation") == enabled,
                "Player's persisted reputation does not match the setting");
        rumia.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "legacy_feeding")
    public void reputationFeedingKeepsHistoryAndHonorsDisabledState(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var reimu = helper.spawn(CharacterContent.REIMU, 1, 2, 1);
        reimu.setNoAi(true);
        var apple = new ItemStack(Items.APPLE, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, apple);
        reimu.interact(player, InteractionHand.MAIN_HAND);
        var tag = reimu.saveWithoutId(new CompoundTag());
        tag.putInt("FeedCooldown", 0);
        reimu.load(tag);
        reimu.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(apple.isEmpty(), "Feeding changed while old reputation was disabled");
        helper.assertTrue(CharacterReputation.score(player, CharacterContent.REIMU) == (HomecomingConfig.reputationEnabled() ? 6 : 0),
                "The second apple should give two points after the original four-point award");
        reimu.discard();
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "legacy_donation")
    public void onlyShrineDonationsCountTowardReputation(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        var pos = helper.absolutePos(new BlockPos(1, 2, 1));
        var chunkPos = new ChunkPos(pos);
        var chunk = level.getChunk(chunkPos.x, chunkPos.z);
        var shrine = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getOrThrow(ResourceKey.create(Registries.STRUCTURE, id("hakurei_shrine")));
        var piece = new PoolElementStructurePiece(level.getStructureManager(), EmptyPoolElement.INSTANCE, pos,
                0, Rotation.NONE, new BoundingBox(pos), LiquidSettings.APPLY_WATERLOGGING);
        var start = new StructureStart(shrine, chunkPos, 0, new PiecesContainer(java.util.List.of(piece)));
        var starts = new java.util.HashMap<>(chunk.getAllStarts());
        var references = new java.util.HashMap<>(chunk.getAllReferences());
        references.computeIfPresent(shrine, (key, previous) -> new it.unimi.dsi.fastutil.longs.LongOpenHashSet(previous));
        var previousState = level.getBlockState(pos);
        var box = ShrineBlocks.DONATION_BOX.defaultBlockState();
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var gold = new ItemStack(Items.GOLD_BLOCK, 2);
        try {
            level.setBlock(pos, box, Block.UPDATE_CLIENTS);
            box.useItemOn(gold, level, player, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(gold.getCount() == 2, "Unbound donation collected a gold block");
            chunk.setStartForStructure(shrine, start);
            chunk.addReferenceForStructure(shrine, chunkPos.toLong());
            box.useItemOn(gold, level, player, InteractionHand.MAIN_HAND, hit);
            boolean enabled = HomecomingConfig.reputationEnabled();
            helper.assertTrue(gold.getCount() == (enabled ? 1 : 2)
                    && CharacterReputation.score(player, CharacterContent.REIMU) == (enabled ? 81 : 0),
                    "Shrine donation failed to respect the reputation setting");
        } finally {
            level.setBlock(pos, previousState, Block.UPDATE_CLIENTS);
            chunk.setAllStarts(starts);
            chunk.setAllReferences(references);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rumia_harvest")
    public void wornRumiaHairbandCanDoubleFleshButCollectsOnlyOneBottle(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.HEAD, CharacterContent.RUMIA_HAIRBAND.getDefaultInstance());
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GLASS_BOTTLE, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, BuiltInRegistries.ITEM.get(
                net.minecraft.resources.ResourceLocation.parse("farmersdelight:flint_knife")).getDefaultInstance());
        player.addEffect(new MobEffectInstance(FleshFoods.YOUKAIFYING, 200));
        var victim = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 1);
        victim.setRemainingFireTicks(100);
        victim.hurt(victim.damageSources().playerAttack(player), 100);
        var cooked = BuiltInRegistries.ITEM.get(id("cooked_flesh"));
        long count = level.getEntitiesOfClass(ItemEntity.class, victim.getBoundingBox().inflate(2)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(cooked)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(count == 2 && player.getOffhandItem().getCount() == 1 && player.getInventory().countItem(
                BuiltInRegistries.ITEM.get(id("blood_bottle"))) == 1, "Knife and hairband stacked incorrectly");
        helper.succeed();
    }
}
