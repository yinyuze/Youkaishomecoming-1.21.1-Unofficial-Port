package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class CharacterReputation {
    static final int MAX = 300;
    private static final int MIN = -300;
    private static final Profile EMPTY = new Profile(0, List.of());
    private static final AttachmentType<Map<ResourceLocation, Profile>> REPUTATION =
            AttachmentRegistry.<Map<ResourceLocation, Profile>>builder()
                    .persistent(Codec.unboundedMap(ResourceLocation.CODEC, Profile.CODEC))
                    .copyOnDeath().buildAndRegister(id("legacy_reputation"));
    private static final AttachmentType<Long> LAST_DAY = AttachmentRegistry.<Long>builder()
            .persistent(Codec.LONG).copyOnDeath().buildAndRegister(id("legacy_reputation_day"));
    private static final AttachmentType<GameType> LAST_MODE = AttachmentRegistry.create(id("legacy_reputation_game_mode"));

    private CharacterReputation() {}

    public enum State {
        FRIEND(ChatFormatting.GREEN), STRANGER(ChatFormatting.WHITE), JERK(ChatFormatting.YELLOW), ENEMY(ChatFormatting.RED);

        private final ChatFormatting color;

        State(ChatFormatting color) { this.color = color; }

        boolean hostile() { return this == JERK || this == ENEMY; }
    }

    static void register() {
        UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            if (!player.isShiftKeyDown() || !player.getItemInHand(hand).isEmpty() || !isCharacter(target))
                return InteractionResult.PASS;
            if (!level.isClientSide) {
                var state = state(player, target.getType());
                Component text = HomecomingConfig.reputationEnabled()
                        ? Component.translatable("youkaishomecoming.info.entity_reputation", score(player, target.getType())).withStyle(state.color)
                        : Component.translatable("youkaishomecoming.info.entity_reputation_disabled").withStyle(ChatFormatting.GRAY);
                player.displayClientMessage(text, true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((target, source) -> {
            if (source.getEntity() instanceof Player player && isCharacter(target)) {
                lose(player, target.getType(), 200, MIN);
            }
            if (target instanceof ServerPlayer player) {
                if (isCharacter(source.getEntity())) gain(player, source.getEntity().getType(), 100, -50);
                clearHostility(player);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long day = Math.floorDiv(server.overworld().getDayTime(), 24000);
            for (var player : server.getPlayerList().getPlayers()) {
                GameType mode = player.gameMode.getGameModeForPlayer();
                if (mode != player.getAttached(LAST_MODE)) {
                    player.setAttached(LAST_MODE, mode);
                    if (mode == GameType.CREATIVE || mode == GameType.SPECTATOR) clearHostility(player);
                }
                if (HomecomingConfig.reputationEnabled()) updateDay(player, day);
            }
        });
    }

    public static void loadLegacy(ServerPlayer player, CompoundTag tag) {
        if (player.getAttached(REPUTATION) != null) return;
        var old = tag.getCompound("neoforge:attachments").getCompound("youkaishomecoming:character_data")
                .getCompound("characterData");
        if (old.isEmpty()) return;
        var values = new LinkedHashMap<ResourceLocation, Profile>();
        for (String key : old.getAllKeys()) {
            var id = ResourceLocation.tryParse(key);
            if (id == null || !id.getNamespace().equals(YoukaisHomecoming.MOD_ID)) continue;
            var profile = old.getCompound(key);
            if (!profile.contains("reputation", Tag.TAG_ANY_NUMERIC)) continue;
            var food = new ArrayList<ResourceLocation>();
            for (var entry : profile.getCompound("foodData").getList("history", Tag.TAG_STRING)) {
                var item = ResourceLocation.tryParse(entry.getAsString());
                if (item != null && BuiltInRegistries.ITEM.containsKey(item)) food.add(item);
                if (food.size() >= 10) break;
            }
            values.put(id, new Profile(Math.clamp(profile.getInt("reputation"), MIN, MAX), List.copyOf(food)));
        }
        if (!values.isEmpty()) player.setAttached(REPUTATION, Map.copyOf(values));
    }

    static void addPlayerTarget(Mob character, net.minecraft.world.entity.ai.goal.GoalSelector selector, boolean fairy) {
        selector.addGoal(3, new NearestAttackableTargetGoal<>(character, Player.class, 10, true, false,
                target -> target instanceof Player player && canInitiate(character, player, fairy)));
    }

    private static boolean canInitiate(Mob character, Player player, boolean fairy) {
        if (character instanceof YoukaiMerchant merchant && merchant.getTradingPlayer() != null) return false;
        return !player.isCreative() && !player.isSpectator() && hostileTo(character, player, fairy);
    }

    static boolean hostileTo(Mob character, Player player, boolean fairy) {
        return player.hasEffect(FleshFoods.YOUKAIFYING)
                || fairy && player.hasEffect(DanmakuGraze.YOUKAIFIED)
                || state(player, character.getType()).hostile();
    }

    public static boolean isCharacter(Entity entity) {
        return entity instanceof RumiaEntity || entity instanceof CirnoEntity || entity instanceof ReimuEntity
                || entity instanceof YoukaiBossEntity || entity instanceof FairyAndMystiaEntity;
    }

    public static int score(Player player, EntityType<?> character) { return profile(player, character).score(); }

    public static State state(Player player, EntityType<?> character) {
        if (!HomecomingConfig.reputationEnabled()) return State.STRANGER;
        int score = score(player, character);
        if (score >= 150) return State.FRIEND;
        if (score >= -50) return State.STRANGER;
        if (score >= -150) return State.JERK;
        return State.ENEMY;
    }

    private static Profile profile(Player player, EntityType<?> character) {
        var values = player.getAttached(REPUTATION);
        return values == null ? EMPTY : values.getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(character), EMPTY);
    }

    private static void write(Player player, EntityType<?> character, Profile profile) {
        var values = player.getAttached(REPUTATION);
        var changed = values == null ? new LinkedHashMap<ResourceLocation, Profile>() : new LinkedHashMap<>(values);
        changed.put(BuiltInRegistries.ENTITY_TYPE.getKey(character), profile);
        player.setAttached(REPUTATION, Map.copyOf(changed));
    }

    static void gain(Player player, EntityType<?> character, int amount, int max) {
        if (!HomecomingConfig.reputationEnabled()) return;
        var profile = profile(player, character);
        if (profile.score() < max) write(player, character, new Profile(Math.min(profile.score() + amount, max), profile.recent()));
    }

    private static void lose(Player player, EntityType<?> character, int amount, int min) {
        if (!HomecomingConfig.reputationEnabled()) return;
        var profile = profile(player, character);
        if (profile.score() > min) write(player, character, new Profile(Math.max(profile.score() - amount, min), profile.recent()));
    }

    public static void onHurt(Mob character, DamageSource source, float damage, boolean first) {
        if (!HomecomingConfig.reputationEnabled() || damage <= 0 || DanmakuDamage.isDanmaku(source)
                || !(source.getEntity() instanceof Player player)) return;
        int score = score(player, character.getType());
        if (first && damage <= 4) {
            if (score >= 100) lose(player, character.getType(), 1, 0);
            else if (score >= 0) lose(player, character.getType(), 5, -100);
            else lose(player, character.getType(), 10, -100);
        } else {
            if (first && score >= 100) lose(player, character.getType(), 5, 0);
            else if (score >= 0) lose(player, character.getType(), 10, -150);
            else lose(player, character.getType(), 20, -150);
        }
    }

    static void feed(Player player, EntityType<?> character, ItemStack stack, FoodProperties food) {
        if (!HomecomingConfig.reputationEnabled()) return;
        var item = BuiltInRegistries.ITEM.getKey(stack.getItem());
        var previous = profile(player, character);
        double penalty = 0, weight = 1;
        for (var last : previous.recent()) {
            if (last.equals(item)) penalty += weight;
            weight *= 0.9;
        }
        int amount = food.nutrition() == 0 ? 1 : 3 + food.nutrition() / 4;
        if (food.effects().stream().anyMatch(effect -> effect.effect().getEffect().value().isBeneficial())) amount += amount / 2;
        int gained = (int) Math.round(Math.min(10, amount) / (1 + penalty));
        var recent = new ArrayList<>(previous.recent());
        recent.addFirst(item);
        if (recent.size() > 10) recent.removeLast();
        write(player, character, new Profile(Math.min(MAX, previous.score() + gained), List.copyOf(recent)));
    }

    private static void updateDay(ServerPlayer player, long day) {
        var previous = player.getAttached(LAST_DAY);
        if (previous != null && previous == day) return;
        player.setAttached(LAST_DAY, day);
        if (previous == null || previous > day) return;
        var values = player.getAttached(REPUTATION);
        if (values == null) return;
        long elapsed = day - previous;
        var changed = new LinkedHashMap<>(values);
        changed.replaceAll((id, profile) -> {
            int score = profile.score();
            if (score > 150) score -= (int) Math.min(elapsed, score - 150);
            else if (score < -150) score += (int) Math.min(elapsed, -150 - score);
            return new Profile(score, profile.recent());
        });
        player.setAttached(REPUTATION, Map.copyOf(changed));
    }

    private static void clearHostility(ServerPlayer player) {
        if (HomecomingConfig.reputationEnabled()) {
            var values = player.getAttached(REPUTATION);
            if (values != null) {
                var changed = new LinkedHashMap<>(values);
                changed.replaceAll((id, profile) -> new Profile(Math.max(0, profile.score()), profile.recent()));
                player.setAttached(REPUTATION, Map.copyOf(changed));
            }
        }
        if (player.getServer() == null) return;
        for (var level : player.getServer().getAllLevels()) {
            for (var entity : level.getAllEntities()) {
                if (!(entity instanceof Mob mob) || !isCharacter(mob)) continue;
                if (mob.getTarget() == player) mob.setTarget(null);
                if (mob.getLastHurtByMob() == player) mob.setLastHurtByMob(null);
            }
        }
    }

    private record Profile(int score, List<ResourceLocation> recent) {
        private static final Codec<Profile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(MIN, MAX).fieldOf("score").forGetter(Profile::score),
                ResourceLocation.CODEC.listOf(0, 10).optionalFieldOf("recent_food", List.of()).forGetter(Profile::recent)
        ).apply(instance, Profile::new));
    }
}

