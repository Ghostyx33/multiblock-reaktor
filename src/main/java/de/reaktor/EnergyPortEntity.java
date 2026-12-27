package de.reaktor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

// Gibt die Energie des Controllers nach aussen ab, ohne Interface
public class EnergyPortEntity extends BlockEntity {
    BlockPos controller;   // setzt der Controller beim Pruefen der Struktur

    private final IEnergyStorage handler = new IEnergyStorage() {
        @Override public int receiveEnergy(int amount, boolean simulate) { return 0; }
        @Override public int extractEnergy(int amount, boolean simulate) {
            IEnergyStorage e = source();
            return e == null ? 0 : e.extractEnergy(amount, simulate);
        }
        @Override public int getEnergyStored() { return source() == null ? 0 : source().getEnergyStored(); }
        @Override public int getMaxEnergyStored() { return source() == null ? 0 : source().getMaxEnergyStored(); }
        @Override public boolean canExtract() { return true; }
        @Override public boolean canReceive() { return false; }
    };
    private LazyOptional<IEnergyStorage> cap = LazyOptional.of(() -> handler);

    public EnergyPortEntity(BlockPos pos, BlockState state) {
        super(Reaktor.ENERGY_PORT_ENTITY.get(), pos, state);
    }

    private IEnergyStorage source() {
        return controller != null && level != null
                && level.getBlockEntity(controller) instanceof ControllerEntity c ? c.energy() : null;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> c, Direction side) {
        if (c == ForgeCapabilities.ENERGY) return cap.cast();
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
