package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class YukariCombatSpell extends YoukaiBossSpell {
    private final List<Mirage> mirages = new ArrayList<>();
    private final List<CharacterSpellItem.Cast> beams = new ArrayList<>();
    private int cooldown;

    YukariCombatSpell(YoukaiBossEntity owner) { super(owner); }

    @Override void tick(ServerLevel level, LivingEntity target) {
        var position = center(target);
        ++age;
        mirages.removeIf(mirage -> {
            if (mirage.tick() > age) return false;
            hidden(level, mirage.position(), position);
            return true;
        });
        beams.removeIf(CharacterSpellItem.Cast::tick);
        if (cooldown > 0) cooldown--;
        var offset = position.subtract(center());
        double range = offset.length();
        if (range > 40 && age % 5 == 0) {
            double speed = target.getDeltaMovement().length();
            var destination = position.add(offset.normalize().scale(speed < 0.5 || speed > 1 ? 32 : -16));
            if (teleport(level, destination)) queueHidden(level, position);
            else cooldown = 5;
            return;
        }
        if (cooldown > 0) return;
        if (range < 20) {
            var orientation = DanmakuOrientation.of(offset.normalize());
            YukariButterflySpellItem.launch(level, owner, orientation, DyeColor.CYAN, 1);
            YukariButterflySpellItem.launch(level, owner, orientation, DyeColor.MAGENTA, -1);
            cooldown = 60;
        } else {
            beams.add(YukariLaserSpellItem.castFromMob(level, owner, target));
            cooldown = 120;
        }
    }

    @Override void hurt(ServerLevel level, LivingEntity attacker) {
        var random = owner.getRandom();
        var target = center(attacker);
        double distance = center().distanceTo(target);
        for (int attempt = 0; attempt < 16; attempt++) {
            var offset = new Vec3(random.nextGaussian(), Math.abs(random.nextGaussian()), random.nextGaussian())
                    .scale(Math.min(32, distance * (0.8 + random.nextDouble() * 0.4)));
            if (teleport(level, target.add(offset))) {
                queueHidden(level, target);
                return;
            }
        }
    }

    private void queueHidden(ServerLevel level, Vec3 target) {
        cooldown = 20;
        var origin = center();
        hidden(level, origin, target);
        var offset = origin.subtract(target);
        var orientation = DanmakuOrientation.of(offset.normalize());
        for (int copy = 1; copy < 7; copy++)
            mirages.add(new Mirage(age + 10 * copy, target.add(orientation.rotate(360.0 / 7 * copy, 0).scale(offset.length()))));
    }

    private void hidden(ServerLevel level, Vec3 position, Vec3 target) {
        var orientation = DanmakuOrientation.of(target.subtract(position).normalize());
        for (int arm = 0; arm < 6; arm++) {
            var direction = orientation.rotate(arm * 60, 0);
            beam(level, position, direction, DyeColor.MAGENTA, 80, 2, 8, 100, 10, false);
            shot(level, position, direction.scale(2), 40, DanmakuShape.BUBBLE, DyeColor.PURPLE);
        }
        for (int column = -3; column <= 3; column++) {
            for (int row = -2; row <= 2; row++) {
                var direction = orientation.rotate(10 * column, 10 * row);
                for (int shot = 0; shot < 3; shot++)
                    shot(level, position, direction.scale(1.4 + shot * 0.2), 40, DanmakuShape.BUTTERFLY, DyeColor.PURPLE);
            }
        }
    }

    @Override void reset() {
        super.reset();
        cooldown = 0;
        mirages.clear();
        beams.clear();
    }

    private record Mirage(int tick, Vec3 position) {}
}
