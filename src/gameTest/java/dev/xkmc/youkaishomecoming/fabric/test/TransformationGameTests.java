package dev.xkmc.youkaishomecoming.fabric.test;

import dev.xkmc.youkaishomecoming.fabric.DanmakuGraze;
import dev.xkmc.youkaishomecoming.fabric.FleshFoods;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public final class TransformationGameTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "transformation")
    public void youkaificationCompletesThroughFoodAndRestoresAttributesWhenItEnds(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        float health = player.getMaxHealth();
        double damage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        player.addEffect(new MobEffectInstance(FleshFoods.YOUKAIFYING, 5900));
        var food = BuiltInRegistries.ITEM.get(YoukaisHomecoming.id("flesh"));
        player.getFoodData().setFoodLevel(10);
        food.getDefaultInstance().finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(player.hasEffect(DanmakuGraze.YOUKAIFIED) && !player.hasEffect(FleshFoods.YOUKAIFYING)
                && DanmakuGraze.eligible(player), "Flesh at the threshold must complete transformation and enable grazing");
        helper.assertTrue(Math.abs(player.getMaxHealth() - (health + 20)) < 0.001
                && Math.abs(player.getAttributeValue(Attributes.ATTACK_DAMAGE) - damage * 1.5) < 0.001
                && Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed * 1.3) < 0.001,
                "Transformed attributes differ from the NeoForge defaults");
        int before = player.getEffect(DanmakuGraze.YOUKAIFIED).getDuration();
        food.getDefaultInstance().finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(player.getEffect(DanmakuGraze.YOUKAIFIED).getDuration() == before + 6000, "Flesh did not extend transformation");
        player.getFoodData().setFoodLevel(8);
        DanmakuGraze.YOUKAIFIED.value().applyEffectTick(player, 0);
        helper.assertTrue(player.hasEffect(MobEffects.CONFUSION), "Low hunger must cause nausea");
        player.getFoodData().setFoodLevel(5);
        DanmakuGraze.YOUKAIFIED.value().applyEffectTick(player, 0);
        helper.assertTrue(!player.hasEffect(DanmakuGraze.YOUKAIFIED) && player.getMaxHealth() == health
                && player.getAttributeValue(Attributes.ATTACK_DAMAGE) == damage
                && player.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "Ending transformation left attribute modifiers");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "transformation")
    public void fairyDoublesHealingAndSurvivesMilk(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        float health = player.getMaxHealth();
        double attack = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        player.addEffect(new MobEffectInstance(DanmakuGraze.FAIRY, 1200));
        helper.assertTrue(player.getMaxHealth() == health * 0.5
                && Math.abs(player.getAttributeValue(Attributes.ATTACK_DAMAGE) - attack * 0.5) < 0.001
                && Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed * 1.2) < 0.001,
                "Fairy attributes differ from NeoForge defaults");
        player.setHealth(3);
        player.heal(2);
        helper.assertTrue(player.getHealth() == 7, "Fairy healing must double at default settings");
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 1200));
        Items.MILK_BUCKET.getDefaultInstance().finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(player.hasEffect(DanmakuGraze.FAIRY) && !player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "Milk must preserve Fairy and clear ordinary effects");
        helper.assertTrue(!player.addEffect(new MobEffectInstance(FleshFoods.YOUKAIFYING, 1200)),
                "Fairy and pending youkaification must be mutually exclusive");
        helper.succeed();
    }
}
