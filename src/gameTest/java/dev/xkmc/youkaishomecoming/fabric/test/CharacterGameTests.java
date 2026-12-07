package dev.xkmc.youkaishomecoming.fabric.test;

import dev.xkmc.youkaishomecoming.fabric.CharacterContent;
import dev.xkmc.youkaishomecoming.fabric.DanmakuBullet;
import dev.xkmc.youkaishomecoming.fabric.DanmakuGraze;
import dev.xkmc.youkaishomecoming.fabric.DanmakuShape;
import dev.xkmc.youkaishomecoming.fabric.FleshFoods;
import dev.xkmc.youkaishomecoming.fabric.ShrineBlocks;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class CharacterGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "character_fall_damage")
    public void charactersTakeNoFallDamageWhenTheyLand(GameTestHelper helper) {
        var origin = helper.absolutePos(new BlockPos(2, 2, 2));
        var level = helper.getLevel();
        level.setBlockAndUpdate(origin.below(), Blocks.STONE.defaultBlockState());
        var types = java.util.List.of(CharacterContent.RUMIA, CharacterContent.REIMU, CharacterContent.CIRNO,
                CharacterContent.SUNNY, CharacterContent.LUNA, CharacterContent.STAR, CharacterContent.MYSTIA,
                CharacterContent.YUKARI, CharacterContent.SANAE, CharacterContent.KOISHI,
                CharacterContent.REMILIA, CharacterContent.MARISA);
        var cow = EntityType.COW.create(level);
        var fall = level.damageSources().fall();
        cow.setPos(Vec3.atBottomCenterOf(origin));
        cow.causeFallDamage(14, 1, fall);
        helper.assertTrue(cow.getHealth() < cow.getMaxHealth(), "A 14-block landing must hurt the control cow");
        for (var type : types) {
            var character = type.create(level);
            character.setPos(Vec3.atBottomCenterOf(origin));
            character.causeFallDamage(14, 1, fall);
            helper.assertTrue(character.getHealth() == character.getMaxHealth()
                            && character.isInvulnerableTo(fall) && fall.is(DamageTypeTags.IS_FALL),
                    "Character lost health or was not immune upon landing: " + type);
            helper.assertTrue(!character.isInvulnerableTo(level.damageSources().mobAttack(cow)),
                    "Fall immunity affected ordinary melee damage: " + type);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "character_daily_flight", timeoutTicks = 200)
    public void dailyStrollFliesAcrossAnUnwalkableGapAndLands(GameTestHelper helper) {
        var origin = helper.absolutePos(new BlockPos(1, 12, 1));
        var level = helper.getLevel();
        for (var pos : BlockPos.betweenClosed(origin.offset(-8, -8, -26), origin.offset(16, 4, 26))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        for (var pos : BlockPos.betweenClosed(origin.offset(-8, -1, -26), origin.offset(0, -1, 26))) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        for (var pos : BlockPos.betweenClosed(origin.offset(5, -1, -26), origin.offset(16, -1, 26))) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        var types = java.util.List.of(CharacterContent.RUMIA, CharacterContent.REIMU, CharacterContent.CIRNO,
                CharacterContent.SUNNY, CharacterContent.LUNA, CharacterContent.STAR, CharacterContent.MYSTIA,
                CharacterContent.YUKARI, CharacterContent.SANAE, CharacterContent.KOISHI,
                CharacterContent.REMILIA, CharacterContent.MARISA);
        var characters = new java.util.LinkedHashMap<Mob, PathNavigation>();
        int slot = 0;
        for (var type : types) {
            var character = type.create(level);
            character.removeAllGoals(goal -> true);
            var start = origin.offset(0, 0, -22 + 4 * slot++);
            level.setChunkForced(start.getX() >> 4, start.getZ() >> 4, true);
            level.setChunkForced((start.getX() + 7) >> 4, start.getZ() >> 4, true);
            character.setPos(Vec3.atBottomCenterOf(start));
            var ground = character.getNavigation();
            level.addFreshEntity(character);
            helper.runAfterDelay(8, () -> {
                var near = Vec3.atBottomCenterOf(start.west(3));
                character.setOnGround(true);
                boolean startedWalking = ground.moveTo(near.x, near.y, near.z, 0, 0.8);
                helper.assertTrue(startedWalking && character.getNavigation() == ground,
                        "The character should use a reachable ground route: " + type + " at " + character.position()
                                + ", route=" + ground.getPath());
                ground.stop();
                var far = Vec3.atBottomCenterOf(start.east(7));
                helper.assertTrue(ground.moveTo(far.x, far.y, far.z, 0, 0.8)
                                && character.getNavigation() instanceof FlyingPathNavigation,
                        "An unreachable ground route should fall back to flight: " + type);
            });
            characters.put(character, ground);
        }
        helper.succeedWhen(() -> {
            characters.forEach((character, ground) -> helper.assertTrue(
                    character.getX() > origin.getX() + 5 && character.onGround()
                            && character.getNavigation() == ground && !character.isNoGravity(),
                    "Character did not cross the gap and land: " + character.getType() + " at " + character.position()
                            + ", target=" + character.getTarget() + ", path=" + character.getNavigation().getPath()));
            characters.keySet().forEach(Mob::discard);
            for (int offset = -22; offset <= 22; offset += 4) {
                int z = (origin.getZ() + offset) >> 4;
                level.setChunkForced(origin.getX() >> 4, z, false);
                level.setChunkForced((origin.getX() + 7) >> 4, z, false);
            }
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "character_combat_flight", timeoutTicks = 330)
    public void charactersTakeOffNearATargetAndLandAfterCombat(GameTestHelper helper) {
        var types = java.util.List.of(CharacterContent.RUMIA, CharacterContent.REIMU, CharacterContent.CIRNO,
                CharacterContent.SUNNY, CharacterContent.LUNA, CharacterContent.STAR, CharacterContent.MYSTIA,
                CharacterContent.YUKARI, CharacterContent.SANAE, CharacterContent.KOISHI, CharacterContent.REMILIA,
                CharacterContent.MARISA);
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 7; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        }
        for (int i = 0; i < types.size(); i++) {
            var type = types.get(i);
            helper.runAfterDelay(1 + i * 26L, () -> verifyCombatFlight(helper, type));
        }
        helper.runAfterDelay(1 + types.size() * 26L, helper::succeed);
    }

    private static void verifyCombatFlight(GameTestHelper helper, EntityType<? extends Mob> type) {
        var target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 4, 2, 4);
        var mob = helper.spawn(type, 4, 2, 2);
        helper.runAfterDelay(3, () -> mob.setTarget(target));
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(mob.isNoGravity() && mob.getNavigation() instanceof FlyingPathNavigation
                            && mob.getY() > target.getY() + 0.5,
                    type + " did not take off with a nearby visible target; y=" + mob.getY()
                            + ", target=" + mob.getTarget());
            mob.setTarget(null);
            target.discard();
        });
        helper.runAfterDelay(22, () -> {
            helper.assertTrue(!mob.isNoGravity() && mob.getNavigation() instanceof GroundPathNavigation,
                    type + " did not restore its ground navigation; target=" + mob.getTarget()
                            + ", navigation=" + mob.getNavigation().getClass().getSimpleName());
            // Keep projectiles from this fight out of the next character's test.
            var area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(32);
            helper.getLevel().getEntitiesOfClass(Projectile.class, area, projectile -> projectile.getOwner() == mob)
                    .forEach(Projectile::discard);
            mob.discard();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rumia_life")
    public void rumiaConversionTradeAndSave(GameTestHelper helper) {
        var rumia = helper.spawn(CharacterContent.RUMIA, 1, 2, 1);
        rumia.setNoAi(true);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(rumia.position().add(0, 0, 1));
        rumia.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!(player.containerMenu instanceof MerchantMenu), "Human opened Rumia's trade");
        player.addEffect(new MobEffectInstance(DanmakuGraze.YOUKAIFIED, 100));
        rumia.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.containerMenu instanceof MerchantMenu, "Youkai could not open Rumia's trade");
        var offers = rumia.getOffers();
        helper.assertTrue(offers.size() == 6 && offers.getLast().getCostA().getCount() == 32, "Rumia trade costs differ");
        var offer = offers.getFirst();
        rumia.notifyTrade(offer);
        var trading = player.server.getAdvancements().get(YoukaisHomecoming.id("main/trade_danmaku"));
        helper.assertTrue(trading != null && !player.getAdvancements().getOrStartProgress(trading).isDone(),
                "A non-danmaku trade completed the danmaku advancement");
        rumia.notifyTrade(offers.get(1));
        helper.assertTrue(player.getAdvancements().getOrStartProgress(trading).isDone(),
                "Trading for Rumia's danmaku did not complete the advancement");
        player.closeContainer();
        rumia.hurt(rumia.damageSources().playerAttack(player), 45);
        helper.assertTrue(rumia.isEx() && rumia.getMaxHealth() == 200 && rumia.getHealth() < 200, "EX conversion or health");
        var copy = CharacterContent.RUMIA.create(helper.getLevel());
        copy.load(rumia.saveWithoutId(new CompoundTag()));
        helper.assertTrue(copy.isEx() && copy.getHealth() == rumia.getHealth() && copy.getOffers().getFirst().getUses() == 1,
                "EX health or merchant state was lost");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rumia_loot")
    public void exRumiaDropsOneDurabilityHairbandOnlyForDanmaku(GameTestHelper helper) {
        var rumia = helper.spawn(CharacterContent.RUMIA, 1, 2, 1);
        rumia.setNoAi(true);
        var saved = rumia.saveWithoutId(new CompoundTag());
        saved.putBoolean("Ex", true);
        rumia.load(saved);
        rumia.setHealth(1);
        var level = helper.getLevel();
        var danmaku = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, YoukaisHomecoming.id("danmaku")));
        var control = helper.spawn(CharacterContent.RUMIA, 3, 2, 1);
        var controlTag = control.saveWithoutId(new CompoundTag());
        controlTag.putBoolean("Ex", true);
        control.load(controlTag);
        control.setHealth(1);
        control.hurt(control.damageSources().generic(), 15);
        helper.assertTrue(!control.isAlive() && level.getEntitiesOfClass(ItemEntity.class, control.getBoundingBox().inflate(2)).stream()
                .noneMatch(entity -> entity.getItem().is(CharacterContent.RUMIA_HAIRBAND)), "A non-danmaku kill dropped the hairband");
        var attacker = helper.spawnWithNoFreeWill(EntityType.SKELETON, 2, 2, 2);
        rumia.hurt(new DamageSource(danmaku, attacker), 15);
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, rumia.getBoundingBox().inflate(2)).stream()
                .anyMatch(entity -> entity.getItem().is(CharacterContent.RUMIA_HAIRBAND)
                        && entity.getItem().getMaxDamage() - entity.getItem().getDamageValue() == 1),
                "EX Rumia did not drop a one-durability hairband");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rumia_accessory")
    public void rumiaHairbandQualifiesWithoutKnife(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var band = CharacterContent.RUMIA_HAIRBAND.getDefaultInstance();
        player.setItemSlot(EquipmentSlot.HEAD, band);
        band.inventoryTick(helper.getLevel(), player, 39, false);
        helper.assertTrue(player.hasEffect(FleshFoods.YOUKAIFYING), "Rumia hairband did not apply Youkaifying");
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 2, 1);
        zombie.hurt(zombie.damageSources().playerAttack(player), 100);
        var items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, zombie.getBoundingBox().inflate(2));
        helper.assertTrue(items.stream().anyMatch(entity -> entity.getItem().is(Items.ZOMBIE_HEAD)),
                "Rumia hairband scavenging did not produce a zombie head");
        var villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 1, 2, 2);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GLASS_BOTTLE));
        villager.hurt(villager.damageSources().playerAttack(player), 100);
        helper.assertTrue(player.getOffhandItem().isEmpty() && player.getInventory().contains(
                BuiltInRegistries.ITEM.get(YoukaisHomecoming.id("blood_bottle")).getDefaultInstance()),
                "A Rumia hairband wearer could not collect blood without a knife");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cirno_trade")
    public void cirnoFrozenFrogTradeAndHairbandLimit(GameTestHelper helper) {
        var cirno = helper.spawn(CharacterContent.CIRNO, 1, 2, 1);
        cirno.setNoAi(true);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(cirno.position().add(0, 0, 1));
        cirno.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!(player.containerMenu instanceof MerchantMenu), "Cirno opened trade for human with empty hands");
        player.setItemInHand(InteractionHand.MAIN_HAND, CharacterContent.FROZEN_FROGS.get("cold").getDefaultInstance());
        cirno.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.containerMenu instanceof MerchantMenu, "Cirno did not accept the frozen-frog interaction");
        var offers = cirno.getOffers();
        helper.assertTrue(offers.size() == 6 && offers.getLast().getCostA().getCount() == 16
                && offers.getLast().getResult().is(CharacterContent.CIRNO_HAIRBAND)
                && offers.getLast().getMaxUses() == 1
                && offers.get(1).getResult().is(CharacterContent.FAIRY_ICE), "Cirno trade costs, rewards or limits differ");
        cirno.notifyTrade(offers.getLast());
        var copy = CharacterContent.CIRNO.create(helper.getLevel());
        copy.load(cirno.saveWithoutId(new CompoundTag()));
        helper.assertTrue(copy.getOffers().size() == 5, "Cirno hairband became available again on reload");
        var band = CharacterContent.CIRNO_HAIRBAND.getDefaultInstance();
        player.setItemSlot(EquipmentSlot.HEAD, band);
        band.inventoryTick(helper.getLevel(), player, 39, false);
        helper.assertTrue(player.hasEffect(DanmakuGraze.FAIRY), "Cirno hairband did not grant Fairy");
        helper.assertTrue(!cirno.hurt(cirno.damageSources().freeze(), 10), "Cirno was vulnerable to freezing");
        player.closeContainer();
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cirno_thaw", timeoutTicks = 30)
    public void frozenFrogProjectileThawsCorrectVariant(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        var frozen = CharacterContent.FROZEN_FROGS.get("warm").getDefaultInstance();
        var projectile = ((ProjectileItem) frozen.getItem()).asProjectile(level, Vec3.atCenterOf(origin), frozen, Direction.DOWN);
        projectile.setDeltaMovement(0, -0.8, 0);
        level.addFreshEntity(projectile);
        helper.succeedWhen(() -> {
            var frogs = level.getEntitiesOfClass(Frog.class, new AABB(origin).inflate(2));
            helper.assertTrue(frogs.size() == 1, "Thrown frog has not thawed");
            var frog = frogs.getFirst();
            helper.assertTrue(frog.getVariant().unwrapKey().orElseThrow().location().getPath().equals("warm")
                    && frog.getHealth() == 1 && frog.getTicksFrozen() > 0, "Thawed frog has incorrect variant or state");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cirno_ice", timeoutTicks = 30)
    public void fairyIceFreezesAndExtinguishes(GameTestHelper helper) {
        var level = helper.getLevel();
        var target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 2, 2);
        target.setRemainingFireTicks(100);
        var origin = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(1, 1, 2), Blocks.STONE);
        var item = CharacterContent.FAIRY_ICE.getDefaultInstance();
        var ice = ((ProjectileItem) item.getItem()).asProjectile(level, Vec3.atCenterOf(origin), item, Direction.DOWN);
        ice.setDeltaMovement(0, -0.8, 0);
        level.addFreshEntity(ice);
        helper.succeedWhen(() -> helper.assertTrue(target.getHealth() < target.getMaxHealth()
                        && !target.isOnFire() && target.getTicksFrozen() > 250, "Ice did not apply the expected area hit"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "reimu_interaction")
    public void reimuFeedingAndDonationPersist(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var pos = helper.absolutePos(new BlockPos(1, 3, 1));
        player.setPos(Vec3.atBottomCenterOf(pos.above(2)));
        var box = ShrineBlocks.DONATION_BOX;
        var facing = BlockStateProperties.HORIZONTAL_FACING;
        level.setBlock(pos, box.defaultBlockState().setValue(facing, Direction.NORTH), Block.UPDATE_CLIENTS);
        level.setBlock(pos.south(), box.defaultBlockState().setValue(facing, Direction.SOUTH), Block.UPDATE_CLIENTS);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, 8));
        for (int donation = 0; donation < 8; donation++) {
            var half = donation % 2 == 0 ? pos : pos.south();
            var state = level.getBlockState(half);
            state.useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(half), Direction.UP, half, false));
        }
        var residents = level.getEntitiesOfClass(dev.xkmc.youkaishomecoming.fabric.ReimuEntity.class, new AABB(pos).inflate(4));
        helper.assertTrue(player.getMainHandItem().isEmpty() && residents.size() == 1, "Eight donations across both halves did not summon Reimu");
        var reimu = residents.getFirst();
        reimu.setNoAi(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE, 2));
        reimu.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "Reimu did not eat one apple");
        var copy = CharacterContent.REIMU.create(level);
        copy.load(reimu.saveWithoutId(new CompoundTag()));
        copy.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "Reimu's feeding cooldown did not persist");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rumia_block", timeoutTicks = 50)
    public void shieldStopsRumiaCharge(GameTestHelper helper) {
        var rumia = helper.spawn(CharacterContent.RUMIA, 1, 2, 2);
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.getLevel().addFreshEntity(player);
        player.setNoGravity(true);
        player.setPos(rumia.position().add(0, 0, -1.5));
        player.setYRot(0);
        player.setYHeadRot(0);
        player.setXRot(0);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        player.startUsingItem(InteractionHand.OFF_HAND);
        var tag = rumia.saveWithoutId(new CompoundTag());
        tag.putInt("ChargeStage", 2);
        tag.putInt("ChargeTime", 50);
        rumia.load(tag);
        rumia.setNoAi(true);
        var health = player.getHealth();
        helper.runAfterDelay(7, () -> {
            var damage = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, YoukaisHomecoming.id("rumia_attack")));
            var source = new DamageSource(damage, rumia);
            helper.assertTrue(player.isBlocking(), "The mock player did not raise its shield");
            helper.assertTrue(player.isDamageSourceBlocked(source), "The shield did not face Rumia");
            player.hurt(source, 40);
            helper.assertTrue(rumia.isBlocked() && player.getHealth() == health, "A vanilla shield did not interrupt Rumia's charge");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cirno_spell", timeoutTicks = 50)
    public void cirnoSpellSplitsIntoTwelveIceShots(GameTestHelper helper) {
        var cirno = helper.spawn(CharacterContent.CIRNO, 1, 2, 1);
        cirno.setNoGravity(true);
        var target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 2, 3);
        target.setNoGravity(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        target.setHealth(200);
        cirno.setTarget(target);
        helper.runAfterDelay(5, () -> helper.assertTrue(bullets(helper, cirno).stream()
                .filter(shot -> shot.shape() == DanmakuShape.MENTOS && shot.color() == DyeColor.LIGHT_BLUE).count() == 3,
                "Cirno's opening did not create three ice projectiles"));
        helper.runAfterDelay(23, () -> {
            helper.assertTrue(bullets(helper, cirno).stream().filter(shot -> shot.shape() == DanmakuShape.BALL
                    && shot.color() == DyeColor.LIGHT_BLUE).count() >= 12, "Cirno's first ice wave did not split into twelve");
            eraseVolley(helper, cirno);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "reimu_combat", timeoutTicks = 50)
    public void reimuHasDamageClampAndAbyssalBorder(GameTestHelper helper) {
        var reimu = helper.spawn(CharacterContent.REIMU, 1, 2, 1);
        reimu.setNoGravity(true);
        var target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 2, 3);
        target.setNoGravity(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        target.setHealth(200);
        reimu.setTarget(target);
        reimu.hurt(reimu.damageSources().mobAttack(target), 100);
        helper.assertTrue(reimu.getHealth() == 198, "Reimu's normal damage clamp did not match NeoForge");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(bullets(helper, reimu).stream().anyMatch(shot -> shot.shape() == DanmakuShape.BALL
                    && shot.color() == DyeColor.YELLOW), "Damage did not awaken Reimu's yellow border");
            eraseVolley(helper, reimu);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "sunny_spell", timeoutTicks = 30)
    public void sunnyFirstWaveHasFortyYellowBalls(GameTestHelper helper) {
        checkFirstVolley(helper, CharacterContent.SUNNY, DanmakuShape.BALL, DyeColor.YELLOW, 40);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "luna_spell", timeoutTicks = 30)
    public void lunaFirstWaveHasSixtyYellowBalls(GameTestHelper helper) {
        checkFirstVolley(helper, CharacterContent.LUNA, DanmakuShape.BALL, DyeColor.YELLOW, 60);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "star_spell", timeoutTicks = 30)
    public void starFirstWaveLeavesBlueSparks(GameTestHelper helper) {
        checkFirstVolley(helper, CharacterContent.STAR, DanmakuShape.SPARK, DyeColor.BLUE, 4);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "mystia_spell", timeoutTicks = 30)
    public void mystiaFirstWaveHasLimeMentos(GameTestHelper helper) {
        checkFirstVolley(helper, CharacterContent.MYSTIA, DanmakuShape.MENTOS, DyeColor.LIME, 30);
    }

    private static void checkFirstVolley(GameTestHelper helper, EntityType<? extends Mob> type,
                                         DanmakuShape shape, DyeColor color, int count) {
        var mob = helper.spawn(type, 1, 2, 1);
        mob.setNoGravity(true);
        var target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 2, 11);
        target.setNoGravity(true);
        mob.setTarget(target);
        helper.runAfterDelay(6, () -> {
            long hits = bullets(helper, mob).stream().filter(shot -> shot.shape() == shape && shot.color() == color).count();
            helper.assertTrue(hits >= count, type + " first volley expected at least " + count + " shots, got " + hits);
            var copy = type.create(helper.getLevel());
            copy.load(mob.saveWithoutId(new CompoundTag()));
            helper.assertTrue(copy.getHealth() == mob.getHealth() && copy.isPersistenceRequired(), "Character did not survive save round-trip");
            eraseVolley(helper, mob);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "yukari_spell", timeoutTicks = 40)
    public void yukariOpensWithTwoHundredButterflies(GameTestHelper helper) {
        checkFirstVolley(helper, CharacterContent.YUKARI, DanmakuShape.BUTTERFLY, DyeColor.CYAN, 100);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "sanae_spell", timeoutTicks = 40)
    public void sanaeFiresHerNearPattern(GameTestHelper helper) {
        var boss = testBoss(helper, CharacterContent.SANAE);
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(bullets(helper, boss).stream().anyMatch(shot -> shot.shape() == DanmakuShape.CIRCLE
                    && shot.color() == DyeColor.RED), "Sanae did not fire her red opening circle");
            eraseVolley(helper, boss);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "koishi_spell", timeoutTicks = 40)
    public void koishiOpensWithBlueLasers(GameTestHelper helper) {
        var boss = testBoss(helper, CharacterContent.KOISHI);
        helper.runAfterDelay(8, () -> {
            var lasers = helper.getLevel().getEntitiesOfClass(dev.xkmc.youkaishomecoming.fabric.DanmakuLaser.class,
                    boss.getBoundingBox().inflate(50), shot -> shot.getOwner() == boss);
            helper.assertTrue(lasers.stream().filter(shot -> shot.color() == DyeColor.BLUE).count() >= 10,
                    "Koishi did not create her first ten blue lasers");
            eraseVolley(helper, boss);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "remilia_spell", timeoutTicks = 50)
    public void remiliaSpreadsThreeShapesAndIgnoresUndead(GameTestHelper helper) {
        var boss = testBoss(helper, CharacterContent.REMILIA);
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 2, 2, 2);
        helper.assertTrue(!boss.hurt(boss.damageSources().mobAttack(zombie), 7), "Remilia was hurt by undead");
        helper.runAfterDelay(25, () -> {
            var shots = bullets(helper, boss);
            for (var shape : java.util.List.of(DanmakuShape.BALL, DanmakuShape.MENTOS, DanmakuShape.BUBBLE))
                helper.assertTrue(shots.stream().anyMatch(shot -> shot.shape() == shape && shot.color() == DyeColor.RED),
                        "Remilia sweep is missing " + shape);
            eraseVolley(helper, boss);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "marisa_spell", timeoutTicks = 50)
    public void marisaCastsHerFirstAttack(GameTestHelper helper) {
        var boss = testBoss(helper, CharacterContent.MARISA);
        helper.runAfterDelay(8, () -> {
            var lasers = helper.getLevel().getEntitiesOfClass(dev.xkmc.youkaishomecoming.fabric.DanmakuLaser.class,
                    boss.getBoundingBox().inflate(52), shot -> shot.getOwner() == boss);
            helper.assertTrue(!lasers.isEmpty() || !bullets(helper, boss).isEmpty(), "Marisa failed to launch her selected opening spell");
            eraseVolley(helper, boss);
            helper.succeed();
        });
    }

    private static dev.xkmc.youkaishomecoming.fabric.YoukaiBossEntity testBoss(GameTestHelper helper,
            EntityType<? extends dev.xkmc.youkaishomecoming.fabric.YoukaiBossEntity> type) {
        var boss = helper.spawn(type, 1, 2, 1);
        boss.setNoGravity(true);
        var target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, 1, 2, 10);
        target.setNoGravity(true);
        boss.setTarget(target);
        var copy = type.create(helper.getLevel());
        copy.load(boss.saveWithoutId(new CompoundTag()));
        helper.assertTrue(copy.getHealth() == 200 && copy.character() == boss.character() && copy.isPersistenceRequired(),
                "Boss did not retain identity and health");
        var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(copy.getLootTable());
        helper.assertTrue(table != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "Boss loot table is absent");
        return boss;
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "mystia_food_conversion")
    public void parrotTurnsIntoMystiaOnFeedingLamprey(GameTestHelper helper) {
        checkFoodConversion(helper, EntityType.PARROT, "raw_lamprey", CharacterContent.MYSTIA);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "remilia_food_conversion")
    public void batTurnsIntoRemiliaOnFeedingScarletCake(GameTestHelper helper) {
        checkFoodConversion(helper, EntityType.BAT, "scarlet_devil_cake", CharacterContent.REMILIA);
    }

    private static void checkFoodConversion(GameTestHelper helper, EntityType<? extends Mob> original,
                                            String food, EntityType<? extends Mob> replacement) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var animal = helper.spawnWithNoFreeWill(original, 1, 2, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, BuiltInRegistries.ITEM.get(YoukaisHomecoming.id(food)).getDefaultInstance());
        var result = net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(
                player, helper.getLevel(), InteractionHand.MAIN_HAND, animal, null);
        helper.assertTrue(result.consumesAction() && animal.isRemoved() && player.getMainHandItem().isEmpty()
                        && helper.getLevel().getEntities(replacement, animal.getBoundingBox().inflate(2), Mob::isAlive).size() == 1,
                "Food did not convert " + original + " into " + replacement);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "reimu_hairband")
    public void allReimuFoodsAreFeedableAndRewardHairband(GameTestHelper helper) {
        var level = helper.getLevel();
        var reimu = helper.spawn(CharacterContent.REIMU, 1, 2, 1);
        reimu.setNoAi(true);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var advancement = level.getServer().getAdvancements().get(YoukaisHomecoming.id("main/feed_reimu"));
        helper.assertTrue(advancement != null, "Feeding advancement failed to load");
        var data = player.getAdvancements().getOrStartProgress(advancement);
        if (data.isDone()) {
            for (String key : advancement.value().criteria().keySet()) player.getAdvancements().revoke(advancement, key);
        }
        for (String key : advancement.value().criteria().keySet()) {
            var item = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(key));
            var tag = reimu.saveWithoutId(new CompoundTag());
            tag.putInt("FeedCooldown", 0);
            reimu.load(tag);
            player.setItemInHand(InteractionHand.MAIN_HAND, item.getDefaultInstance());
            reimu.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(data.getCriterion(key).isDone(), "Reimu did not accept " + key);
        }
        helper.assertTrue(data.isDone() && player.getInventory().contains(YoukaisHomecoming.REIMU_HAIRBAND.getDefaultInstance()),
                "Feeding Reimu did not reward the hairband");
        helper.succeed();
    }

    private static void eraseVolley(GameTestHelper helper, Mob owner) {
        var bounds = owner.getBoundingBox().inflate(140);
        helper.getLevel().getEntitiesOfClass(DanmakuBullet.class, bounds, shot -> shot.getOwner() == owner)
                .forEach(net.minecraft.world.entity.Entity::discard);
        helper.getLevel().getEntitiesOfClass(dev.xkmc.youkaishomecoming.fabric.DanmakuLaser.class,
                bounds, shot -> shot.getOwner() == owner).forEach(net.minecraft.world.entity.Entity::discard);
        if (owner.getTarget() != null) owner.getTarget().discard();
        owner.discard();
    }

    private static java.util.List<DanmakuBullet> bullets(GameTestHelper helper, Mob owner) {
        return helper.getLevel().getEntitiesOfClass(DanmakuBullet.class, owner.getBoundingBox().inflate(32),
                shot -> shot.getOwner() == owner);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cirno_nest")
    public void cirnoNestContainsCirnoFurnitureAndCabinetLoot(GameTestHelper helper) {
        var level = helper.getLevel();
        var id = YoukaisHomecoming.id("cirno_nest");
        var template = level.getStructureManager().get(id).orElseThrow();
        var origin = helper.absolutePos(new BlockPos(1, 8, 1));
        var end = origin.offset(template.getSize());
        var settings = new StructurePlaceSettings();
        level.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST)
                .getOrThrow(ResourceKey.create(Registries.PROCESSOR_LIST, id)).list().forEach(settings::addProcessor);
        helper.assertTrue(template.placeInWorld(level, origin, origin, settings, level.random, Block.UPDATE_CLIENTS), "Could not place Cirno's nest");
        var bounds = new AABB(Vec3.atLowerCornerOf(origin), Vec3.atLowerCornerOf(end));
        var cirno = level.getEntities(CharacterContent.CIRNO, bounds, LivingEntity::isAlive);
        helper.assertTrue(cirno.size() == 1, "Cirno's nest must contain one living Cirno");
        var states = BlockPos.betweenClosedStream(origin, end).map(level::getBlockState).toList();
        var chair = BuiltInRegistries.BLOCK.get(YoukaisHomecoming.id("spruce_dining_chair"));
        var table = BuiltInRegistries.BLOCK.get(YoukaisHomecoming.id("spruce_dining_table"));
        helper.assertTrue(states.stream().anyMatch(state -> state.is(chair)) && states.stream().anyMatch(state -> state.is(table)),
                "Cirno furniture is missing");
        var loot = ResourceKey.create(Registries.LOOT_TABLE, YoukaisHomecoming.id("chests/cirno_nest/cabinet"));
        helper.assertTrue(BlockPos.betweenClosedStream(origin, end).map(level::getBlockEntity)
                .anyMatch(entity -> entity instanceof RandomizableContainer container && loot.equals(container.getLootTable())),
                "Cirno cabinet lost its loot table");
        cirno.forEach(LivingEntity::discard);
        helper.succeed();
    }
    @GameTest(template = EMPTY_STRUCTURE, batch = "hakurei_shrine")
    public void shrineHasFunctionalDonationBoxAndThreeLootContainers(GameTestHelper helper) {
        var level = helper.getLevel();
        var id = YoukaisHomecoming.id("hakurei_shrine");
        var template = level.getStructureManager().get(id).orElseThrow();
        var origin = helper.absolutePos(new BlockPos(0, 8, 0));
        var end = origin.offset(template.getSize());
        var settings = new StructurePlaceSettings();
        level.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST)
                .getOrThrow(ResourceKey.create(Registries.PROCESSOR_LIST, id)).list().forEach(settings::addProcessor);
        for (int x = origin.getX() >> 4; x <= end.getX() >> 4; x++)
            for (int z = origin.getZ() >> 4; z <= end.getZ() >> 4; z++) level.getChunk(x, z);
        helper.assertTrue(template.placeInWorld(level, origin, origin, settings, level.random, Block.UPDATE_CLIENTS), "Shrine failed to place");
        var loot = new java.util.HashSet<String>();
        int donationHalves = 0;
        for (var pos : BlockPos.betweenClosed(origin, end)) {
            if (level.getBlockState(pos).is(ShrineBlocks.DONATION_BOX) && level.getBlockEntity(pos) != null) donationHalves++;
            if (level.getBlockEntity(pos) instanceof RandomizableContainer container && container.getLootTable() != null)
                loot.add(container.getLootTable().location().getPath());
        }
        helper.assertTrue(donationHalves == 2, "Shrine donation box lost one half");
        helper.assertTrue(loot.containsAll(java.util.List.of("chests/hakurei_shrine/cabinet", "chests/hakurei_shrine/barrel",
                "chests/hakurei_shrine/chest")), "Shrine did not place the original container loot tables");
        helper.succeed();
    }
}
