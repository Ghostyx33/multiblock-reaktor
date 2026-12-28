package de.reaktor;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public class ReactorMenu extends AbstractContainerMenu {
    static final int DATA_COUNT = 23;
    private final ControllerEntity entity;  // auf dem Client null
    private final ContainerData data;

    // Client
    ReactorMenu(int id, Inventory inv) {
        this(id, inv, null, new ItemStackHandler(1) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) { return Fuel.isRod(stack); }
        }, new SimpleContainerData(DATA_COUNT));
    }

    ReactorMenu(int id, Inventory inv, ControllerEntity entity, IItemHandler fuel, ContainerData data) {
        super(Reaktor.MENU.get(), id);
        this.entity = entity;
        this.data = data;
        addSlot(new SlotItemHandler(fuel, 0, 40, 32));
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 124 + row * 18));
        for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, col, 8 + col * 18, 182));
        addDataSlots(data);
    }

    private int big(int i) { return (data.get(i) & 0xFFFF) | ((data.get(i + 1) & 0xFFFF) << 16); }
    int energy() { return big(0); }
    int capacity() { return big(2); }
    int power() { return big(4); }
    boolean formed() { return data.get(6) == 1; }
    int bonus() { return data.get(7); }
    int burn() { return data.get(8); }
    int heat() { return data.get(9); }
    int cooling() { return (short) data.get(10); }
    int tankAmount() { return (short) data.get(11); }   // -1 = kein Fluid-Port
    int tankQuality() { return (short) data.get(12); }

    int needCasing() { return data.get(17); }
    int needCore() { return data.get(18); }
    int wrong() { return data.get(19); }
    int tier() { return data.get(20); }
    int autoStop() { return data.get(21); }
    int autoStart() { return data.get(22); }
    boolean auto() { return data.get(15) == 1; }
    boolean paused() { return data.get(16) == 1; }
    boolean running() { return data.get(13) == 1; }
    int missing() { return data.get(14); }

    // Knoepfe: 0 = Start/Stopp, 1 = Bauen (laeuft auf dem Server)
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (entity == null) return false;
        if (id == 0) {
            entity.toggle();
            entity.explain(player);
        }
        else if (id == 2) entity.toggleAuto();
        else if (id == 3 && player instanceof net.minecraft.server.level.ServerPlayer sp) entity.dismantle(sp);
        else if (id == 4) entity.setLimits(entity.autoStop() - 5, entity.autoStart());
        else if (id == 5) entity.setLimits(entity.autoStop() + 5, entity.autoStart());
        else if (id == 6) entity.setLimits(entity.autoStop(), entity.autoStart() - 5);
        else if (id == 7) entity.setLimits(entity.autoStop(), entity.autoStart() + 5);
        else if (id == 1 && player instanceof net.minecraft.server.level.ServerPlayer sp) entity.build(sp);
        else return false;
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved = index == 0
                ? moveItemStackTo(stack, 1, slots.size(), true)
                : moveItemStackTo(stack, 0, 1, false);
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
