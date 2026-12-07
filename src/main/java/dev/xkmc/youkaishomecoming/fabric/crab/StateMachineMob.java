package dev.xkmc.youkaishomecoming.fabric.crab;

import net.minecraft.network.RegistryFriendlyByteBuf;

import java.util.List;

public interface StateMachineMob {

    MobStateMachine<?, ?, ?> states();

    default void writeSpawnData(RegistryFriendlyByteBuf buffer) {
        states().write(buffer);
    }

    default void readSpawnData(RegistryFriendlyByteBuf data) {
        states().read(data);
    }

    default List<INotifyMoveGoal> notifiers() {
        return List.of();
    }

}
