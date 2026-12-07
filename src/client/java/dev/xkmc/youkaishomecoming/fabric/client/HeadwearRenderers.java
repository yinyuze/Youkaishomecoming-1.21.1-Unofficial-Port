package dev.xkmc.youkaishomecoming.fabric.client;

import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.Item;

final class HeadwearRenderers {
    private HeadwearRenderers() {}

    static void register(Item item, ArmorRenderer renderer) {
        ArmorRenderer.register(renderer, item);
        if (FabricLoader.getInstance().isModLoaded("trinkets")) FabricTrinketsClient.register(item, renderer);
        if (FabricLoader.getInstance().isModLoaded("accessories")) FabricAccessoriesClient.registerHeadwear(item, renderer);
    }
}
