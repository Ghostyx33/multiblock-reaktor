package de.reaktor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;

// Nimmt nur Brennstaebe an und legt sie in den Slot des Controllers
public class ItemPortEntity extends BlockEntity {
    BlockPos controller;   // setzt der Controller beim Pruefen der Struktur

    private final IItemHandler handler = new IItemHandler() {
        @Override public int getSlots() { return 1; }
        @Override public int getSlotLimit(int slot) { return 64; }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return stack.is(Reaktor.FUEL_ROD.get()); }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }

        @Override
        public ItemStack getStackInSlot(int slot) {
            ControllerEntity c = target();
            return c == null ? ItemStack.EMPTY : c.fuel.getStackInSlot(0);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            ControllerEntity c = target();
            return c == null ? stack : c.fuel.insertItem(0, stack, simulate);
        }
    };
    private LazyOptional<IItemHandler> cap = LazyOptional.of(() -> handler);

    public ItemPortEntity(BlockPos pos, BlockState state) {
        super(Reaktor.ITEM_PORT_ENTITY.get(), pos, state);
    }

    private ControllerEntity target() {
        return controller != null && level != null
                && level.getBlockEntity(controller) instanceof ControllerEntity c ? c : null;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> c, Direction side) {
        if (c == ForgeCapabilities.ITEM_HANDLER) return cap.cast();
        return super.getCapability(c, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        cap.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        cap = LazyOptional.of(() -> handler);
    }
}
