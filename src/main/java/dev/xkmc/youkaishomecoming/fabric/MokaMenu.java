package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MokaMenu extends AbstractContainerMenu {
    private static final TagKey<Item> SERVING_CONTAINERS = TagKey.create(Registries.ITEM,
            ResourceLocation.parse("farmersdelight:serving_containers"));
    private final MokaEntity pot;
    private final ContainerLevelAccess access;
    private final SimpleContainerData data = new SimpleContainerData(2);

    public MokaMenu(int id, Inventory player, BlockPos position) {
        this(id, player, player.player.level().getBlockEntity(position) instanceof MokaEntity found
                ? found : new MokaEntity(position, MokaPot.BLOCK.defaultBlockState()));
    }

    MokaMenu(int id, Inventory player, MokaEntity pot) {
        super(MokaPot.MENU, id);
        this.pot = pot;
        access = pot.getLevel() == null ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(pot.getLevel(), pot.getBlockPos());
        var inventory = pot.inventory();
        for (int slot = 0; slot < MokaEntity.INPUTS; slot++) {
            addSlot(new Slot(inventory, slot, 35 + slot % 2 * 18, 18 + slot / 2 * 18));
        }
        addSlot(new Slot(inventory, MokaEntity.MEAL_SLOT, 121, 27) {
            @Override
            public boolean mayPickup(Player player) { return false; }

            @Override
            public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(inventory, MokaEntity.CONTAINER_SLOT, 89, 54));
        addSlot(new Slot(inventory, MokaEntity.OUTPUT_SLOT, 121, 54) {
            private int removed;

            @Override
            public boolean mayPlace(ItemStack stack) { return false; }

            @Override
            public ItemStack remove(int count) {
                removed += Math.min(count, getItem().getCount());
                return super.remove(count);
            }

            @Override
            protected void onQuickCraft(ItemStack stack, int count) {
                removed += count;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                stack.onCraftedBy(player.level(), player, removed);
                removed = 0;
                pot.awardRecipes(player);
                super.onTake(player, stack);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(player, 9 + row * 9 + column, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(player, column, 8 + column * 18, 142));
        addDataSlots(data);
    }

    @Override
    public void broadcastChanges() {
        data.set(0, pot.progress());
        data.set(1, pot.total());
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, MokaPot.BLOCK);
    }

    public boolean heated() {
        return pot.isHeated();
    }

    public double cookProgress() {
        return data.get(1) <= 0 ? 0 : Math.clamp((double) data.get(0) / data.get(1), 0, 1);
    }

    public ItemStack servingContainer() {
        return pot.servingContainer();
    }

    static boolean isServingContainer(ItemStack stack) {
        return stack.is(Items.GLASS_BOTTLE) || stack.is(Items.BOWL) || stack.is(Items.BUCKET) || stack.is(SERVING_CONTAINERS);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        var slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var original = stack.copy();
        boolean transferred;
        if (index < MokaEntity.SIZE) {
            transferred = moveItemStackTo(stack, MokaEntity.SIZE, slots.size(), index == MokaEntity.OUTPUT_SLOT);
        } else if (isServingContainer(stack) || ItemStack.isSameItem(stack, servingContainer())) {
            transferred = moveItemStackTo(stack, MokaEntity.CONTAINER_SLOT, MokaEntity.OUTPUT_SLOT, false);
        } else {
            transferred = moveItemStackTo(stack, 0, MokaEntity.INPUTS, false);
        }
        if (!transferred) return ItemStack.EMPTY;
        if (index == MokaEntity.OUTPUT_SLOT) slot.onQuickCraft(stack, original);
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, index == MokaEntity.OUTPUT_SLOT
                ? original.copyWithCount(original.getCount() - stack.getCount()) : stack);
        return original;
    }
}
