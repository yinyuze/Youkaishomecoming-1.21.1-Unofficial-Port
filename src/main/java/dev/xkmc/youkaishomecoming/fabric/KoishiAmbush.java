package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class KoishiAmbush {
    private static final PlayerActionTrigger RANG = PlayerActionTrigger.register("koishi_ring");
    private static final ResourceKey<DamageType> ATTACK = ResourceKey.create(Registries.DAMAGE_TYPE, id("koishi_attack"));
    private static final Holder<SoundEvent> RING = Registry.registerForHolder(BuiltInRegistries.SOUND_EVENT, id("koishi_ring"),
            SoundEvent.createVariableRangeEvent(id("koishi_ring")));
    private static final AttachmentType<State> STATE = AttachmentRegistry.<State>builder()
            .persistent(State.CODEC).buildAndRegister(id("koishi_ambush"));
    private static final State IDLE = new State(0, 0, 0, Optional.empty());

    private KoishiAmbush() {}

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(KoishiAmbush::tick));
    }

    private static boolean eligible(ServerPlayer player) {
        return player.level().dimension() == Level.NETHER && player.canBeSeenAsEnemy()
                && player.hasEffect(FleshFoods.YOUKAIFYING) && !player.hasEffect(DanmakuGraze.YOUKAIFIED)
                && !player.hasEffect(UnconsciousEffect.EFFECT);
    }

    private static void tick(ServerPlayer player) {
        if (inMaidenCombat(player)) KoishiHatItem.reveal(player);
        if (!HomecomingConfig.koishiAttackEnable()) return;
        var state = player.getAttachedOrElse(STATE, IDLE);
        if (state.remaining() == 0) {
            if (state.cooldown() > 0) {
                player.setAttached(STATE, new State(0, state.cooldown() - 1, state.blocks(), Optional.empty()));
            } else if (eligible(player) && player.getRandom().nextDouble() < HomecomingConfig.koishiAttackChance()) {
                player.setAttached(STATE, new State(360, 0, state.blocks(), Optional.empty()));
                award(player, "koishi_ring");
                RANG.award(player);
                player.connection.send(new ClientboundSoundPacket(RING, SoundSource.PLAYERS,
                        player.getX(), player.getY(), player.getZ(), 1, 1, player.getRandom().nextLong()));
            }
            return;
        }

        int remaining = state.remaining() - 1;
        var source = state.source();
        if (remaining == 60 && player.level().dimension() == Level.NETHER) {
            var eye = player.getEyePosition();
            source = Optional.of(player.level().clip(new ClipContext(eye, eye.subtract(player.getViewVector(1).scale(2)),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player)).getLocation());
        }
        if (remaining > 0) {
            if (source.isPresent() && player.level().dimension() == Level.NETHER)
                player.serverLevel().sendParticles(player, DustColorTransitionOptions.SCULK_TO_REDSTONE, true,
                        source.get().x, source.get().y, source.get().z, 1, 0.25, 0.25, 0.25, 0);
            player.setAttached(STATE, new State(remaining, 0, state.blocks(), source));
            return;
        }

        int cooldown = HomecomingConfig.koishiAttackCoolDown();
        player.setAttached(STATE, new State(0, cooldown, state.blocks(), source));
        if (source.isPresent() && eligible(player)) {
            float damage = HomecomingConfig.koishiAttackDamage();
            if (award(player, "koishi_first")) damage = Math.min(damage, player.getMaxHealth() - 1);
            var type = player.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ATTACK);
            if (player.hurt(new DamageSource(type, source.get()), damage)) {
                player.setAttached(STATE, new State(0, cooldown, 0, Optional.empty()));
                return;
            }
        }
        player.setAttached(STATE, new State(0, cooldown, player.getAttachedOrElse(STATE, IDLE).blocks(), Optional.empty()));
    }

    private static boolean inMaidenCombat(ServerPlayer player) {
        return player.getLastHurtMob() instanceof Mob attacked && ReimuResponse.isMaiden(attacked)
                || player.getLastHurtByMob() instanceof Mob attacker && ReimuResponse.isMaiden(attacker);
    }

    private static boolean award(ServerPlayer player, String key) {
        var advancement = player.server.getAdvancements().get(id(key));
        return advancement != null && player.getAdvancements().award(advancement, key);
    }

    public static void onShieldBlock(LivingEntity target, DamageSource source) {
        if (!source.is(ATTACK) || !(target instanceof ServerPlayer player)) return;
        var state = player.getAttachedOrElse(STATE, IDLE);
        player.getCooldowns().addCooldown(player.getUseItem().getItem(), 100);
        int blocks = state.blocks() + 1;
        if (blocks >= HomecomingConfig.koishiAttackBlockCount()) {
            player.spawnAtLocation(CharacterContent.KOISHI_HAT);
            blocks = 0;
        } else if (player.getY() > 127 && FabricLoader.getInstance().isModLoaded("touhou_little_maid") && state.source().isPresent()) {
            var koishi = CharacterContent.KOISHI.create(player.serverLevel());
            if (koishi != null) {
                koishi.setPos(state.source().get());
                koishi.setTarget(player);
                player.serverLevel().addFreshEntity(koishi);
            }
        }
        player.setAttached(STATE, new State(state.remaining(), state.cooldown(), blocks, state.source()));
    }

    private record State(int remaining, int cooldown, int blocks, Optional<Vec3> source) {
        private static final Codec<State> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("remaining").forGetter(State::remaining),
                Codec.INT.fieldOf("cooldown").forGetter(State::cooldown),
                Codec.INT.fieldOf("blocks").forGetter(State::blocks),
                Vec3.CODEC.optionalFieldOf("source").forGetter(State::source)
        ).apply(instance, State::new));
    }
}
