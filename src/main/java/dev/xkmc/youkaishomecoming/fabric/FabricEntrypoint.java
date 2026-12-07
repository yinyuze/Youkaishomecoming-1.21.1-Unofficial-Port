package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.api.ModInitializer;

public final class FabricEntrypoint implements ModInitializer {
    @Override
    public void onInitialize() {
        new YoukaisHomecoming().onInitialize();
    }
}
