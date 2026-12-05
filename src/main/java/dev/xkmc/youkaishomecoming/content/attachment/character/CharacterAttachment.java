package dev.xkmc.youkaishomecoming.content.attachment.character;


import dev.xkmc.youkaishomecoming.content.entity.youkai.YoukaiEntity;
import dev.xkmc.youkaishomecoming.init.data.GLModConfig;
import dev.xkmc.l2core.capability.player.PlayerCapabilityTemplate;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;

import java.util.LinkedHashMap;
import java.util.Map;

@SerialClass
public class CharacterAttachment extends PlayerCapabilityTemplate<CharacterAttachment> {

	@SerialField
	private final Map<EntityType<?>, CharacterData> characterData = new LinkedHashMap<>();

	@Override
	public void tick(Player player) {
		if (!GLModConfig.SERVER.enableReputationMechanic.get()) return;
		if (player.level().isClientSide()) {
			return;
		}
		if (player.level().getDayTime() == 0) {
			for (var e : characterData.values()) {
				e.dailyUpdate();
			}
		}
	}

	public CharDataHolder get(Player player, YoukaiEntity e) {
		var val = characterData.computeIfAbsent(e.getType(), k -> new CharacterData());
		return new CharDataHolder(val, player, e.getType(), e);
	}

	public CharDataHolder getUnbounded(Player player, EntityType<?> e) {
		var val = characterData.computeIfAbsent(e, k -> new CharacterData());
		return new CharDataHolder(val, player, e, null);
	}

	public void replace(EntityType<?> target, CharacterData data) {
		characterData.put(target, data);
	}

	public void clearHostility(Player player) {
		if (!GLModConfig.SERVER.enableReputationMechanic.get()) return;
		for (var entry : characterData.entrySet()) {
			var data = entry.getValue();
			if (data.reputation < 0) {
				data.reputation = 0;
				if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
					dev.xkmc.youkaishomecoming.init.GensokyoLegacy.HANDLER.toClientPlayer(
							new CharDataToClient(entry.getKey(), player.getUUID(), data), sp);
				}
			}
		}
	}
}
