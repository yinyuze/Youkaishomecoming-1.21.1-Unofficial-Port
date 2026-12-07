package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

sealed interface SpellTrajectory {
    Vec3 at(double age);
    CompoundTag save();

    static @Nullable SpellTrajectory load(CompoundTag data) {
        if (!data.contains("Type")) return null;
        Vec3 origin = vector(data, "Origin");
        Vec3 forward = vector(data, "Forward");
        return switch (data.getString("Type")) {
            case "mystia" -> new Mystia(origin, forward, data.getInt("Delay"), data.getInt("Travel"));
            case "sanae" -> new Sanae(origin, forward, data.getInt("Delay"));
            case "yukari" -> new Yukari(origin, forward, vector(data, "Side"), data.getDouble("Radius"),
                    data.getDouble("AngularSpeed"));
            case "custom_turn" -> new CustomTurn(origin, forward, data.getDouble("Speed"), data.getInt("Time"));
            case "linear" -> new Linear(origin, forward, vector(data, "Acceleration"));
            default -> null;
        };
    }

    record Sanae(Vec3 origin, Vec3 radial, int delay) implements SpellTrajectory {
        @Override
        public Vec3 at(double age) {
            double elapsed = Math.max(0, age - delay);
            return origin.add(radial.scale(0.15 * elapsed * elapsed));
        }

        @Override
        public CompoundTag save() {
            var tag = base("sanae", origin, radial);
            tag.putInt("Delay", delay);
            return tag;
        }
    }

    record Linear(Vec3 origin, Vec3 velocity, Vec3 acceleration) implements SpellTrajectory {
        @Override
        public Vec3 at(double age) {
            return origin.add(velocity.scale(age)).add(acceleration.scale(age * age * 0.5));
        }

        @Override
        public CompoundTag save() {
            var tag = base("linear", origin, velocity);
            if (!acceleration.equals(Vec3.ZERO)) vector(tag, "Acceleration", acceleration);
            return tag;
        }
    }

    static Vec3 vector(CompoundTag tag, String key) {
        var vector = tag.getCompound(key);
        return new Vec3(vector.getDouble("X"), vector.getDouble("Y"), vector.getDouble("Z"));
    }

    static void vector(CompoundTag tag, String key, Vec3 v) {
        var vector = new CompoundTag();
        vector.putDouble("X", v.x);
        vector.putDouble("Y", v.y);
        vector.putDouble("Z", v.z);
        tag.put(key, vector);
    }

    static CompoundTag base(String type, Vec3 origin, Vec3 forward) {
        var tag = new CompoundTag();
        tag.putString("Type", type);
        vector(tag, "Origin", origin);
        vector(tag, "Forward", forward);
        return tag;
    }

    record Mystia(Vec3 origin, Vec3 forward, int delay, int travel) implements SpellTrajectory {
        @Override
        public Vec3 at(double age) {
            double t = Math.clamp(age - delay, 0, travel);
            double distance = 1.6 * (t - t * t / (2 * travel));
            double second = Math.max(0, age - 31);
            return origin.add(forward.scale(distance + 0.08 * second * second));
        }

        @Override
        public CompoundTag save() {
            var tag = base("mystia", origin, forward);
            tag.putInt("Delay", delay);
            tag.putInt("Travel", travel);
            return tag;
        }
    }

    record Yukari(Vec3 origin, Vec3 forward, Vec3 side, double radius, double angularSpeed) implements SpellTrajectory {
        @Override
        public Vec3 at(double age) {
            if (age <= 40) {
                double t = age / 40;
                return origin.add(forward.scale(radius * (2 * t - t * t)));
            }
            if (age < 50) return origin.add(forward.scale(radius));
            double turn = Math.min(age - 50, 40);
            double angle = turn < 10 ? angularSpeed * turn * turn / 20 : angularSpeed * (turn - 5);
            Vec3 point = origin.add(forward.scale(radius * Math.cos(angle))).add(side.scale(radius * Math.sin(angle)));
            if (age <= 90) return point;
            Vec3 tangent = side.scale(Math.cos(angle)).subtract(forward.scale(Math.sin(angle)));
            return point.add(tangent.scale(radius * angularSpeed * (age - 90)));
        }

        @Override
        public CompoundTag save() {
            var tag = base("yukari", origin, forward);
            vector(tag, "Side", side);
            tag.putDouble("Radius", radius);
            tag.putDouble("AngularSpeed", angularSpeed);
            return tag;
        }
    }

    record CustomTurn(Vec3 origin, Vec3 direction, double speed, int time) implements SpellTrajectory {
        @Override
        public Vec3 at(double age) {
            double t = Math.min(age, time);
            double distance = speed * (t * t / time + Math.max(0, age - time));
            return origin.add(direction.scale(distance));
        }

        @Override
        public CompoundTag save() {
            var tag = base("custom_turn", origin, direction);
            tag.putDouble("Speed", speed);
            tag.putInt("Time", time);
            return tag;
        }
    }
}
