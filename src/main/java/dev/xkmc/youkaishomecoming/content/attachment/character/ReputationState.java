package dev.xkmc.youkaishomecoming.content.attachment.character;

import dev.xkmc.youkaishomecoming.content.entity.behavior.combat.TargetKind;
import dev.xkmc.youkaishomecoming.init.data.GLLang;
import dev.xkmc.youkaishomecoming.init.data.GLModConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public enum ReputationState {
	FRIEND, STRANGER, JERK, ENEMY;

	public static Component toInfo(int reputation) {
		if (!GLModConfig.SERVER.enableReputationMechanic.get())
			return GLLang.INFO$ENTITY_REPUTATION_DISABLED.get().withStyle(ChatFormatting.GRAY);
		return GLLang.INFO$ENTITY_REPUTATION.get(reputation).withStyle(
				switch (CharacterData.getState(reputation)) {
					case FRIEND -> ChatFormatting.GREEN;
					case STRANGER -> ChatFormatting.WHITE;
					case JERK -> ChatFormatting.YELLOW;
					case ENEMY -> ChatFormatting.RED;
				}
		);
	}

	public TargetKind asTargetKind() {
		return switch (this) {
			case FRIEND -> TargetKind.WORTHY;
			case STRANGER -> TargetKind.NONE;
			default -> TargetKind.ENEMY;
		};
	}

}
