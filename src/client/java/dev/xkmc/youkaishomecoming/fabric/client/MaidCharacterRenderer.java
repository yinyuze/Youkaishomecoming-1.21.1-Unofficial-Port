package dev.xkmc.youkaishomecoming.fabric.client;

import com.github.tartaricacid.touhoulittlemaid.api.entity.IMaid;
import com.github.tartaricacid.touhoulittlemaid.api.event.ConvertMaidEvent;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.EntityMaidRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.resource.CustomPackLoader;
import dev.xkmc.youkaishomecoming.fabric.FairyAndMystiaEntity;
import dev.xkmc.youkaishomecoming.fabric.MarisaEntity;
import dev.xkmc.youkaishomecoming.fabric.YoukaiBossEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;

final class MaidCharacterRenderer extends EntityMaidRenderer {
    MaidCharacterRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new CharacterCircleLayer<>(this));
    }

    static void register() {
        ConvertMaidEvent.CALLBACK.register(event -> {
            var mob = event.getEntity();
            if (event.getMaid() == null && (mob instanceof FairyAndMystiaEntity
                    || mob instanceof YoukaiBossEntity && !(mob instanceof MarisaEntity))) {
                event.setMaid(new MaidModel(mob, modelId(mob)));
            }
        });
    }

    static YoukaiRenderer.MaidModelSupport createSupport(EntityRendererProvider.Context context) {
        return new YoukaiRenderer.MaidModelSupport(new MaidCharacterRenderer(context), MaidCharacterRenderer::hasModel);
    }

    private static boolean hasModel(Mob mob) {
        return CustomPackLoader.MAID_MODELS.getModel(modelId(mob)).isPresent();
    }

    private static String modelId(Mob mob) {
        return "touhou_little_maid:" + BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
    }

    private record MaidModel(Mob asEntity, String getModelId) implements IMaid {}
}
