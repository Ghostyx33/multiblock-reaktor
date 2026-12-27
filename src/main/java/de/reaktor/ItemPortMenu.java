package de.reaktor;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public class ItemPortMenu extends AbstractContainerMenu {
    private final ItemPortEntity entity;  // auf dem Client null
    private final ContainerData data;

    ItemPortMenu(int id, Inventory inv) {
        this(id, inv, null, new ItemStackHandler(9) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) { return stack.is(Reaktor.FUEL_ROD.get()); }
        }, new SimpleContainerData(2));
    }

    ItemPortMenu(int id, Inventory inv, ItemPortEntity entity, IItemHandler items, ContainerData data) {
        super(Reaktor.PORT_MENU.get(), id);
        this.entity = entity;
        this.data = data;
        for (int i = 0; i < 9; i++) addSlot(new SlotItemHandler(items, i, 8 + i * 18, 36));
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, 142));
        addDataSlots(data);
    }

    boolean connected() { return data.get(0) == 1; }
    int rods() { return data.get(1); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved = index < 9
                ? moveItemStackTo(stack, 9, slots.size(), true)
                : moveItemStackTo(stack, 0, 9, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return entity == null || (!entity.isRemoved()
                && player.distanceToSqr(entity.getBlockPos().getCenter()) <= 64);
    }
}
