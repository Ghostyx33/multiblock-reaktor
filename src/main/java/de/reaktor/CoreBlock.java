package de.reaktor;

import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

// Uebereinander stehende Kerne derselben Stufe sehen aus wie EIN Brennelement
public class CoreBlock extends Block {
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

    public CoreBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(UP, false).setValue(DOWN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(UP, DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockPos pos = c.getClickedPos();
        return defaultBlockState()
                .setValue(UP, c.getLevel().getBlockState(pos.above()).is(this))
                .setValue(DOWN, c.getLevel().getBlockState(pos.below()).is(this));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (dir == Direction.UP) return state.setValue(UP, neighbor.is(this));
        if (dir == Direction.DOWN) return state.setValue(DOWN, neighbor.is(this));
        return state;
    }
}
