package dev.xkmc.youkaishomecoming.fabric.animals.boar.goal;

import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.fabric.animals.GameAnimals;

import dev.xkmc.youkaishomecoming.fabric.animals.boar.BoarEntity;
import net.minecraft.world.entity.ai.goal.PanicGoal;

public class BoarPanicGoal extends PanicGoal {

    private final BoarEntity deer;

    public BoarPanicGoal(BoarEntity mob, double speed) {
        super(mob, speed);
        this.deer = mob;
    }

    @Override
    public void start() {
        super.start();
        deer.prop.setPanic(true);
    }

    @Override
    public void stop() {
        super.stop();
        deer.prop.setPanic(false);
    }

}
