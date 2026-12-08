package dev.xkmc.youkaishomecoming.content.pot.overlay;

import dev.xkmc.youkaishomecoming.content.item.fluid.SakeFluid;
import dev.xkmc.youkaishomecoming.util.JEIFluidStackRenderer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

public record TileClientTooltip(List<ItemStack> items, List<FluidStack> fluids, int columns) implements ClientTooltipComponent {

	private static final int SLOT_SIZE = 18;
	private static final int PADDING = 2;

	public TileClientTooltip(TileTooltip inv) {
		this(inv, Math.max(1, (int) Math.ceil(Math.sqrt(count(inv.items(), inv.fluids())))));
	}

	public TileClientTooltip(TileTooltip inv, int maxColumns) {
		this(inv.items().stream().filter(stack -> !stack.isEmpty()).toList(),
				inv.fluids().stream().filter(stack -> !stack.isEmpty()).toList(), maxColumns);
	}

	private static long count(List<ItemStack> items, List<FluidStack> fluids) {
		return items.stream().filter(stack -> !stack.isEmpty()).count()
				+ fluids.stream().filter(stack -> !stack.isEmpty()).count();
	}

	public int getHeight() {
		return ((items.size() + fluids.size() + columns - 1) / columns) * SLOT_SIZE + PADDING;
	}

	public int getWidth(Font font) {
		return Math.min(columns, items.size() + fluids.size()) * SLOT_SIZE + PADDING;
	}

	public void renderImage(Font font, int mx, int my, GuiGraphics g) {
		int n = 0;
		for (ItemStack stack : items) {
			int y = my + n / columns * SLOT_SIZE + 1;
			int x = mx + n % columns * SLOT_SIZE + 1;
			renderSlot(font, x, y, g, stack);
			n++;
		}
		for (FluidStack stack : fluids) {
			int y = my + n / columns * SLOT_SIZE + 1;
			int x = mx + n % columns * SLOT_SIZE + 1;
			if (stack.getFluid() instanceof SakeFluid sake) {
				renderSlot(font, x, y, g, sake.type.asStack(stack.getAmount() / sake.type.amount()));
			} else {
				renderSlot(font, x, y, g, stack);
			}
			n++;
		}

	}

	private void renderSlot(Font font, int x, int y, GuiGraphics g, ItemStack stack) {
		if (!stack.isEmpty()) {
			g.renderItem(stack, x + 1, y + 1, 0);
			g.renderItemDecorations(font, stack, x + 1, y + 1);
		}
	}

	private void renderSlot(Font font, int x, int y, GuiGraphics g, FluidStack stack) {
		if (!stack.isEmpty()) {
			g.pose().pushPose();
			g.pose().translate(x + 1, y + 1, 0);
			new JEIFluidStackRenderer().render(g, stack);
			g.pose().popPose();
		}
	}

}
