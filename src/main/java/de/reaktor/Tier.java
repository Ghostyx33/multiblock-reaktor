package de.reaktor;

import net.minecraft.world.level.block.Block;

// Hier kannst du die Balance anpassen
enum Tier {
    //      Radius,   FE/t,      Speicher, max. Ausgabe, Kuehlmittel mB/t
    BASIC(      2,     200,     1_000_000,     10_000,  2),
    ADVANCED(   3,   2_000,    20_000_000,    500_000,  8),
    ULTIMATE(   3,  20_000,   200_000_000,  5_000_000, 24),
    OMEGA(      4, 200_000, 2_000_000_000, 150_000_000, 60);

    final int radius, basePower, capacity, maxOutput, coolantUse;

    Tier(int radius, int basePower, int capacity, int maxOutput, int coolantUse) {
        this.radius = radius;
        this.basePower = basePower;
        this.capacity = capacity;
        this.maxOutput = maxOutput;
        this.coolantUse = coolantUse;
    }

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
