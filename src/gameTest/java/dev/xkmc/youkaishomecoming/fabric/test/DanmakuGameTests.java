package dev.xkmc.youkaishomecoming.fabric.test;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import dev.xkmc.youkaishomecoming.fabric.CustomSpellSettings;
import dev.xkmc.youkaishomecoming.fabric.DanmakuBattle;
import dev.xkmc.youkaishomecoming.fabric.DanmakuBullet;
import dev.xkmc.youkaishomecoming.fabric.DanmakuGraze;
import dev.xkmc.youkaishomecoming.fabric.HomecomingConfig;
import net.minecraft.world.effect.MobEffectInstance;
import dev.xkmc.youkaishomecoming.fabric.DanmakuLaser;
import dev.xkmc.youkaishomecoming.fabric.DanmakuShape;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;

public final class DanmakuGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void directHitBypassesArmor(GameTestHelper helper) {
        var owner = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 2, 1.5));
        var target = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, 2, 1.5));
        target.setItemSlot(EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE.getDefaultInstance());
        owner.setNoGravity(true);
        target.setNoGravity(true);
        float health = target.getHealth();

        shoot(helper, owner, 20);
        helper.succeedWhen(() -> {
            helper.assertTrue(target.getHealth() == health - 8, "Expected eight damage despite armor");
            helper.assertTrue(owner.getHealth() == owner.getMaxHealth(), "Projectile hit its owner");
            var damage = target.getLastDamageSource();
            helper.assertTrue(damage != null && damage.is(DanmakuBullet.DAMAGE_TYPE) && damage.getEntity() == owner,
                    "Damage should be attributed to the projectile and its owner");
            helper.assertTrue(!damage.is(DamageTypeTags.BYPASSES_ENCHANTMENTS),
                    "Ordinary danmaku should respect protection enchantments");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "hairband_damage")
    public void reimuHairbandBypassesProtectionAndResistance(GameTestHelper helper) {
        var caster = helper.makeMockPlayer(GameType.SURVIVAL);
        var origin = helper.absoluteVec(new Vec3(0.5, 2.8, 1.5));
        caster.setPos(origin);
        var target = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, 2, 1.5));
        target.setNoGravity(true);
        var armor = Items.DIAMOND_CHESTPLATE.getDefaultInstance();
        var protection = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.PROTECTION);
        armor.enchant(protection, 4);
        target.setItemSlot(EquipmentSlot.CHEST, armor);
        target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
        float health = target.getHealth();
        shoot(helper, caster, 20);
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(Math.abs(target.getHealth() - (health - 8 * 0.60F * 0.84F)) < 0.01,
                    "Ordinary danmaku should be reduced by both Resistance II and Protection IV, got "
                            + (health - target.getHealth()) + " damage");
            caster.setItemSlot(EquipmentSlot.HEAD, YoukaisHomecoming.REIMU_HAIRBAND.getDefaultInstance());
            target.setHealth(health);
            shoot(helper, caster, 20);
        });
        helper.runAfterDelay(12, () -> {
            var source = target.getLastDamageSource();
            helper.assertTrue(target.getHealth() == health - 8 && source != null
                            && source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS) && source.is(DamageTypeTags.BYPASSES_RESISTANCE),
                    "The equipped hairband should bypass both protections even on consecutive hits");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "danmaku_hit_interval")
    public void simultaneousBulletsShareTheHitInterval(GameTestHelper helper) {
        var owner = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 2, 1.5));
        var target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(3.5, 2, 1.5));
        owner.setNoGravity(true);
        target.setNoGravity(true);
        float health = target.getHealth();
        shoot(helper, owner, 20);
        shoot(helper, owner, 20);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(target.getHealth() == health - 8, "Overlapping danmaku should deal one hit");
        });
        helper.runAfterDelay(7, () -> shoot(helper, owner, 20));
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(target.getHealth() == health - 16, "Danmaku should deal damage again after five ticks");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "reimu_hairband_equipment")
    public void reimuHairbandGrantsAndRevokesFlight(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        player.setPos(helper.absoluteVec(new Vec3(1.5, 3, 1.5)));
        var hairband = YoukaisHomecoming.REIMU_HAIRBAND.getDefaultInstance();
        player.setItemSlot(EquipmentSlot.HEAD, hairband);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(player.getAbilities().mayfly, "The hairband should grant creative flight in Survival");
            player.getAbilities().flying = true;
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(!player.getAbilities().mayfly && !player.getAbilities().flying,
                    "Removing the hairband should revoke the flight it granted");
            player.getAbilities().mayfly = true;
            player.setItemSlot(EquipmentSlot.HEAD, hairband);
        });
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(player.getAbilities().mayfly, "Pre-existing flight should remain available");
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        });
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(player.getAbilities().mayfly, "Removing the hairband must preserve flight from another source");
            player.discard();
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void reimuHairbandUsesOriginalBattleBonuses(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(1.5, 3, 1.5)));
        player.addEffect(new MobEffectInstance(DanmakuGraze.YOUKAIFIED, 200));
        var opponent = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(2.5, 3, 1.5));
        var worn = YoukaisHomecoming.REIMU_HAIRBAND.getDefaultInstance();
        worn.hurtAndBreak(12, helper.getLevel(), null, item -> {});
        helper.assertTrue(worn.getDamageValue() == 1 && worn.getMaxDamage() == 660, "Expected the original durability cap");
        Vec3 near = player.position().add(-1, 0.7, 0.36);
        Vec3 past = near.add(2, 0, 0);
        helper.assertTrue(DanmakuGraze.isGraze(player, near, past, 0),
                "The bare player should graze a shot just outside the hitbox");
        player.setItemSlot(EquipmentSlot.HEAD, worn);
        helper.assertTrue(!DanmakuGraze.isGraze(player, near, past, 0),
                "The original negative hitbox modifier widens the hitbox");
        DanmakuBattle.enter(player, opponent);
        var resources = DanmakuBattle.resources(player);
        helper.assertTrue(resources.bombs() == 3 && resources.lives() == 3,
                "The hairband should add one starting bomb and life");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cardAndDaggerFollowHairbandColorRules(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(1.5, 3, 1.5)));
        player.setItemSlot(EquipmentSlot.HEAD, YoukaisHomecoming.REIMU_HAIRBAND.getDefaultInstance());
        for (DanmakuShape shape : java.util.List.of(DanmakuShape.CARD, DanmakuShape.DAGGER)) {
            for (DyeColor color : java.util.List.of(DyeColor.RED, DyeColor.BLUE)) {
                var item = BuiltInRegistries.ITEM.get(shape.itemId(color));
                var stack = new ItemStack(item, 8);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                helper.assertTrue(item.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                        "Expected the new projectile item to launch: " + shape.itemId(color));
                helper.assertTrue(stack.getCount() == (color == DyeColor.RED ? 8 : 7),
                        "The hairband should waive only red ammunition");
                helper.assertTrue(level.getEntitiesOfClass(DanmakuBullet.class, player.getBoundingBox().inflate(5),
                        bullet -> bullet.getOwner() == player && bullet.shape() == shape && bullet.color() == color).size() == 1,
                        "Wrong projectile shape or color");
            }
        }
        finishCast(helper, player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void solidBlocksStopDanmaku(GameTestHelper helper) {
        var owner = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 2, 1.5));
        var target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(5.5, 2, 1.5));
        owner.setNoGravity(true);
        target.setNoGravity(true);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 3, 1), Blocks.STONE);
        shoot(helper, owner, 20);

        helper.runAfterDelay(8, () -> {
            helper.assertTrue(target.getHealth() == target.getMaxHealth(), "Projectile passed through the wall");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void bulletsExpire(GameTestHelper helper) {
        var owner = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 2, 1.5));
        owner.setNoGravity(true);
        shoot(helper, owner, 2);
        helper.runAfterDelay(4, () -> {
            var remaining = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class,
                    owner.getBoundingBox().inflate(5), bullet -> bullet.getOwner() == owner);
            helper.assertTrue(remaining.isEmpty(), "Expired projectile still exists");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "reimu_opening_ring")
    public void spellRequiresAndConsumesDanmaku(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int y = 2; y <= 4; y++) {
                helper.setBlock(new BlockPos(x, y, 1), Blocks.AIR);
            }
        }
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var target = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, 3, 1.5));
        target.setNoGravity(true);
        Vec3 from = helper.absoluteVec(new Vec3(0.5, 2, 1.5));
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.75, 0).subtract(from.add(0, player.getEyeHeight(), 0));
        player.moveTo(from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(-aim.x, aim.z)),
                (float) Math.toDegrees(Math.atan2(-aim.y, aim.horizontalDistance())));
        player.setYHeadRot(player.getYRot());
        player.yHeadRotO = player.getYHeadRot();
        player.setOldPosAndRot();
        var hit = ProjectileUtil.getHitResultOnViewVector(
                player, entity -> entity == target, 64);
        helper.assertTrue(hit instanceof EntityHitResult,
                "Configured line of sight should hit test target: " + hit.getType());
        var spell = BuiltInRegistries.ITEM.get(YoukaisHomecoming.id("spell_reimu"));
        player.setItemInHand(InteractionHand.MAIN_HAND, spell.getDefaultInstance());

        helper.assertTrue(!spell.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "Survival cast should require ammo");
        player.getInventory().setItem(1, YoukaisHomecoming.redCircle().getDefaultInstance());
        helper.assertTrue(spell.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "Survival cast should succeed with ammo and a target");
        helper.assertTrue(player.getInventory().getItem(1).isEmpty(), "Spell did not consume one shot");

        // Turn away after casting; neither yaw nor pitch should rotate the opening ring.
        player.setYRot(player.getYRot() + 90);
        player.setXRot(70);
        double castHeight = player.getY() + player.getBbHeight() * 0.5;
        helper.runAfterDelay(10, () -> {
            var ring = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class,
                    player.getBoundingBox().inflate(10), bullet ->
                            bullet.getOwner() == player && bullet.color() == DyeColor.LIGHT_GRAY);
            helper.assertTrue(ring.size() == 20, "First stage should spawn a ring of twenty shots, found " + ring.size());
            helper.assertTrue(ring.stream().anyMatch(bullet ->
                            bullet.position().subtract(player.position()).horizontalDistance() > 3),
                    "The opening ring did not spread out from the caster");
            for (var bullet : ring) {
                helper.assertTrue(Math.abs(bullet.getY() - castHeight) < 0.0001
                                && Math.abs(bullet.getDeltaMovement().y) < 0.0001,
                        "The opening ring must stay horizontal while aiming up");
            }
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void largeDanmakuPiercesMultipleTargets(GameTestHelper helper) {
        var owner = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 2, 1.5));
        var first = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(2, 2, 1.5));
        var second = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, 2, 1.5));
        owner.setNoGravity(true);
        first.setNoGravity(true);
        second.setNoGravity(true);

        shoot(helper, owner, 20, DanmakuShape.MENTOS, false, true);
        helper.succeedWhen(() -> {
            helper.assertTrue(first.getHealth() == first.getMaxHealth() - 8, "First target should take one hit");
            helper.assertTrue(second.getHealth() == second.getMaxHealth() - 8, "Piercing shot should reach the second target");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void spellDanmakuCanPassWalls(GameTestHelper helper) {
        var owner = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 2, 1.5));
        var target = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, 2, 1.5));
        owner.setNoGravity(true);
        target.setNoGravity(true);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.STONE);

        shoot(helper, owner, 20, DanmakuShape.CIRCLE, true, true);
        helper.succeedWhen(() -> helper.assertTrue(target.getHealth() == target.getMaxHealth() - 8,
                "Spell projectile should reach the target behind a wall"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void deceleratingTrajectoryStaysMonotonic(GameTestHelper helper) {
        var owner = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 2, 1.5));
        owner.setNoGravity(true);
        Vec3 start = helper.absoluteVec(new Vec3(0.5, 3, 1.5));
        Vec3 axis = helper.absoluteVec(new Vec3(1.5, 3, 1.5)).subtract(start);
        int lifetime = 8;
        helper.assertTrue(DanmakuBullet.shoot(helper.getLevel(), owner, start, axis, axis.scale(-1.0 / lifetime),
                lifetime, 8, DanmakuShape.STAR, DyeColor.PURPLE, true, true), "Could not spawn decelerating shot");
        var bullets = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class, owner.getBoundingBox().inflate(8),
                bullet -> bullet.getOwner() == owner);
        helper.assertTrue(bullets.size() == 1, "Expected one test bullet");
        var bullet = bullets.getFirst();

        helper.runAfterDelay(lifetime + 2, () -> {
            helper.assertTrue(bullet.isRemoved(), "Bullet should despawn before the velocity reverses");
            double distance = bullet.position().subtract(start).dot(axis);
            helper.assertTrue(Math.abs(distance - 4) < 0.0001, "Bullet did not stop at its calculated endpoint");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void beamDamagesOnlyAfterCharging(GameTestHelper helper) {
        var owner = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 2, 1.5));
        var target = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(3.5, 2, 1.5));
        owner.setNoGravity(true);
        target.setNoGravity(true);
        Vec3 start = helper.absoluteVec(new Vec3(0.5, 2.8, 1.5));
        Vec3 direction = helper.absoluteVec(new Vec3(1.5, 2.8, 1.5)).subtract(start);
        helper.assertTrue(DanmakuLaser.shoot(helper.getLevel(), owner, start, direction, false, DyeColor.RED),
                "Could not spawn beam");

        helper.runAfterDelay(30, () -> helper.assertTrue(target.getHealth() == target.getMaxHealth(),
                "Beam should not damage while charging"));
        helper.runAfterDelay(46, () -> {
            helper.assertTrue(target.getHealth() < target.getMaxHealth(), "Charged beam did not damage its target");
            helper.getLevel().getEntitiesOfClass(DanmakuLaser.class, owner.getBoundingBox().inflate(8),
                    laser -> laser.getOwner() == owner).forEach(DanmakuLaser::discard);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void laserCollisionSegmentsClipAtWalls(GameTestHelper helper) {
        var owner = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 2, 1.5));
        owner.setNoGravity(true);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.STONE);
        Vec3 start = helper.absoluteVec(new Vec3(0.5, 2.8, 1.5));
        Vec3 direction = helper.absoluteVec(new Vec3(1.5, 2.8, 1.5)).subtract(start);
        helper.assertTrue(DanmakuLaser.shoot(helper.getLevel(), owner, start, direction, false, DyeColor.RED),
                "Could not spawn beam");
        helper.assertTrue(DanmakuLaser.shoot(helper.getLevel(), owner, start, direction, true, DyeColor.BLUE),
                "Could not spawn pencil laser");

        helper.runAfterDelay(3, () -> {
            var lasers = helper.getLevel().getEntitiesOfClass(DanmakuLaser.class, owner.getBoundingBox().inflate(8),
                    laser -> laser.getOwner() == owner);
            helper.assertTrue(lasers.size() == 2 && lasers.stream().allMatch(laser ->
                            laser.endpoint(0).subtract(start).dot(direction) < 2),
                    "Both projected segments should be clipped to the wall");
        });
        helper.runAfterDelay(46, () -> {
            var lasers = helper.getLevel().getEntitiesOfClass(DanmakuLaser.class, owner.getBoundingBox().inflate(8),
                    laser -> laser.getOwner() == owner && !laser.pencil());
            helper.assertTrue(lasers.size() == 1 && lasers.getFirst().endpoint(0).distanceTo(start) < 2,
                    "Stationary beam extended through wall");
            lasers.getFirst().discard();
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "pencil_trajectory")
    public void pencilExtendsThenTravelsAtFullSpeed(GameTestHelper helper) {
        var owner = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 2, 1.5));
        owner.setNoGravity(true);
        Vec3 start = helper.absoluteVec(new Vec3(0.5, 4, 1.5));
        Vec3 direction = helper.absoluteVec(new Vec3(1.5, 4, 1.5)).subtract(start);
        helper.assertTrue(DanmakuLaser.shoot(helper.getLevel(), owner, start, direction, true, DyeColor.BLUE),
                "Could not spawn pencil laser");
        var shot = helper.getLevel().getEntitiesOfClass(DanmakuLaser.class, owner.getBoundingBox().inflate(8),
                laser -> laser.getOwner() == owner).getFirst();
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(shot.renderLength(0) > 0.5 && shot.renderLength(0) < 4.56,
                    "Pencil should extend visually during setup");
            helper.assertTrue(shot.opening(0) == 1, "The pencil should extend in length without expanding its width");
        });
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(Math.abs(shot.renderLength(0) - 8.0 / 1.75) < 1.0E-5,
                    "Pencil reached the wrong shaft length");
            double distance = shot.position().subtract(start).dot(direction);
            helper.assertTrue(Math.abs(distance - 9) < 0.01, "Wrong displacement after setup, got " + distance);
            shot.discard();
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "laser_single_active_tick")
    public void masterSparkBeamCanDealItsSingleDamageTick(GameTestHelper helper) {
        var caster = castWithoutTarget(helper, "spell_marisa");
        var target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(1.5, 3, 5.5));
        target.setNoGravity(true);
        float health = target.getHealth();
        helper.runAfterDelay(18, () -> helper.assertTrue(target.getHealth() == health,
                "Master Spark should not deal beam damage while charging"));
        helper.runAfterDelay(24, () -> {
            helper.assertTrue(target.getHealth() < health, "Master Spark should deal damage after its charge");
            finishCast(helper, caster);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "sanaeDrawsThreeColoredWaves")
    public void sanaeDrawsThreeColoredWaves(GameTestHelper helper) {
        var player = castWithoutTarget(helper, "spell_sanae");
        helper.runAfterDelay(25, () -> {
            var sparks = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class,
                    player.getBoundingBox().inflate(20), bullet ->
                            bullet.getOwner() == player && bullet.shape() == DanmakuShape.SPARK);
            for (DyeColor color : new DyeColor[]{DyeColor.LIME, DyeColor.RED, DyeColor.BLUE}) {
                helper.assertTrue(sparks.stream().anyMatch(bullet -> bullet.color() == color),
                        "Missing Sanae star in " + color);
            }
            helper.assertTrue(sparks.stream().anyMatch(bullet -> bullet.getDeltaMovement().lengthSqr() < 1.0E-8),
                    "The star should form before launching");
            double starY = player.getY() + player.getBbHeight() * 0.5 - 0.3;
            helper.assertTrue(sparks.stream().allMatch(bullet -> Math.abs(bullet.getY() - starY) < 1.0E-5),
                    "A level cast should draw Sanae's stars on a horizontal plane");
            finishCast(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "koishiSweepsWithAlternatingBeams")
    public void koishiSweepsWithAlternatingBeams(GameTestHelper helper) {
        var player = castWithoutTarget(helper, "spell_koishi");
        helper.runAfterDelay(2, () -> {
            var beams = helper.getLevel().getEntitiesOfClass(DanmakuLaser.class,
                    player.getBoundingBox().inflate(4), laser -> laser.getOwner() == player);
            helper.assertTrue(beams.size() >= 8, "Expected a ring of eight lasers per tick");
            for (DyeColor color : new DyeColor[]{DyeColor.RED, DyeColor.BLUE}) {
                helper.assertTrue(beams.stream().filter(laser -> laser.color() == color).count() >= 4,
                        "Missing half of the alternating lasers");
            }
            finishCast(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "masterSparkChargesThenFiresStars")
    public void masterSparkChargesThenFiresStars(GameTestHelper helper) {
        var player = castWithoutTarget(helper, "spell_marisa");
        helper.runAfterDelay(8, () -> {
            var beams = helper.getLevel().getEntitiesOfClass(DanmakuLaser.class,
                    player.getBoundingBox().inflate(5), laser -> laser.getOwner() == player);
            helper.assertTrue(beams.size() == 1 && beams.getFirst().color() == DyeColor.YELLOW,
                    "Master Spark should begin with one yellow charging beam");
        });
        helper.runAfterDelay(28, () -> {
            var bullets = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class,
                    player.getBoundingBox().inflate(35), bullet -> bullet.getOwner() == player);
            helper.assertTrue(bullets.stream().anyMatch(bullet ->
                            bullet.shape() == DanmakuShape.STAR && bullet.color() == DyeColor.WHITE),
                    "Master Spark should fire white stars after charging");
            helper.assertTrue(bullets.stream().anyMatch(bullet ->
                            bullet.shape() == DanmakuShape.SPARK && bullet.color() == DyeColor.YELLOW),
                    "Master Spark should fire yellow sparks after charging");
            finishCast(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "scarletMeisterFiresThreeBulletSizes")
    public void scarletMeisterFiresThreeBulletSizes(GameTestHelper helper) {
        var player = castWithoutTarget(helper, "spell_remilia");
        helper.runAfterDelay(2, () -> {
            var bullets = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class,
                    player.getBoundingBox().inflate(12), bullet -> bullet.getOwner() == player);
            for (DanmakuShape shape : new DanmakuShape[]{DanmakuShape.BUBBLE, DanmakuShape.MENTOS, DanmakuShape.BALL}) {
                helper.assertTrue(bullets.stream().filter(bullet ->
                                bullet.shape() == shape && bullet.color() == DyeColor.RED).count() >= 15,
                        "Missing Scarlet Meister layer " + shape);
            }
            finishCast(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "meshOfLightAndDarknessFiresBothColors")
    public void meshOfLightAndDarknessFiresBothColors(GameTestHelper helper) {
        var player = castWithoutTarget(helper, "spell_yukari_laser");
        helper.runAfterDelay(24, () -> {
            var beams = helper.getLevel().getEntitiesOfClass(DanmakuLaser.class,
                    player.getBoundingBox().inflate(15), laser -> laser.getOwner() == player);
            helper.assertTrue(beams.stream().anyMatch(laser -> laser.color() == DyeColor.RED)
                            && beams.stream().anyMatch(laser -> laser.color() == DyeColor.BLUE),
                    "Yukari mesh must generate both sides");
            var bullets = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class,
                    player.getBoundingBox().inflate(15), bullet -> bullet.getOwner() == player);
            helper.assertTrue(bullets.stream().anyMatch(bullet -> bullet.shape() == DanmakuShape.BUBBLE)
                            && bullets.stream().anyMatch(bullet -> bullet.shape() == DanmakuShape.MENTOS),
                    "Red mesh barrage was not created at the first checkpoint");
            finishCast(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "mystiaStartsWithStaggeredShots")
    public void mystiaStartsWithStaggeredShots(GameTestHelper helper) {
        var player = castWithoutTarget(helper, "spell_mystia");
        helper.runAfterDelay(8, () -> {
            var bullets = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class,
                    player.getBoundingBox().inflate(15), bullet -> bullet.getOwner() == player);
            helper.assertTrue(bullets.stream().allMatch(bullet ->
                            bullet.shape() == DanmakuShape.MENTOS && bullet.color() == DyeColor.LIME),
                    "Mystia should use lime mentos bullets");
            helper.assertTrue(bullets.stream().anyMatch(bullet -> bullet.getDeltaMovement().lengthSqr() < 1.0E-8)
                            && bullets.stream().anyMatch(bullet -> bullet.getDeltaMovement().lengthSqr() > 0.5),
                    "Mystia should stagger stationary and moving bullets");
            finishCast(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "yukariLaunchesTwoButterflySets")
    public void yukariLaunchesTwoButterflySets(GameTestHelper helper) {
        var player = castWithoutTarget(helper, "spell_yukari_butterfly");
        helper.runAfterDelay(3, () -> {
            var bullets = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class,
                    player.getBoundingBox().inflate(8), bullet ->
                            bullet.getOwner() == player && bullet.shape() == DanmakuShape.BUTTERFLY);
            helper.assertTrue(bullets.stream().filter(bullet -> bullet.color() == DyeColor.CYAN).count() == 100,
                    "Yukari should launch one hundred cyan butterflies");
            helper.assertTrue(bullets.stream().filter(bullet -> bullet.color() == DyeColor.MAGENTA).count() == 100,
                    "Yukari should launch one hundred magenta butterflies");
            finishCast(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "clownpieceTrailsBecomeLasers")
    public void clownpieceTrailsBecomeLasers(GameTestHelper helper) {
        var player = castWithoutTarget(helper, "spell_clownpiece");
        helper.runAfterDelay(15, () -> {
            var beams = helper.getLevel().getEntitiesOfClass(DanmakuLaser.class,
                    player.getBoundingBox().inflate(18), laser -> laser.getOwner() == player);
            helper.assertTrue(beams.stream().anyMatch(laser -> laser.color() == DyeColor.BLUE),
                    "Clownpiece's blue trail should become a laser");
            var bullets = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class,
                    player.getBoundingBox().inflate(20), bullet -> bullet.getOwner() == player);
            helper.assertTrue(bullets.stream().anyMatch(bullet ->
                            bullet.shape() == DanmakuShape.STAR && bullet.color() == DyeColor.RED),
                    "Clownpiece should fire the red star fan");
            finishCast(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "customRingUsesSavedColorAndShape")
    public void customRingUsesSavedColorAndShape(GameTestHelper helper) {
        var player = testPlayer(helper);
        var spell = BuiltInRegistries.ITEM.get(YoukaisHomecoming.id("custom_spell_ring"));
        var stack = spell.getDefaultInstance();
        var settings = new CustomSpellSettings(DanmakuShape.STAR, DyeColor.PURPLE, 4, 2, 3, 90, 30, 0, 0.8, 20);
        var tag = CustomSpellSettings.CODEC.encodeStart(JsonOps.INSTANCE, settings).getOrThrow();
        var saved = CustomSpellSettings.CODEC.parse(JsonOps.INSTANCE, tag).getOrThrow();
        helper.assertTrue(saved.equals(settings), "Custom spell configuration failed to round-trip");
        stack.set(YoukaisHomecoming.SPELL_SETTINGS, saved);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.assertTrue(spell.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "Custom ring should cast with the stored settings");
        helper.runAfterDelay(5, () -> {
            var bullets = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class,
                    player.getBoundingBox().inflate(10), bullet -> bullet.getOwner() == player);
            helper.assertTrue(bullets.size() == 8 && bullets.stream().allMatch(bullet ->
                            bullet.shape() == DanmakuShape.STAR && bullet.color() == DyeColor.PURPLE),
                    "The ring did not use the saved wave, shape and color settings");
            finishCast(helper, player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void customSpellLimitsAreIndependentOfSavedSettings(GameTestHelper helper) {
        var settings = new CustomSpellSettings(DanmakuShape.CIRCLE, DyeColor.RED, 4, 10, 10, 90, 30, 0, 1, 20);
        var encoded = CustomSpellSettings.CODEC.encodeStart(JsonOps.INSTANCE, settings).getOrThrow();
        var loaded = CustomSpellSettings.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        var defaultRules = new HomecomingConfig.CustomSpellRules(60, 32, 8);
        var configuredRules = new HomecomingConfig.CustomSpellRules(100, 20, 5);
        helper.assertTrue(loaded.equals(settings) && !defaultRules.permits(loaded) && configuredRules.permits(loaded),
                "Changing servers must not delete stored settings that exceed the local cap");
        helper.assertTrue(configuredRules.cost(loaded, false) == 3 && configuredRules.cost(loaded, true) == 9,
                "Both spell types must respect their configured bullets-per-item ratios");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "customHomingTurnsTowardItsTarget")
    public void customHomingTurnsTowardItsTarget(GameTestHelper helper) {
        var player = testPlayer(helper);
        var target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(1.5, 3, 3.5));
        target.setNoGravity(true);
        var spell = BuiltInRegistries.ITEM.get(YoukaisHomecoming.id("custom_spell_homing"));
        var stack = spell.getDefaultInstance();
        stack.set(YoukaisHomecoming.SPELL_SETTINGS,
                new CustomSpellSettings(DanmakuShape.CIRCLE, DyeColor.GREEN, 1, 1, 0, 90, 20, 0, 0.5, 6));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.assertTrue(spell.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "Homing spell should lock on to a target in front of the player");
        target.setPos(target.position().add(3, 0, 0));
        helper.runAfterDelay(12, () -> {
            var bullets = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class,
                    player.getBoundingBox().inflate(14), bullet -> bullet.getOwner() == player);
            helper.assertTrue(bullets.stream().anyMatch(bullet -> bullet.color() == DyeColor.GREEN
                            && bullet.getDeltaMovement().lengthSqr() > 0.01
                            && bullet.getDeltaMovement().dot(target.position().add(0, target.getBbHeight() / 2, 0)
                                    .subtract(bullet.position())) > 0),
                    "Homing spell should launch its second stage toward the target");
            finishCast(helper, player);
            helper.succeed();
        });
    }

    private static void finishCast(GameTestHelper helper, Player player) {
        var search = player.getBoundingBox().inflate(190);
        helper.getLevel().getEntitiesOfClass(DanmakuBullet.class, search,
                projectile -> projectile.getOwner() == player).forEach(DanmakuBullet::discard);
        helper.getLevel().getEntitiesOfClass(DanmakuLaser.class, search,
                projectile -> projectile.getOwner() == player).forEach(DanmakuLaser::discard);
        player.discard();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "spell_target_retention")
    public void aimingSlightlyAsideRetainsTheSpellTarget(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setPos(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
        var target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(1.5, 2, 12.5));
        target.setNoGravity(true);
        var look = target.position().add(0, target.getBbHeight() * 0.5, 0);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, look);
        var card = BuiltInRegistries.ITEM.get(YoukaisHomecoming.id("spell_reimu"));
        player.setItemInHand(InteractionHand.MAIN_HAND, card.getDefaultInstance());
        helper.assertTrue(YoukaisHomecoming.highlightedSpellTarget(player) == target, "Spell should acquire the aimed target");
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, look.add(2.2, 0, 0));
        helper.assertTrue(YoukaisHomecoming.highlightedSpellTarget(player) == target, "A small aim change should retain the lock");
        helper.runAfterDelay(11, () -> {
            helper.assertTrue(YoukaisHomecoming.highlightedSpellTarget(player) == null, "Unrefreshed lock should expire after 10 ticks");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "spellcard_loot")
    public void characterLootTablesRequireAPlayersDanmaku(GameTestHelper helper) {
        var expected = Map.of("hakurei_reimu", "spell_reimu", "kirisame_marisa", "spell_marisa",
                "kochiya_sanae", "spell_sanae", "mystia_lorelei", "spell_mystia",
                "komeiji_koishi", "spell_koishi", "remilia_scarlet", "spell_remilia",
                "yukari_yakumo", "spell_yukari_");
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var target = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(1.5, 2, 1.5));
        var projectile = new DanmakuBullet(YoukaisHomecoming.BULLET, level);
        var damage = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DanmakuBullet.DAMAGE_TYPE), projectile, player);
        var registry = level.getServer().reloadableRegistries();
        for (var entry : expected.entrySet()) {
            var loot = registry.getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    YoukaisHomecoming.id("entities/" + entry.getKey())));
            var byPlayer = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, target)
                    .withParameter(LootContextParams.ORIGIN, target.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, damage)
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                    .create(LootContextParamSets.ENTITY);
            var items = loot.getRandomItems(byPlayer);
            helper.assertTrue(items.size() == 1 && BuiltInRegistries.ITEM.getKey(items.getFirst().getItem())
                    .getPath().startsWith(entry.getValue()), "Incorrect spell drop for " + entry.getKey());
            var melee = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, target)
                    .withParameter(LootContextParams.ORIGIN, target.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(player))
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                    .create(LootContextParamSets.ENTITY);
            helper.assertTrue(loot.getRandomItems(melee).isEmpty(), "Melee should not drop a spell");
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void grazeRequiresTransformationAndRejectsDirectHits(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
        player.setPos(pos);
        Vec3 near = pos.add(-1, 0.7, 1.0);
        Vec3 past = near.add(2, 0, 0);
        helper.assertTrue(!DanmakuGraze.isGraze(player, near, past, 0.1),
                "An ordinary player must not gain graze power");
        player.addEffect(new MobEffectInstance(DanmakuGraze.YOUKAIFIED, 200));
        helper.assertTrue(DanmakuGraze.isGraze(player, near, past, 0.1),
                "A transformed player should graze a nearby shot");
        helper.assertTrue(!DanmakuGraze.isGraze(player, near.add(0, 0, -1), past.add(0, 0, -1), 0.1),
                "A direct hit must not count as a graze");
        helper.assertTrue(!DanmakuGraze.isGraze(player, near.add(0, 0, 3), past.add(0, 0, 3), 0.1),
                "A distant projectile must not count as a graze");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "graze_integration")
    public void movingBulletAwardsPowerOnlyOnceInItsWindow(GameTestHelper helper) {
        var owner = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 3, 0.5));
        owner.setNoGravity(true);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        player.addEffect(new MobEffectInstance(DanmakuGraze.YOUKAIFIED, 200));
        Vec3 position = helper.absoluteVec(new Vec3(1.5, 3, 1.5));
        player.setPos(position);
        float health = player.getHealth();
        Vec3 origin = position.add(-1, 0.6, 1.05);
        helper.assertTrue(DanmakuBullet.shoot(helper.getLevel(), owner, origin, new Vec3(0.12, 0, 0),
                Vec3.ZERO, 15, 4, DanmakuShape.CIRCLE, DyeColor.RED, true, false), "Could not spawn graze test bullet");
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(DanmakuGraze.power(player) == 1, "Expected one Power point, got "
                    + DanmakuGraze.power(player) + "; invulnerable=" + player.getAbilities().invulnerable
                    + ", players=" + helper.getLevel().players().size() + ", position=" + player.position());
            helper.assertTrue(player.getHealth() == health, "A graze must not deal damage");
            player.discard();
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "battle_resources", timeoutTicks = 100)
    public void battleUsesBombsBeforeLivesAndClearsOpponentShots(GameTestHelper helper) {
        var opponent = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 3, 0.5));
        var bystander = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 3, 2.5));
        opponent.setNoGravity(true);
        bystander.setNoGravity(true);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        player.addEffect(new MobEffectInstance(DanmakuGraze.YOUKAIFIED, 200));
        Vec3 position = helper.absoluteVec(new Vec3(1.5, 3, 1.5));
        player.setPos(position);
        float health = player.getHealth();

        DanmakuBattle.enter(player, opponent);
        var resources = DanmakuBattle.resources(player);
        helper.assertTrue(resources.bombs() == 2 && resources.lives() == 2 && DanmakuGraze.power(player) == 100,
                "The battle did not initialize resources");
        Vec3 away = position.add(-1, 4, 0);
        for (var owner : java.util.List.of(opponent, bystander)) {
            helper.assertTrue(DanmakuBullet.shoot(helper.getLevel(), owner, away, new Vec3(0.1, 0, 0),
                    Vec3.ZERO, 95, 4, DanmakuShape.CIRCLE, DyeColor.RED, true, false), "Could not spawn nearby projectile");
        }
        shootAtPlayer(helper, opponent, position);
        helper.runAfterDelay(5, () -> {
            var afterImpact = DanmakuBattle.resources(player);
            helper.assertTrue(afterImpact.bombs() == 1 && afterImpact.lives() == 2 && player.getHealth() == health,
                    "A bomb should absorb the first hit");
            var nearby = helper.getLevel().getEntitiesOfClass(DanmakuBullet.class, player.getBoundingBox().inflate(12));
            helper.assertTrue(nearby.stream().noneMatch(bullet -> bullet.getOwner() == opponent)
                            && nearby.stream().anyMatch(bullet -> bullet.getOwner() == bystander),
                    "The bomb should clear opponent shots and preserve unrelated shots");
            shootAtPlayer(helper, opponent, position);
        });
        helper.runAfterDelay(11, () -> helper.assertTrue(DanmakuBattle.resources(player).bombs() == 1,
                "A hit during protection should not consume another bomb"));
        helper.runAfterDelay(36, () -> shootAtPlayer(helper, opponent, position));
        helper.runAfterDelay(71, () -> shootAtPlayer(helper, opponent, position));
        helper.runAfterDelay(78, () -> {
            var afterMiss = DanmakuBattle.resources(player);
            helper.assertTrue(afterMiss.lives() == 1 && afterMiss.bombs() == 2 && DanmakuGraze.power(player) == 50
                            && player.getHealth() == health, "Losing a life should refill bombs and reduce Power, got "
                            + afterMiss + ", power=" + DanmakuGraze.power(player) + ", health=" + player.getHealth());
            player.discard();
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "danmaku_benchmark", timeoutTicks = 440)
    public void highDensityDanmaku(GameTestHelper helper) {
        if (!Boolean.getBoolean("youkaishomecoming.danmakuBenchmark")) {
            helper.succeed();
            return;
        }
        int count = 2000;
        var level = helper.getLevel();
        var owner = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(0.5, 3, 0.5));
        owner.setNoGravity(true);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        BlockPos origin = helper.absolutePos(new BlockPos(1, 3, 1));
        var originChunk = new ChunkPos(origin);
        boolean addedTicket = level.setChunkForced(originChunk.x, originChunk.z, true);
        player.setPos(originChunk.getMinBlockX() + 8.0, origin.getY(), originChunk.getMinBlockZ() + 8.0);
        player.addEffect(new MobEffectInstance(DanmakuGraze.YOUKAIFIED, 440));
        var area = player.getBoundingBox().inflate(40);
        var tickTimes = new long[1][];
        helper.runAfterDelay(130, () -> {
            tickTimes[0] = level.getServer().getTickTimesNanos().clone();
            for (int i = 0; i < count; i++) {
                double angle = i * 2 * Math.PI / count;
                Vec3 direction = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 start = player.position().add(direction.scale(1.6)).add(0, 1.4 + i % 5 * 0.22, 0);
                // Keep the entire 160-tick path strictly inside the forced chunk.
                helper.assertTrue(DanmakuBullet.shoot(level, owner, start, direction.scale(0.035),
                        Vec3.ZERO, 160, 4, DanmakuShape.CIRCLE, DyeColor.RED, true, true),
                        "Could not spawn load-test projectile");
            }
        });
        helper.runAfterDelay(275, () -> {
            int active = level.getEntitiesOfClass(DanmakuBullet.class, area, shot -> shot.getOwner() == owner).size();
            helper.assertTrue(active == count, "Expected " + count + " active projectiles, got " + active);
            var loaded = level.getServer().getTickTimesNanos().clone();
            LogUtils.getLogger().info("Danmaku benchmark ({} bullets): baseline {}, loaded {}",
                    count, timing(tickTimes[0]), timing(loaded));
        });
        helper.runAfterDelay(325, () -> {
            var remaining = level.getEntitiesOfClass(DanmakuBullet.class, area, shot -> shot.getOwner() == owner);
            if (addedTicket) level.setChunkForced(originChunk.x, originChunk.z, false);
            helper.assertTrue(remaining.isEmpty(), "Load-test projectiles should expire, remaining " + remaining.size()
                    + (remaining.isEmpty() ? "" : " with first age " + remaining.getFirst().tickCount
                    + ", gameTime " + level.getGameTime()));
            player.discard();
            helper.succeed();
        });
    }

    private static String timing(long[] samples) {
        Arrays.sort(samples);
        int p95 = (int) Math.ceil(samples.length * 0.95) - 1;
        return String.format(Locale.ROOT, "p50 %.2f ms / p95 %.2f ms",
                samples[samples.length / 2] / 1e6, samples[p95] / 1e6);
    }

    private static void shootAtPlayer(GameTestHelper helper, LivingEntity shooter, Vec3 position) {
        helper.assertTrue(DanmakuBullet.shoot(helper.getLevel(), shooter, position.add(-1, 0.7, 0),
                new Vec3(1, 0, 0), Vec3.ZERO, 6, 4, DanmakuShape.CIRCLE, DyeColor.RED, true, false),
                "Could not spawn a direct shot toward the player");
    }

    private static Player castWithoutTarget(GameTestHelper helper, String path) {
        var player = testPlayer(helper);
        var spell = BuiltInRegistries.ITEM.get(YoukaisHomecoming.id(path));
        player.setItemInHand(InteractionHand.MAIN_HAND, spell.getDefaultInstance());
        helper.assertTrue(spell.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "Creative cast should work without a target or ammo: " + path);
        return player;
    }

    private static Player testPlayer(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        Vec3 origin = helper.absoluteVec(new Vec3(1.5, 3, 1.5));
        player.moveTo(origin.x, origin.y, origin.z, 0, 0);
        return player;
    }

    private static void shoot(GameTestHelper helper, LivingEntity owner, int lifetime) {
        shoot(helper, owner, lifetime, DanmakuShape.CIRCLE, false, false);
    }

    private static void shoot(GameTestHelper helper, LivingEntity owner, int lifetime, DanmakuShape shape,
                              boolean passesWalls, boolean piercesEntities) {
        Vec3 start = helper.absoluteVec(new Vec3(0.5, 2.8, 1.5));
        Vec3 velocity = helper.absoluteVec(new Vec3(2, 2.8, 1.5)).subtract(start);
        helper.assertTrue(DanmakuBullet.shoot(helper.getLevel(), owner, start, velocity, Vec3.ZERO,
                lifetime, 8, shape, DyeColor.RED, passesWalls, piercesEntities), "Could not spawn projectile");
    }
}
