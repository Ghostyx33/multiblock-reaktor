package de.reaktor;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import java.util.List;

// Welche Bloecke und Fluessigkeiten zaehlen, steht in data/reaktor/tags
final class Tags {
    static final int[] BOOST = { 5, 8, 12, 20 };      // Prozent pro Block
    static final int[] COOLING = { 100, 125, 150 };   // Leistung in Prozent

    private static final List<TagKey<Block>> BOOSTERS = List.of(
            block("boost_low"), block("boost_medium"), block("boost_high"), block("boost_extreme"));
    private static final List<TagKey<Fluid>> COOLANTS = List.of(
            fluid("coolant_basic"), fluid("coolant_good"), fluid("coolant_extreme"));

    private static TagKey<Block> block(String n) { return TagKey.create(Registries.BLOCK, new ResourceLocation(Reaktor.ID, n)); }
    private static TagKey<Fluid> fluid(String n) { return TagKey.create(Registries.FLUID, new ResourceLocation(Reaktor.ID, n)); }

    static int boost(BlockState s) {
        for (int i = BOOSTERS.size() - 1; i >= 0; i--) if (s.is(BOOSTERS.get(i))) return BOOST[i];
        return 0;
    }

    // -1 = kein Kuehlmittel
    static int coolant(FluidStack stack) {
        if (stack.isEmpty()) return -1;
        for (int i = COOLANTS.size() - 1; i >= 0; i--)
            if (stack.getFluid().defaultFluidState().is(COOLANTS.get(i))) return i;
        return -1;
    }
}
