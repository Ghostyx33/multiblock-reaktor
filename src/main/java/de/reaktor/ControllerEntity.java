package de.reaktor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

public class ControllerEntity extends BlockEntity implements MenuProvider {
    static final int TICKS_PER_ROD = 1200;

    private static class Buffer extends EnergyStorage {
        Buffer(Tier t) { super(t.capacity, 0, t.maxOutput); }
        void generate(int fe) { energy = Math.min(capacity, energy + fe); }
        void set(int fe) { energy = fe; }
    }

    private final Tier tier;
    private final Buffer buffer;
    final ItemStackHandler fuel = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return stack.is(Reaktor.FUEL_ROD.get()); }
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };
    private LazyOptional<Buffer> energyCap;
    private LazyOptional<ItemStackHandler> itemCap;
    private int burn, timer, bonus;
    private int heat, cooling = -1, output;   // heat: 0 bis 1000
    private final List<BlockPos> ports = new ArrayList<>();
    private boolean formed, running;
    private int missing;

    // Werte fuer das Interface; grosse Zahlen werden in zwei 16-Bit-Haelften gesendet
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            int[] values = { buffer.getEnergyStored(), tier.capacity, output };
            if (i < 6) return (i % 2 == 0 ? values[i / 2] : values[i / 2] >>> 16) & 0xFFFF;
            return switch (i) {
                case 6 -> formed ? 1 : 0;
                case 7 -> bonus;
                case 8 -> burn;
                case 9 -> heat / 10;
                case 10 -> cooling;
                case 13 -> running ? 1 : 0;
                case 14 -> missing;
                case 11 -> port() == null ? -1 : port().tank.getFluidAmount();   // -1 = kein Tank
                case 12 -> port() == null ? -1 : Tags.coolant(port().tank.getFluid());
                default -> 0;
            };
        }
        @Override
        public void set(int i, int value) { }
        @Override
        public int getCount() { return ReactorMenu.DATA_COUNT; }
    };

    public ControllerEntity(BlockPos pos, BlockState state) {
        super(Reaktor.CONTROLLER_ENTITY.get(), pos, state);
        tier = ((ControllerBlock) state.getBlock()).tier;
        buffer = new Buffer(tier);
        createCaps();
    }

    private void createCaps() {
        energyCap = LazyOptional.of(() -> buffer);
        itemCap = LazyOptional.of(() -> fuel);
    }

    private BlockPos center() {
        return worldPosition.relative(getBlockState().getValue(ControllerBlock.FACING).getOpposite(), tier.radius);
    }

    private boolean isShell(BlockPos p, BlockPos center) {
        int r = tier.radius;
        return Math.abs(p.getX() - center.getX()) == r
                || Math.abs(p.getY() - center.getY()) == r
                || Math.abs(p.getZ() - center.getZ()) == r;
    }

    // Huelle aus Gehaeuse, Kern in der Mitte, innen Luft oder Verstaerker
    private void checkStructure() {
        int r = tier.radius;
        BlockPos center = center();
        Map<Block, Integer> boosters = Tags.boosters();
        int sum = 0, wrong = 0;
        boolean itemPort = false;
        ports.clear();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (p.equals(worldPosition)) continue;
            BlockState s = level.getBlockState(p);
            if (isShell(p, center)) {
                if (s.is(tier.casing())) continue;
                if (!itemPort && level.getBlockEntity(p) instanceof ItemPortEntity port) {
                    port.controller = worldPosition;
                    itemPort = true;
                } else if (ports.isEmpty() && s.is(Reaktor.FLUID_PORT.get())) {
                    ports.add(p.immutable());
                } else {
                    wrong++;
                }
            } else if (p.equals(center)) {
                if (!s.is(tier.core())) wrong++;
            } else if (boosters.containsKey(s.getBlock())) {
                sum += boosters.get(s.getBlock());
            } else if (!s.isAir()) {
                wrong++;
            }
        }
        missing = wrong;
        formed = wrong == 0;
        bonus = formed ? sum : 0;
    }

    // Baut Huelle und Kern aus dem Inventar des Spielers (Kreativ: gratis)
    void build(ServerPlayer player) {
        int r = tier.radius;
        BlockPos center = center();
        checkStructure();
        BlockPos fluidSpot = center.relative(getBlockState().getValue(ControllerBlock.FACING).getOpposite(), r);
        BlockPos itemSpot = center.relative(getBlockState().getValue(ControllerBlock.FACING).getClockWise(), r);
        boolean needFluid = ports.isEmpty();
        boolean needItem = true;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r)))
            if (level.getBlockEntity(p) instanceof ItemPortEntity) needItem = false;
        int placed = 0, lacking = 0;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            boolean shell = isShell(p, center);
            if (p.equals(worldPosition) || (!shell && !p.equals(center))) continue;
            if (!level.getBlockState(p).canBeReplaced() || !level.mayInteract(player, p)) continue;
            Block block = shell ? tier.casing() : tier.core();
            if (needFluid && p.equals(fluidSpot) && has(player, Reaktor.FLUID_PORT.get())) block = Reaktor.FLUID_PORT.get();
            if (needItem && p.equals(itemSpot) && has(player, Reaktor.ITEM_PORT.get())) block = Reaktor.ITEM_PORT.get();
            if (take(player, block)) {
                level.setBlockAndUpdate(p.immutable(), block.defaultBlockState());
                placed++;
            } else {
                lacking++;
            }
        }
        player.displayClientMessage(Component.literal(placed + " Bl\u00f6cke gebaut"
                + (lacking > 0 ? ", " + lacking + " fehlen im Inventar" : "")), false);
        checkStructure();
    }

    private static boolean has(Player player, Block block) {
        return player.getInventory().items.stream().anyMatch(s -> s.is(block.asItem()));
    }

    private static boolean take(Player player, Block block) {
        if (player.getAbilities().instabuild) return true;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(block.asItem())) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    void toggle() {
        running = !running;
        setChanged();
    }

    void tick() {
        if (timer-- <= 0) {
            checkStructure();
            timer = 20;
        }
        output = 0;
        cooling = -1;
        if (running && formed && buffer.getEnergyStored() < tier.capacity
                && (burn > 0 || !fuel.extractItem(0, 1, false).isEmpty())) {
            if (burn == 0) burn = TICKS_PER_ROD;
            burn--;
            cooling = cool();
            heat = cooling >= 0 ? Math.max(0, heat - 5) : Math.min(1000, heat + 1);
            // Restwaerme senkt die Leistung, bis zu 50 Prozentpunkte
            int factor = (cooling >= 0 ? Tags.COOLING[cooling] : 100) - heat / 20;
            output = (int) ((long) tier.basePower * (100 + bonus) / 100 * factor / 100);
            buffer.generate(output);
            setChanged();
        } else if (heat > 0) {
            heat--;
        }
        boolean lit = output > 0;
        if (getBlockState().getValue(ControllerBlock.LIT) != lit)
            level.setBlock(worldPosition, getBlockState().setValue(ControllerBlock.LIT, lit), 3);
        pushEnergy();
    }

    private PortEntity port() {
        return formed && !ports.isEmpty() && level.getBlockEntity(ports.get(0)) instanceof PortEntity p ? p : null;
    }

    // Nimmt das beste Kuehlmittel aus dem Fluid-Port
    private int cool() {
        for (int quality = Tags.COOLING.length - 1; quality >= 0; quality--) {
            for (BlockPos pos : ports) {
                int use = Math.max(1, tier.coolantUse / (quality + 1));
                if (level.getBlockEntity(pos) instanceof PortEntity port
                        && Tags.coolant(port.tank.getFluid()) == quality
                        && port.tank.getFluidAmount() >= use) {
                    port.tank.drain(use, IFluidHandler.FluidAction.EXECUTE);
                    return quality;
                }
            }
        }
        return -1;
    }

    private void pushEnergy() {
        int[] budget = { tier.maxOutput };
        for (Direction dir : Direction.values()) {
            BlockEntity other = level.getBlockEntity(worldPosition.relative(dir));
            if (other == null) continue;
            other.getCapability(ForgeCapabilities.ENERGY, dir.getOpposite()).ifPresent(target -> {
                int offer = Math.min(budget[0], buffer.getEnergyStored());
                int taken = target.receiveEnergy(offer, false);
                if (taken > 0) {
                    budget[0] -= taken;
                    buffer.set(buffer.getEnergyStored() - taken);
                    setChanged();
                }
            });
        }
    }

    @Override
    public Component getDisplayName() { return getBlockState().getBlock().getName(); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ReactorMenu(id, inv, this, fuel, data);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("energy", buffer.getEnergyStored());
        tag.putInt("burn", burn);
        tag.putInt("heat", heat);
        tag.putBoolean("running", running);
        tag.put("fuel", fuel.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        buffer.set(tag.getInt("energy"));
        burn = tag.getInt("burn");
        heat = tag.getInt("heat");
        running = tag.getBoolean("running");
        fuel.deserializeNBT(tag.getCompound("fuel"));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ENERGY) return energyCap.cast();
        if (cap == ForgeCapabilities.ITEM_HANDLER) return itemCap.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCap.invalidate();
        itemCap.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        createCaps();
    }
}
