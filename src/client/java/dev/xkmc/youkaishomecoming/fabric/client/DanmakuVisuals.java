package dev.xkmc.youkaishomecoming.fabric.client;

import dev.xkmc.youkaishomecoming.fabric.DanmakuBattle;
import dev.xkmc.youkaishomecoming.fabric.HomecomingConfig;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

import java.util.Properties;

record DanmakuVisuals(boolean laserAdditive, boolean laserInvert, double laserTransparency, double selfFading,
                      double farFading, double fadeStart, double fadeEnd) {
    static final DanmakuVisuals SETTINGS = load();

    private static DanmakuVisuals load() {
        var defaults = new Properties();
        defaults.setProperty("laserRenderAdditive", "true");
        defaults.setProperty("laserRenderInverted", "true");
        defaults.setProperty("laserTransparency", "0.5");
        defaults.setProperty("selfDanmakuFading", "0.5");
        defaults.setProperty("farDanmakuFading", "0.5");
        defaults.setProperty("fadingStart", "8");
        defaults.setProperty("fadingEnd", "64");
        var properties = HomecomingConfig.load("client", defaults);
        return new DanmakuVisuals(HomecomingConfig.flag(properties, "laserRenderAdditive", true),
                HomecomingConfig.flag(properties, "laserRenderInverted", true),
                HomecomingConfig.number(properties, "laserTransparency", 0.5, 0, 1, false),
                HomecomingConfig.number(properties, "selfDanmakuFading", 0.5, 0, 1, false),
                HomecomingConfig.number(properties, "farDanmakuFading", 0.5, 0, 1, false),
                HomecomingConfig.number(properties, "fadingStart", 8, 0, 128, false),
                HomecomingConfig.number(properties, "fadingEnd", 64, 0, 128, false));
    }

    double bulletOpacity(Projectile bullet, Camera camera) {
        double distance = camera.getPosition().distanceTo(bullet.position());
        if (camera.getEntity() == bullet.getOwner()) {
            return Mth.clamp((distance - 2) / 12, 0, 1) * selfFading;
        }
        double progress = distance < fadeStart ? 0
                : fadeEnd <= fadeStart ? 1 : Mth.clamp((distance - fadeStart) / (fadeEnd - fadeStart), 0, 1);
        return viewerOpacity(camera.getEntity()) * (1 - progress * farFading);
    }

    double laserOpacity(Projectile laser, Camera camera) {
        return camera.getEntity() == laser.getOwner() ? selfFading : viewerOpacity(camera.getEntity());
    }

    private double viewerOpacity(Entity viewer) {
        return viewer instanceof Player player && DanmakuBattle.isProtected(player) ? selfFading : 1;
    }
}
