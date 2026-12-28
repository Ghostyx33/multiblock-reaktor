package de.reaktor;

import net.minecraft.world.item.ItemStack;

// Staerkere Brennstaebe passen erst in hoehere Stufen
final class Fuel {
    static boolean isRod(ItemStack s) {
        return s.is(Reaktor.FUEL_ROD.get()) || s.is(Reaktor.FUEL_ROD2.get()) || s.is(Reaktor.FUEL_ROD3.get());
    }

    // Leistung in Prozent, 0 = passt nicht in diese Stufe
    static int percent(ItemStack s, Tier tier) {
        if (s.is(Reaktor.FUEL_ROD.get())) return 100;
        if (s.is(Reaktor.FUEL_ROD2.get())) return tier.ordinal() >= 1 ? 150 : 0;
        if (s.is(Reaktor.FUEL_ROD3.get())) return tier.ordinal() >= 2 ? 250 : 0;
        return 0;
    }
}
