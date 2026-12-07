package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.world.phys.Vec3;

record DanmakuOrientation(Vec3 forward, Vec3 up, Vec3 side) {
    static DanmakuOrientation of(Vec3 forward) {
        double horizontalSquared = forward.horizontalDistanceSqr();
        Vec3 up = horizontalSquared < 1.0E-4 ? new Vec3(1, 0, 0)
                : new Vec3(-forward.x * forward.y, horizontalSquared, -forward.z * forward.y).normalize();
        return new DanmakuOrientation(forward, up, forward.cross(up).normalize());
    }

    Vec3 rotate(double yaw, double pitch) {
        double horizontal = Math.toRadians(yaw);
        double vertical = Math.toRadians(pitch);
        return forward.scale(Math.cos(horizontal) * Math.cos(vertical))
                .add(side.scale(Math.sin(horizontal) * Math.cos(vertical)))
                .add(up.scale(Math.sin(vertical)));
    }
}
