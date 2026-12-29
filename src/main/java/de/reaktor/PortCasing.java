package de.reaktor;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

// Port, der im fertigen Reaktor die Farbe der Stufe annimmt
public class PortCasing extends CasingBlock {
    public static final IntegerProperty TIER = IntegerProperty.create("tier", 0, 3);

    public PortCasing(Properties p) { super(p); }

    @Override
    protected boolean hasFront() { return false; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(TIER);
    }
}
