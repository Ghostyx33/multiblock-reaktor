package de.reaktor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;

// 9 Plaetze Vorrat, der den Controller nachfuellt
public class ItemPortEntity extends BlockEntity implements MenuProvider {
    BlockPos controller;   // setzt der Controller beim Pruefen der Struktur

    final ItemStackHandler items = new ItemStackHandler(9) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return Fuel.isRod(stack); }
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };
    private LazyOptional<ItemStackHandler> cap = LazyOptional.of(() -> items);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            ControllerEntity c = target();
            if (i == 0) return c == null ? 0 : 1;
            return c == null ? 0 : c.fuel.getStackInSlot(0).getCount();
        }
        @Override public void set(int i, int value) { }
        @Override public int getCount() { return 2; }
    };

    public ItemPortEntity(BlockPos pos, BlockState state) {
        super(Reaktor.ITEM_PORT_ENTITY.get(), pos, state);
    }

    private ControllerEntity target() {
        return controller != null && level != null
                && level.getBlockEntity(controller) instanceof ControllerEntity c ? c : null;
    }

    void tick() {
        ControllerEntity c = target();
        if (c == null) return;
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            ItemStack rest = c.fuel.insertItem(0, stack.copy(), false);
            if (rest.getCount() != stack.getCount()) {
                items.setStackInSlot(i, rest);
                return;
            }
        }
    }

    @Override
    public Component getDisplayName() { return getBlockState().getBlock().getName(); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ItemPortMenu(id, inv, this, items, data);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("items", items.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("items"));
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
        cap = LazyOptional.of(() -> items);
    }
}
