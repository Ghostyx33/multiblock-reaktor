package de.reaktor;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

// Kennt seine Lage im Reaktor, damit die Huelle wie EIN grosser Block aussieht
public class CasingBlock extends Block {
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    public static final BooleanProperty LIT = BooleanProperty.create("lit");   // Fenster pulsiert
    public static final IntegerProperty X = IntegerProperty.create("px", 0, 8);
    public static final IntegerProperty Y = IntegerProperty.create("py", 0, 8);
    public static final IntegerProperty Z = IntegerProperty.create("pz", 0, 8);

    public static final BooleanProperty FRONT = BooleanProperty.create("front");   // Seite mit Gitter

    protected boolean hasFront() { return true; }

    public CasingBlock(Properties p) {
        super(p);
        BlockState state = stateDefinition.any().setValue(FORMED, false).setValue(LIT, false)
                .setValue(X, 0).setValue(Y, 0).setValue(Z, 0);
        registerDefaultState(hasFront() ? state.setValue(FRONT, false) : state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FORMED, LIT, X, Y, Z);
        if (hasFront()) b.add(FRONT);
    }
}
