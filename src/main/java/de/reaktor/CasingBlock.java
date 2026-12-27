package de.reaktor;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import java.util.Locale;

// Kennt seine Lage im Reaktor, damit die Huelle wie EIN grosser Block aussieht
public class CasingBlock extends Block {
    public enum Part implements StringRepresentable {
        LOW, MID, BEFORE, CENTER, AFTER, HIGH;

        @Override
        public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }

        static Part of(int offset, int radius) {
            if (offset == -radius) return LOW;
            if (offset == radius) return HIGH;
            return switch (offset) { case -1 -> BEFORE; case 0 -> CENTER; case 1 -> AFTER; default -> MID; };
        }
    }

    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    public static final EnumProperty<Part> X = EnumProperty.create("px", Part.class);
    public static final EnumProperty<Part> Y = EnumProperty.create("py", Part.class);
    public static final EnumProperty<Part> Z = EnumProperty.create("pz", Part.class);

    public CasingBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FORMED, false)
                .setValue(X, Part.MID).setValue(Y, Part.MID).setValue(Z, Part.MID));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FORMED, X, Y, Z);
    }
}
