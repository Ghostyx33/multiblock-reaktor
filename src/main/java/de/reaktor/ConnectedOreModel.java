package de.reaktor;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import java.util.List;

// Zeichnet den Riss im Uranerz passend zu den Nachbar-Erzen
public class ConnectedOreModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<Integer> NEIGHBORS = new ModelProperty<>();
    private final BakedModel[] variants;   // 16 Bilder: links 1, rechts 2, oben 4, unten 8

    ConnectedOreModel(BakedModel original, BakedModel[] variants) {
        super(original);
        this.variants = variants;
    }

    private static boolean isOre(BlockState s) {
        return s.is(Reaktor.URANIT_ORE.get()) || s.is(Reaktor.DEEPSLATE_URANIT_ORE.get());
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        int mask = 0;
        for (Direction d : Direction.values())
            if (isOre(level.getBlockState(pos.relative(d)))) mask |= 1 << d.ordinal();
        return data.derive().with(NEIGHBORS, mask).build();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData data, RenderType type) {
        Integer mask = data.get(NEIGHBORS);
        if (side == null || mask == null) return originalModel.getQuads(state, side, rand, data, type);
        // Welcher Nachbar liegt auf diesem Bild links, rechts, oben, unten?
        Direction[] around = switch (side) {
            case NORTH -> new Direction[] { Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN };
            case SOUTH -> new Direction[] { Direction.WEST, Direction.EAST, Direction.UP, Direction.DOWN };
            case WEST -> new Direction[] { Direction.NORTH, Direction.SOUTH, Direction.UP, Direction.DOWN };
            case EAST -> new Direction[] { Direction.SOUTH, Direction.NORTH, Direction.UP, Direction.DOWN };
            case UP -> new Direction[] { Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH };
            case DOWN -> new Direction[] { Direction.WEST, Direction.EAST, Direction.SOUTH, Direction.NORTH };
        };
        int face = 0;
        for (int i = 0; i < 4; i++)
            if ((mask & 1 << around[i].ordinal()) != 0) face |= 1 << i;
        return variants[face].getQuads(state, side, rand, ModelData.EMPTY, type);
    }
}
