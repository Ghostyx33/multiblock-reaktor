package de.reaktor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

// Rundumleuchte: aussen an den Reaktor setzen, blinkt ab 80 % Hitze
public class WarnLampBlock extends DirectionalBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public WarnLampBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getClickedFace());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case UP -> Block.box(2, 0, 2, 14, 14, 14);
            case DOWN -> Block.box(2, 2, 2, 14, 16, 14);
            case NORTH -> Block.box(2, 2, 2, 14, 14, 16);
            case SOUTH -> Block.box(2, 2, 0, 14, 14, 14);
            case WEST -> Block.box(2, 2, 2, 16, 14, 14);
            case EAST -> Block.box(0, 2, 2, 14, 14, 14);
        };
    }
}
