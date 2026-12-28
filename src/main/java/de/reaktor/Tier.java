package de.reaktor;

import net.minecraft.world.level.block.Block;

// Hier kannst du die Balance anpassen
enum Tier {
    //      Radius,   Speicher, max. Ausgabe  (Strom und Verbrauch: Config)
    BASIC(      2,     1_000_000,     10_000),
    ADVANCED(   3,    20_000_000,    500_000),
    ULTIMATE(   3,   200_000_000,  5_000_000),
    OMEGA(      4, 2_000_000_000, 150_000_000);

    final int radius, capacity, maxOutput;

    Tier(int radius, int capacity, int maxOutput) {
        this.radius = radius;
        this.capacity = capacity;
        this.maxOutput = maxOutput;
    }

    int basePower() { return Config.POWER[ordinal()].get(); }
    int coolantUse() { return Config.COOLANT_USE[ordinal()].get(); }

    Block casing() {
        return switch (this) {
            case BASIC -> Reaktor.CASING.get();
            case ADVANCED -> Reaktor.CASING2.get();
            case ULTIMATE -> Reaktor.CASING3.get();
            case OMEGA -> Reaktor.CASING4.get();
        };
    }

    Block core() {
        return switch (this) {
            case BASIC -> Reaktor.CORE.get();
            case ADVANCED -> Reaktor.CORE2.get();
            case ULTIMATE -> Reaktor.CORE3.get();
            case OMEGA -> Reaktor.CORE4.get();
        };
    }
}
