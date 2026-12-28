package de.reaktor;

import net.minecraftforge.common.ForgeConfigSpec;

// Datei: <Welt>/serverconfig/reaktor-server.toml
final class Config {
    static final ForgeConfigSpec SPEC;
    static final ForgeConfigSpec.IntValue[] POWER = new ForgeConfigSpec.IntValue[4];
    static final ForgeConfigSpec.IntValue[] COOLANT_USE = new ForgeConfigSpec.IntValue[4];
    static final ForgeConfigSpec.IntValue[] COOLING = new ForgeConfigSpec.IntValue[3];
    static final ForgeConfigSpec.IntValue ROD_TICKS;
    static final ForgeConfigSpec.BooleanValue SOUNDS, PARTICLES;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        String[] tiers = { "normal", "elite", "ultimate", "omega" };
        int[] power = { 200, 2_000, 20_000, 200_000 };
        int[] use = { 2, 8, 24, 60 };
        for (int i = 0; i < 4; i++) {
            b.push(tiers[i]);
            POWER[i] = b.comment("FE pro Tick ohne Bonus").defineInRange("power", power[i], 1, 2_000_000);
            COOLANT_USE[i] = b.comment("Kuehlmittel in mB pro Tick").defineInRange("coolantUse", use[i], 1, 1_000);
            b.pop();
        }
        b.push("cooling");
        String[] names = { "water", "sodium", "cryotheum" };
        int[] percent = { 100, 130, 160 };
        for (int i = 0; i < 3; i++) COOLING[i] = b.comment("Leistung in Prozent").defineInRange(names[i], percent[i], 50, 500);
        b.pop();
        ROD_TICKS = b.comment("Brenndauer eines Brennstabs in Ticks").defineInRange("rodTicks", 1200, 20, 30_000);
        SOUNDS = b.define("sounds", true);
        PARTICLES = b.define("particles", true);
        SPEC = b.build();
    }

    static int cooling(int quality) { return COOLING[quality].get(); }
}
