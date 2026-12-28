package de.reaktor;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import java.util.Arrays;

// Haelt die Werte, die der Controller zur Anzeige schickt
public class MonitorEntity extends BlockEntity {
    static final int OFF = 0, ACTIVE = 1, WAITING = 2, BROKEN = 3, PAUSED = 4;
    int made, sent, stored, capacity, state = BROKEN, heat, cooling;
    int width = 1, height = 1;   // Groesse des verbundenen Bildschirms
    boolean main = true;         // nur der Block oben links schreibt den Text

    public MonitorEntity(BlockPos pos, BlockState blockState) {
        super(Reaktor.MONITOR_ENTITY.get(), pos, blockState);
    }

    private int[] values() {
        return new int[] { made, sent, stored, capacity, state, heat, cooling, width, height, main ? 1 : 0 };
    }

    void show(int made, int sent, int stored, int capacity, int state, int heat, int cooling) {
        int[] before = values();
        this.made = made;
        this.sent = sent;
        this.stored = stored;
        this.capacity = capacity;
        this.state = state;
        this.heat = heat;
        this.cooling = cooling;
        if (!Arrays.equals(before, values())) sync();
    }

    void layout(int width, int height, boolean main) {
        if (this.width == width && this.height == height && this.main == main) return;
        this.width = width;
        this.height = height;
        this.main = main;
        sync();
    }

    private void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    // damit der grosse Bildschirm nicht verschwindet, wenn der erste Block aus dem Blick ist
    @Override
    public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(9); }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putIntArray("values", values());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        int[] v = tag.getIntArray("values");
        if (v.length == 10) {
            made = v[0];
            sent = v[1];
            stored = v[2];
            capacity = v[3];
            state = v[4];
            heat = v[5];
            cooling = v[6];
            width = v[7];
            height = v[8];
            main = v[9] == 1;
        }
    }

    @Override
    public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
