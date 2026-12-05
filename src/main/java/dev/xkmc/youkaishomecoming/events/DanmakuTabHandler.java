package dev.xkmc.youkaishomecoming.events;

import dev.xkmc.danmakuapi.init.DanmakuAPI;
import dev.xkmc.danmakuapi.init.registrate.DanmakuItems;
import dev.xkmc.danmakuapi.content.item.CustomSpellItem;
import dev.xkmc.danmakuapi.content.item.DanmakuItem;
import dev.xkmc.danmakuapi.content.item.LaserItem;
import dev.xkmc.danmakuapi.content.item.SpellItem;
import dev.xkmc.youkaishomecoming.content.item.character.TouhouHatItem;
import dev.xkmc.youkaishomecoming.content.item.character.TouhouWingsItem;
import dev.xkmc.youkaishomecoming.init.GensokyoLegacy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = GensokyoLegacy.MODID, bus = EventBusSubscriber.Bus.MOD)
public class DanmakuTabHandler {

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onBuildTab(BuildCreativeModeTabContentsEvent event) {
		if (!event.getTabKey().equals(GensokyoLegacy.DANMAKU_TAB.key())) return;
		var originalEntries = new ArrayList<>(event.getParentEntries());
		var entries = ItemStackLinkedSet.createTypeAndComponentsSet();
		entries.addAll(originalEntries);
		BuiltInRegistries.ITEM.entrySet().stream()
				.filter(e -> e.getKey().location().getNamespace().equals(DanmakuAPI.MODID))
				.filter(e -> e.getValue().isEnabled(event.getFlags()))
				.sorted(Comparator.comparing(e -> e.getKey().location()))
				.map(e -> e.getValue().getDefaultInstance())
				.forEach(entries::add);

		var order = projectileOrder();
		var sorted = entries.stream().sorted(Comparator
				.comparingInt((ItemStack stack) -> group(stack.getItem()))
				.thenComparingInt(stack -> order.getOrDefault(stack.getItem(), Integer.MAX_VALUE)))
				.toList();
		// Reorder the visible entries only. Shared API items already appear in global search.
		var visibility = CreativeModeTab.TabVisibility.PARENT_TAB_ONLY;
		originalEntries.forEach(stack -> event.remove(stack, visibility));
		sorted.forEach(stack -> event.accept(stack, visibility));
	}

	private static int group(Item item) {
		if (item instanceof TouhouHatItem || item instanceof TouhouWingsItem) return 0;
		if (item instanceof CustomSpellItem) return 2;
		if (item instanceof SpellItem) return 1;
		if (item instanceof DanmakuItem) return 3;
		if (item instanceof LaserItem) return 4;
		return 5;
	}

	private static Map<Item, Integer> projectileOrder() {
		Map<Item, Integer> order = new HashMap<>();
		order.put(DanmakuItems.CUSTOM_SPELL_RING.get(), order.size());
		order.put(DanmakuItems.CUSTOM_SPELL_HOMING.get(), order.size());
		for (var type : DanmakuItems.Bullet.values()) {
			for (var color : DyeColor.values()) {
				order.put(type.get(color).get(), order.size());
			}
		}
		for (var type : DanmakuItems.Laser.values()) {
			for (var color : DyeColor.values()) {
				order.put(type.get(color).get(), order.size());
			}
		}
		return order;
	}
}
