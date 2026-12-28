package de.reaktor;

import dan200.computercraft.api.ForgeComputerCraftAPI;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraftforge.common.util.LazyOptional;

// Der Controller als Peripheriegeraet "reaktor" (nur mit CC: Tweaked)
final class ComputerSupport {
    static void register() {
        ForgeComputerCraftAPI.registerPeripheralProvider((level, pos, side) -> {
            if (level.getBlockEntity(pos) instanceof ControllerEntity c) {
                IPeripheral peripheral = new ReactorPeripheral(c);
                return LazyOptional.of(() -> peripheral);
            }
            return LazyOptional.empty();
        });
    }

    public static class ReactorPeripheral implements IPeripheral {
        private final ControllerEntity reactor;

        ReactorPeripheral(ControllerEntity reactor) { this.reactor = reactor; }

        @Override public String getType() { return "reaktor"; }

        @Override
        public boolean equals(IPeripheral other) {
            return other instanceof ReactorPeripheral p && p.reactor == reactor;
        }

        @LuaFunction(mainThread = true) public final void start() { if (!reactor.isRunning()) reactor.toggle(); }
        @LuaFunction(mainThread = true) public final void stop() { if (reactor.isRunning()) reactor.toggle(); }
        @LuaFunction(mainThread = true) public final boolean isRunning() { return reactor.isRunning(); }
        @LuaFunction(mainThread = true) public final boolean isFormed() { return reactor.isFormed(); }
        @LuaFunction(mainThread = true) public final int getProduction() { return reactor.production(); }
        @LuaFunction(mainThread = true) public final int getEnergy() { return reactor.stored(); }
        @LuaFunction(mainThread = true) public final int getCapacity() { return reactor.capacity(); }
        @LuaFunction(mainThread = true) public final int getHeat() { return reactor.heatPercent(); }
        @LuaFunction(mainThread = true) public final int getBonus() { return reactor.bonusPercent(); }
        @LuaFunction(mainThread = true) public final int getFuel() { return reactor.rodCount(); }
        @LuaFunction(mainThread = true) public final int getCoolant() { return reactor.coolantAmount(); }
        @LuaFunction(mainThread = true) public final void setAuto(boolean on) { if (reactor.isAuto() != on) reactor.toggleAuto(); }
        @LuaFunction(mainThread = true) public final void setAutoLimits(int stop, int start) { reactor.setLimits(stop, start); }
    }
}
