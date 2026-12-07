package dev.xkmc.youkaishomecoming.fabric.animals.deer.goal;

import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import dev.xkmc.youkaishomecoming.fabric.animals.GameAnimals;

import dev.xkmc.youkaishomecoming.fabric.animals.deer.DeerEntity;
import net.minecraft.world.entity.ai.goal.PanicGoal;

public class DeerPanicGoal extends PanicGoal {

    private final DeerEntity deer;

    public DeerPanicGoal(DeerEntity mob, double speed) {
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
