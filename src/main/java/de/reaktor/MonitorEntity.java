package de.reaktor;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// Haelt die Werte, die der Controller zur Anzeige schickt
public class MonitorEntity extends BlockEntity {
    static final int OFF = 0, ACTIVE = 1, WAITING = 2, BROKEN = 3;
    int made, sent, stored, capacity, state = BROKEN;

    public MonitorEntity(BlockPos pos, BlockState blockState) {
        super(Reaktor.MONITOR_ENTITY.get(), pos, blockState);
    }

    void show(int made, int sent, int stored, int capacity, int state) {
        if (this.made == made && this.sent == sent && this.stored == stored && this.state == state) return;
        this.made = made;
        this.sent = sent;
        this.stored = stored;
        this.capacity = capacity;
        this.state = state;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putIntArray("values", new int[] { made, sent, stored, capacity, state });
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        int[] v = tag.getIntArray("values");
        if (v.length == 5) {
            made = v[0];
            sent = v[1];
            stored = v[2];
            capacity = v[3];
            state = v[4];
        }
    }

    @Override
    public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
