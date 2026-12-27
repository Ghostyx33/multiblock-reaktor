package de.reaktor;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.FluidUtil;

public class PortBlock extends PortCasing implements EntityBlock {
    public PortBlock(Properties p) { super(p); }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PortEntity(pos, state); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        // Eimer fuellen/leeren, sonst Inhalt anzeigen
        if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, null))
            return InteractionResult.sidedSuccess(level.isClientSide);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PortEntity port) {
            var fluid = port.tank.getFluid();
            player.displayClientMessage(fluid.isEmpty() ? Component.translatable("reaktor.port.empty")
                    : fluid.getDisplayName().copy().append(": " + fluid.getAmount() + " mB"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
