package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;

public final class CreateHarvesterAccess {
    private static final Field WORLD;
    private static final MethodHandle DROP_ITEM;

    private CreateHarvesterAccess() {}

    static {
        try {
            var context = Class.forName("com.simibubi.create.content.contraptions.behaviour.MovementContext");
            var behaviour = Class.forName("com.simibubi.create.content.contraptions.behaviour.MovementBehaviour");
            WORLD = context.getField("world");
            DROP_ITEM = MethodHandles.publicLookup().findVirtual(behaviour, "dropItem", MethodType.methodType(void.class, context, ItemStack.class));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unable to bind Create-UfoPort harvester", e);
        }
    }

    public static Level level(Object context) {
        try {
            return (Level) WORLD.get(context);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Unable to read the harvester's level", e);
        }
    }

    public static void collect(Object harvester, Object context, ItemStack stack) {
        try {
            DROP_ITEM.invoke(harvester, context, stack);
        } catch (Throwable e) {
            throw new IllegalStateException("Unable to route the harvested crop", e);
        }
    }
}
