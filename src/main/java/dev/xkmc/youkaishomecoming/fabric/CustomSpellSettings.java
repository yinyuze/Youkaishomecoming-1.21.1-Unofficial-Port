package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.DyeColor;

import java.util.Locale;

public record CustomSpellSettings(DanmakuShape shape, DyeColor color, int branches, int steps, int delay,
                                  double branchAngle, double stepAngle, double rise, double speed, int turnTime,
                                  double range, double rangeJitter, double angleJitter, double speedJitter,
                                  double endSpeed) {
    public static final Codec<CustomSpellSettings> CODEC = RecordCodecBuilder.<CustomSpellSettings>create(instance -> instance.group(
            Codec.STRING.comapFlatMap(CustomSpellSettings::decodeShape, shape -> shape.name().toLowerCase(Locale.ROOT))
                    .fieldOf("shape").forGetter(CustomSpellSettings::shape),
            DyeColor.CODEC.fieldOf("color").forGetter(CustomSpellSettings::color),
            Codec.intRange(1, 16).fieldOf("branches").forGetter(CustomSpellSettings::branches),
            Codec.intRange(1, 64).fieldOf("steps").forGetter(CustomSpellSettings::steps),
            Codec.intRange(0, 40).fieldOf("delay").forGetter(CustomSpellSettings::delay),
            finiteRange(-180, 180).fieldOf("branch_angle").forGetter(CustomSpellSettings::branchAngle),
            finiteRange(-180, 180).fieldOf("step_angle").forGetter(CustomSpellSettings::stepAngle),
            finiteRange(-90, 90).fieldOf("rise").forGetter(CustomSpellSettings::rise),
            finiteRange(0, 3).fieldOf("speed").forGetter(CustomSpellSettings::speed),
            Codec.intRange(1, 60).fieldOf("turn_time").forGetter(CustomSpellSettings::turnTime),
            finiteRange(0, 128).optionalFieldOf("range", 80.0).forGetter(CustomSpellSettings::range),
            finiteRange(0, 1).optionalFieldOf("range_jitter", 0.1).forGetter(CustomSpellSettings::rangeJitter),
            finiteRange(0, 60).optionalFieldOf("angle_jitter", 0.0).forGetter(CustomSpellSettings::angleJitter),
            finiteRange(0, 1).optionalFieldOf("speed_jitter", 0.0).forGetter(CustomSpellSettings::speedJitter),
            finiteRange(-1, 3).optionalFieldOf("end_speed", -1.0).forGetter(CustomSpellSettings::endSpeed)
    ).apply(instance, CustomSpellSettings::new)).validate(settings -> {
        if (settings.endSpeed < 0 && settings.endSpeed != -1) {
            return DataResult.error(() -> "End speed must be non-negative or the legacy default");
        }
        return DataResult.success(settings);
    });

    static final CustomSpellSettings RING = new CustomSpellSettings(
            DanmakuShape.CIRCLE, DyeColor.RED, 6, 6, 1, 60, 10, 3, 1, 20, 80, 0.1, 0, 0, 0.6);
    static final CustomSpellSettings HOMING = new CustomSpellSettings(
            DanmakuShape.CIRCLE, DyeColor.RED, 4, 4, 5, 90, 20, 2, 1, 20, 80, 0.1, 0, 0, 1);

    public CustomSpellSettings(DanmakuShape shape, DyeColor color, int branches, int steps, int delay,
                               double branchAngle, double stepAngle, double rise, double speed, int turnTime) {
        this(shape, color, branches, steps, delay, branchAngle, stepAngle, rise, speed, turnTime, 80, 0.1, 0, 0, -1);
    }

    private static Codec<Double> finiteRange(double min, double max) {
        return Codec.doubleRange(min, max).validate(value -> Double.isFinite(value)
                ? DataResult.success(value) : DataResult.error(() -> "Spell parameter must be finite"));
    }

    private static DataResult<DanmakuShape> decodeShape(String value) {
        try {
            return DataResult.success(DanmakuShape.valueOf(value.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException exception) {
            return DataResult.error(() -> "Unknown danmaku shape: " + value);
        }
    }

    public double finalSpeed() {
        return endSpeed < 0 ? speed * 0.6 : endSpeed;
    }

    public boolean withinEditorLimits() {
        return branchAngle >= 0 && stepAngle >= 0 && rise >= 0;
    }

    public int duration() {
        return (steps - 1) * delay;
    }
}
