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
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

public class ControllerEntity extends BlockEntity implements MenuProvider {
    static int rodTicks() { return Config.ROD_TICKS.get(); }

    private static class Buffer extends EnergyStorage {
        long sent;
        Buffer(Tier t) { super(t.capacity, 0, t.maxOutput); }
        @Override
        public int extractEnergy(int amount, boolean simulate) {
            int taken = super.extractEnergy(amount, simulate);
            if (!simulate) sent += taken;
            return taken;
        }
        void generate(int fe) { energy = (int) Math.min(capacity, (long) energy + fe); }
        void set(int fe) { energy = fe; }
    }

    private final Tier tier;
    private final Buffer buffer;
    final ItemStackHandler fuel = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return Fuel.percent(stack, tier) > 0; }
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };
    private LazyOptional<Buffer> energyCap;
    private LazyOptional<ItemStackHandler> itemCap;
    private int burn, timer, bonus;
    private int fuelPercent = 100;   // Staerke des brennenden Stabs
    private int heat, cooling = -1, output;   // heat: 0 bis 1000
    private final List<BlockPos> ports = new ArrayList<>();
    private boolean formed, running;
    private boolean auto, paused;
    private int humTimer, alarmTimer;
    private int autoStop = 75, autoStart = 25;   // Grenzen der Automatik in Prozent
    private int needCasing, needCore;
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
                case 15 -> auto ? 1 : 0;
                case 16 -> paused ? 1 : 0;
                case 17 -> needCasing;
                case 18 -> needCore;
                case 19 -> Math.max(0, missing - needCasing - needCore);
                case 20 -> tier.ordinal();
                case 21 -> autoStop;
                case 22 -> autoStart;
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

    private record Scan(BlockPos center, int wrong, int bonus, BlockPos bad, String expected,
                        BlockPos fluidPort, ItemPortEntity itemPort, EnergyPortEntity energyPort,
                        List<BlockPos> monitors, int needCasing, int needCore) {}

    private BlockPos center;            // Mitte der zuletzt erkannten Struktur
    private BlockPos energyPos;
    private final List<BlockPos> monitors = new ArrayList<>();
    private BlockPos bad;               // erster falscher Block
    private String expected = "";

    // Controller in der Mitte der Vorderwand, eine Ebene ueber dem Boden
    private BlockPos defaultCenter() {
        return worldPosition.relative(getBlockState().getValue(ControllerBlock.FACING).getOpposite(), tier.radius)
                .above(tier.radius - 1);
    }

    private boolean isShell(BlockPos p, BlockPos c) {
        int r = tier.radius;
        return Math.abs(p.getX() - c.getX()) == r
                || Math.abs(p.getY() - c.getY()) == r
                || Math.abs(p.getZ() - c.getZ()) == r;
    }

    // Kerne stehen als Saeule in der Mitte, von Ebene 2 bis unter den Deckel
    private boolean isColumn(BlockPos p, BlockPos c) {
        return p.getX() == c.getX() && p.getZ() == c.getZ() && Math.abs(p.getY() - c.getY()) < tier.radius;
    }

    private int countCores(BlockPos c) {
        int n = 0;
        for (int dy = 1 - tier.radius; dy < tier.radius; dy++)
            if (level.getBlockState(c.above(dy)).is(tier.core())) n++;
        return n;
    }

    private Scan scan(BlockPos c, Map<Block, Integer> boosters, int limit) {
        int r = tier.radius, wrong = 0, sum = 0;
        BlockPos firstBad = null, fluidPort = null;
        ItemPortEntity itemPort = null;
        EnergyPortEntity energyPort = null;
        String want = "";
        int needCasing = 0, needCore = 0;
        List<BlockPos> screens = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            if (wrong > limit) break;   // schlechter als der bisher beste
            if (p.equals(worldPosition)) continue;
            BlockState s = level.getBlockState(p);
            String problem = null;
            if (isShell(p, c)) {
                if (s.is(tier.casing()) || s.is(Reaktor.REACTOR_GLASS.get())) continue;
                boolean portLayer = p.getY() > c.getY() - r;   // Ports nie in die unterste Ebene
                if (portLayer && itemPort == null && level.getBlockEntity(p) instanceof ItemPortEntity port) itemPort = port;
                else if (portLayer && energyPort == null && level.getBlockEntity(p) instanceof EnergyPortEntity port) energyPort = port;
                else if (portLayer && fluidPort == null && s.is(Reaktor.FLUID_PORT.get())) fluidPort = p.immutable();
                else if (portLayer && s.is(Reaktor.MONITOR.get())) screens.add(p.immutable());
                else problem = "reaktor.need.casing";
            } else if (isColumn(p, c)) {
                if (!s.is(tier.core())) problem = "reaktor.need.core";
            } else if (boosters.containsKey(s.getBlock())) {
                sum += boosters.get(s.getBlock());
            } else if (!s.isAir()) {
                problem = "reaktor.need.inside";
            }
            if (problem != null) {
                wrong++;
                if (s.canBeReplaced() && problem.equals("reaktor.need.casing")) needCasing++;
                if (s.canBeReplaced() && problem.equals("reaktor.need.core")) needCore++;
                if (firstBad == null) {
                    firstBad = p.immutable();
                    want = problem;
                }
            }
        }
        return new Scan(c.immutable(), wrong, sum, firstBad, want, fluidPort, itemPort, energyPort, screens, needCasing, needCore);
    }

    // Der Controller darf ueberall in der Huelle sitzen, nur nicht in der untersten Ebene
    private Scan findStructure() {
        Map<Block, Integer> boosters = Tags.boosters();
        if (center != null) {
            Scan cached = scan(center, boosters, 0);
            if (cached.wrong() == 0) return cached;
        }
        int r = tier.radius, most = 0;
        List<BlockPos> candidates = new ArrayList<>();
        for (int x = -r; x <= r; x++)
            for (int y = 1 - r; y <= r; y++)
                for (int z = -r; z <= r; z++) {
                    if (Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z))) != r) continue;
                    BlockPos c = worldPosition.offset(-x, -y, -z);
                    int cores = countCores(c);
                    if (cores == 0 || cores < most) continue;
                    if (cores > most) candidates.clear();
                    most = cores;
                    candidates.add(c);
                }
        Scan best = null;
        for (BlockPos c : candidates) {
            Scan s = scan(c, boosters, best == null ? Integer.MAX_VALUE : best.wrong());
            if (best == null || s.wrong() < best.wrong()) best = s;
            if (s.wrong() == 0) break;
        }
        return best != null ? best : scan(defaultCenter(), boosters, Integer.MAX_VALUE);
    }

    private void checkStructure() {
        Scan s = findStructure();
        boolean was = formed;
        if (center != null && !center.equals(s.center())) setCasings(center, false);
        center = s.center();
        formed = s.wrong() == 0;
        missing = Math.min(s.wrong(), 30_000);
        needCasing = s.needCasing();
        needCore = s.needCore();
        bonus = formed ? s.bonus() : 0;
        bad = s.bad();
        expected = s.expected();
        ports.clear();
        if (s.fluidPort() != null) ports.add(s.fluidPort());
        if (s.itemPort() != null) s.itemPort().controller = worldPosition;
        for (BlockPos old : monitors)   // entfernte Monitore zuruecksetzen
            if (!s.monitors().contains(old) && level.getBlockEntity(old) instanceof MonitorEntity m)
                {
                m.show(0, 0, 0, 0, MonitorEntity.BROKEN, 0, 0);
                m.layout(1, 1, true);
                BlockState b = level.getBlockState(old);
                level.setBlock(old, b.setValue(MonitorBlock.FORMED, false), 2);
            }
        monitors.clear();
        monitors.addAll(s.monitors());
        energyPos = null;
        if (s.energyPort() != null) {
            s.energyPort().controller = worldPosition;
            if (formed) energyPos = s.energyPort().getBlockPos();
        }
        setCasings(center, formed);
        if (formed) joinCores();
        layoutMonitors(formed);
        if (getBlockState().getValue(ControllerBlock.FORMED) != formed)
            level.setBlock(worldPosition, getBlockState().setValue(ControllerBlock.FORMED, formed), 3);
        if (formed && !was) announce();
        if (formed != was) setChanged();
    }

    // Benachbarte Bildschirme mit gleicher Blickrichtung werden zu Rechtecken verbunden
    private void layoutMonitors(boolean on) {
        List<BlockPos> open = new ArrayList<>();
        for (BlockPos p : monitors)
            if (level.getBlockState(p).is(Reaktor.MONITOR.get())) open.add(p);
        open.sort(Comparator.<BlockPos>comparingInt(p -> -p.getY())
                .thenComparingInt(p -> along(p, facingOf(p).getCounterClockWise())));
        while (!open.isEmpty()) {
            BlockPos first = open.get(0);
            Direction facing = facingOf(first), right = facing.getCounterClockWise();
            int width = 1, height = 1;
            if (on) {
                while (fits(open, first.relative(right, width), facing)) width++;
                while (rowFits(open, first.below(height), right, width, facing)) height++;
            }
            for (int x = 0; x < width; x++)
                for (int y = 0; y < height; y++) {
                    BlockPos p = first.relative(right, x).below(y);
                    open.remove(p);
                    BlockState s = level.getBlockState(p);
                    BlockState next = s.setValue(MonitorBlock.FORMED, on)
                            .setValue(MonitorBlock.TIER, tier.ordinal())
                            .setValue(MonitorBlock.LEFT, x > 0)
                            .setValue(MonitorBlock.RIGHT, x < width - 1)
                            .setValue(MonitorBlock.UP, y > 0)
                            .setValue(MonitorBlock.DOWN, y < height - 1);
                    if (next != s) level.setBlock(p, next, 2);
                    if (level.getBlockEntity(p) instanceof MonitorEntity m) m.layout(width, height, x == 0 && y == 0);
                }
        }
    }

    private Direction facingOf(BlockPos p) { return level.getBlockState(p).getValue(MonitorBlock.FACING); }

    private static int along(BlockPos p, Direction d) { return p.getX() * d.getStepX() + p.getZ() * d.getStepZ(); }

    private boolean fits(List<BlockPos> open, BlockPos p, Direction facing) {
        return open.contains(p) && facingOf(p) == facing;
    }

    private boolean rowFits(List<BlockPos> open, BlockPos start, Direction right, int width, Direction facing) {
        for (int x = 0; x < width; x++)
            if (!fits(open, start.relative(right, x), facing)) return false;
        return true;
    }

    private void joinCores() {
        for (int dy = 1 - tier.radius; dy < tier.radius; dy++) {
            BlockPos p = center.above(dy);
            BlockState s = level.getBlockState(p);
            if (!s.is(tier.core())) continue;
            BlockState next = s.setValue(CoreBlock.UP, level.getBlockState(p.above()).is(tier.core()))
                    .setValue(CoreBlock.DOWN, level.getBlockState(p.below()).is(tier.core()));
            if (next != s) level.setBlock(p, next, 2);
        }
    }

    private void setCasings(BlockPos c, boolean value) {
        int r = tier.radius;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            if (!isShell(p, c)) continue;
            BlockState s = level.getBlockState(p);
            boolean port = s.getBlock() instanceof PortCasing;
            if (!port && !s.is(tier.casing())) continue;
            BlockState next = s.setValue(CasingBlock.FORMED, value)
                    .setValue(CasingBlock.LIT, value && getBlockState().hasProperty(ControllerBlock.LIT)
                            && getBlockState().getValue(ControllerBlock.LIT))
                    .setValue(CasingBlock.X, p.getX() - c.getX() + r)
                    .setValue(CasingBlock.Y, p.getY() - c.getY() + r)
                    .setValue(CasingBlock.Z, p.getZ() - c.getZ() + r);
            if (port) next = next.setValue(PortCasing.TIER, tier.ordinal());
            if (next.hasProperty(CasingBlock.FACING))
                next = next.setValue(CasingBlock.FACING, getBlockState().getValue(ControllerBlock.FACING));
            if (next != s) level.setBlock(p.immutable(), next, 2);
        }
    }

    void clearCasings() {
        setLamps(false);
        layoutMonitors(false);
        for (BlockPos pos : monitors)
            if (level.getBlockEntity(pos) instanceof MonitorEntity m) m.show(0, 0, 0, 0, MonitorEntity.BROKEN, 0, 0);
        if (center != null) setCasings(center, false);
    }

    private void announce() {
        if (!(level instanceof ServerLevel server)) return;
        int r = tier.radius;
        for (int x = -r; x <= r; x += r)
            for (int y = -r; y <= r; y += r)
                for (int z = -r; z <= r; z += r)
                    server.sendParticles(ParticleTypes.HAPPY_VILLAGER, center.getX() + 0.5 + x * 1.15,
                            center.getY() + 0.5 + y * 1.15, center.getZ() + 0.5 + z * 1.15, 12, 0.3, 0.3, 0.3, 0);
        server.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1f, 1f);
        for (ServerPlayer player : server.players())
            if (player.blockPosition().closerThan(worldPosition, 24))
                player.displayClientMessage(Component.translatable("reaktor.formed").withStyle(net.minecraft.ChatFormatting.GREEN), true);
    }

    // Baut Huelle und Kernsaeule aus dem Inventar des Spielers (Kreativ: gratis)
    void build(ServerPlayer player) {
        checkStructure();
        int r = tier.radius;
        BlockPos c = center;
        Direction facing = getBlockState().getValue(ControllerBlock.FACING);
        BlockPos fluidSpot = c.relative(facing.getOpposite(), r);
        BlockPos itemSpot = c.relative(facing.getClockWise(), r);
        boolean needFluid = ports.isEmpty();
        BlockPos energySpot = c.relative(facing.getCounterClockWise(), r);
        boolean needEnergy = energyPos == null;
        boolean needItem = true;
        boolean needMonitor = monitors.isEmpty();
        BlockPos monitorSpot = c.relative(facing, r).above();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r)))
            if (level.getBlockEntity(p) instanceof ItemPortEntity) needItem = false;
        // Stufe 1: Ports in die hinteren und vorderen Ecksaeulen, damit die Fenster frei bleiben
        if (tier == Tier.BASIC) {
            BlockPos back = c.relative(facing.getOpposite(), r);
            BlockPos front = c.relative(facing, r);
            fluidSpot = back.relative(facing.getClockWise(), r);
            itemSpot = back.relative(facing.getCounterClockWise(), r);
            energySpot = front.relative(facing.getClockWise(), r);
            monitorSpot = front.relative(facing.getCounterClockWise(), r);
        }
        int placed = 0, lacking = 0;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            boolean shell = isShell(p, c);
            if (p.equals(worldPosition) || (!shell && !isColumn(p, c))) continue;
            if (!level.getBlockState(p).canBeReplaced() || !level.mayInteract(player, p)) continue;
            Block block = shell ? tier.casing() : tier.core();
            if (needFluid && p.equals(fluidSpot) && has(player, Reaktor.FLUID_PORT.get())) block = Reaktor.FLUID_PORT.get();
            if (needItem && p.equals(itemSpot) && has(player, Reaktor.ITEM_PORT.get())) block = Reaktor.ITEM_PORT.get();
            if (needEnergy && p.equals(energySpot) && has(player, Reaktor.ENERGY_PORT.get())) block = Reaktor.ENERGY_PORT.get();
            if (needMonitor && p.equals(monitorSpot) && has(player, Reaktor.MONITOR.get())) block = Reaktor.MONITOR.get();
            if (take(player, block)) {
                BlockState placedState = block.defaultBlockState();
                if (block == Reaktor.MONITOR.get()) placedState = placedState.setValue(MonitorBlock.FACING, facing);
                level.setBlockAndUpdate(p.immutable(), placedState);
                placed++;
            } else {
                lacking++;
            }
        }
        player.displayClientMessage(Component.translatable("reaktor.built", placed, lacking), false);
        checkStructure();
        explain(player);
    }

    // Sagt, wo der erste Fehler liegt
    void explain(Player player) {
        if (formed || bad == null) return;
        player.displayClientMessage(Component.translatable("reaktor.error", bad.getX(), bad.getY(), bad.getZ(), Component.translatable(expected)), false);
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

    // Start bleibt immer mindestens 5 % unter Stopp
    void setLimits(int stop, int start) {
        autoStop = Math.max(10, Math.min(100, stop));
        autoStart = Math.max(0, Math.min(autoStop - 5, start));
        setChanged();
    }

    int autoStop() { return autoStop; }
    int autoStart() { return autoStart; }

    // Raeumt den Reaktor zurueck ins Inventar; Verstaerker nur bei vollstaendigem Reaktor
    void dismantle(ServerPlayer player) {
        checkStructure();
        boolean complete = formed;
        if (running) toggle();
        Map<Block, Integer> boosters = Tags.boosters();
        int r = tier.radius, count = 0;
        BlockPos c = center;
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            BlockPos p = pos.immutable();
            if (p.equals(worldPosition)) continue;
            BlockState s = level.getBlockState(p);
            boolean mine;
            if (isShell(p, c))
                mine = s.is(tier.casing()) || s.getBlock() instanceof PortCasing || s.is(Reaktor.MONITOR.get());
            else if (isColumn(p, c)) mine = s.is(tier.core());
            else mine = complete && boosters.containsKey(s.getBlock());
            if (!mine || !level.mayInteract(player, p)) continue;
            ItemStack item = new ItemStack(s.getBlock());
            if (!level.removeBlock(p, false)) continue;
            if (!player.getAbilities().instabuild) player.getInventory().placeItemBackInInventory(item);
            count++;
        }
        player.displayClientMessage(Component.translatable("reaktor.dismantled", count), false);
        checkStructure();
    }

    // fuer ComputerCraft
    boolean isFormed() { return formed; }
    boolean isRunning() { return running; }
    boolean isAuto() { return auto; }
    int production() { return output; }
    int stored() { return buffer.getEnergyStored(); }
    int capacity() { return tier.capacity; }
    int heatPercent() { return heat / 10; }
    int bonusPercent() { return bonus; }
    int rodCount() { return fuel.getStackInSlot(0).getCount(); }
    int coolantAmount() { return port() == null ? 0 : port().tank.getFluidAmount(); }

    void toggleAuto() {
        auto = !auto;
        setChanged();
    }

    void writeInfo(CompoundTag tag) {
        tag.putInt("made", output);
        tag.putInt("heat", heat / 10);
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
        // Automatik: ab 75 % aus, ab 25 % wieder an
        long stored = buffer.getEnergyStored();
        if (!auto || stored <= (long) tier.capacity * autoStart / 100) paused = false;
        else if (stored >= (long) tier.capacity * autoStop / 100) paused = true;
        output = 0;
        cooling = -1;
        if (running && !paused && formed && !level.hasNeighborSignal(worldPosition) && buffer.getEnergyStored() < tier.capacity
                && (burn > 0 || Fuel.percent(fuel.getStackInSlot(0), tier) > 0)) {
            if (burn == 0) {
                fuelPercent = Fuel.percent(fuel.extractItem(0, 1, false), tier);
                burn = rodTicks();
            }
            burn--;
            cooling = cool();
            heat = cooling >= 0 ? Math.max(0, heat - 5) : Math.min(1000, heat + 2);
            // Restwaerme senkt die Leistung, bis zu 50 Prozentpunkte
            int factor = (cooling >= 0 ? Config.cooling(cooling) : 100) - heat / 20;
            output = (int) Math.min(Integer.MAX_VALUE, (long) tier.basePower() * (100 + bonus) / 100 * factor / 100 * fuelPercent / 100);
            if (auto) output = (int) Math.min(output, Math.max(0, (long) tier.capacity * autoStop / 100 - stored));
            buffer.generate(output);
            setChanged();
        } else if (heat > 0) {
            heat = Math.max(0, heat - 2);
        }
        boolean lit = output > 0;
        if (getBlockState().getValue(ControllerBlock.LIT) != lit) {
            level.setBlock(worldPosition, getBlockState().setValue(ControllerBlock.LIT, lit), 3);
            if (center != null) setCasings(center, formed);
            if (Config.SOUNDS.get())
                level.playSound(null, worldPosition, lit ? Reaktor.START.get() : Reaktor.STOP.get(), SoundSource.BLOCKS, 1f, 1f);
            humTimer = 40;   // Brummen setzt ein, waehrend der Start ausklingt
        }
        if (lit) effects();
        warn();
        pushEnergy();
        if (timer % 10 == 0) updateMonitors();
        buffer.sent = 0;
    }

    // Ab 80 % Hitze: Warnton und blinkende Rundumleuchten
    private void warn() {
        boolean alarm = formed && heat >= 800;
        if (alarm && Config.SOUNDS.get() && alarmTimer-- <= 0) {
            level.playSound(null, worldPosition, Reaktor.ALARM.get(), SoundSource.BLOCKS, 1f, 1f);
            alarmTimer = 59;
        }
        if (!alarm) alarmTimer = 0;
        long time = level.getGameTime();
        if (time % 10 == 0) setLamps(alarm && time / 10 % 2 == 0);
    }

    // Leuchten an allen Aussenseiten, aber nicht unten und nicht an der untersten Ebene
    private void setLamps(boolean on) {
        if (center == null) return;
        int r = tier.radius;
        for (Direction side : Direction.values()) {
            if (side == Direction.DOWN) continue;
            for (int a = -r; a <= r; a++)
                for (int b = -r; b <= r; b++) {
                    BlockPos p;
                    if (side == Direction.UP) p = center.offset(a, r + 1, b);
                    else if (b == -r) continue;   // unterste Ebene
                    else p = center.relative(side, r + 1).relative(side.getClockWise(), a).above(b);
                    BlockState s = level.getBlockState(p);
                    if (s.is(Reaktor.WARN_LAMP.get()) && s.getValue(WarnLampBlock.FACING) == side
                            && s.getValue(WarnLampBlock.LIT) != on)
                        level.setBlock(p, s.setValue(WarnLampBlock.LIT, on), 3);
                }
        }
    }

    // Dampf, Funken und Brummen
    private void effects() {
        if (!(level instanceof ServerLevel server) || center == null) return;
        int r = tier.radius;
        long time = level.getGameTime();
        if (Config.PARTICLES.get() && time % 8 == 0) {
            server.sendParticles(ParticleTypes.CLOUD, center.getX() + 0.5, center.getY() + r + 1.1,
                    center.getZ() + 0.5, 3, r * 0.4, 0.1, r * 0.4, 0.01);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.getX() + 0.5, center.getY() + r + 1.0,
                    center.getZ() + 0.5, 4, r * 0.7, 0.05, r * 0.7, 0.02);
        }
        if (Config.SOUNDS.get()) {
            if (humTimer-- <= 0) {
                server.playSound(null, center, Reaktor.HUM.get(), SoundSource.BLOCKS, 0.7f, 1f);
                humTimer = 59;   // alle 3 Sekunden, die Stuecke blenden ineinander
            }
        }
    }

    private void updateMonitors() {
        int state = !formed ? MonitorEntity.BROKEN : !running ? MonitorEntity.OFF : paused ? MonitorEntity.PAUSED
                : output > 0 ? MonitorEntity.ACTIVE : MonitorEntity.WAITING;
        for (BlockPos pos : monitors)
            if (level.getBlockEntity(pos) instanceof MonitorEntity m)
                m.show(output, (int) Math.min(Integer.MAX_VALUE, buffer.sent), buffer.getEnergyStored(), tier.capacity, state,
                        heat / 10, cooling >= 0 ? Config.cooling(cooling) : 0);
    }

    private PortEntity port() {
        return formed && !ports.isEmpty() && level.getBlockEntity(ports.get(0)) instanceof PortEntity p ? p : null;
    }

    // Nimmt das beste Kuehlmittel aus dem Fluid-Port
    private int cool() {
        for (int quality = Config.COOLING.length - 1; quality >= 0; quality--) {
            for (BlockPos pos : ports) {
                int use = Math.max(1, tier.coolantUse() / (quality + 1));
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

    IEnergyStorage energy() { return buffer; }

    private void pushEnergy() {
        int[] budget = { tier.maxOutput };
        pushFrom(worldPosition, budget);
        if (energyPos != null && level.getBlockEntity(energyPos) instanceof EnergyPortEntity)
            pushFrom(energyPos, budget);
    }

    private void pushFrom(BlockPos from, int[] budget) {
        for (Direction dir : Direction.values()) {
            BlockEntity other = level.getBlockEntity(from.relative(dir));
            if (other == null || other == this || other instanceof EnergyPortEntity) continue;
            other.getCapability(ForgeCapabilities.ENERGY, dir.getOpposite()).ifPresent(target -> {
                int offer = Math.min(budget[0], buffer.getEnergyStored());
                int taken = target.receiveEnergy(offer, false);
                if (taken > 0) {
                    budget[0] -= taken;
                    buffer.set(buffer.getEnergyStored() - taken);
                    buffer.sent += taken;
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
        tag.putInt("fuelPercent", fuelPercent);
        tag.putBoolean("running", running);
        tag.putBoolean("auto", auto);
        tag.putInt("autoStop", autoStop);
        tag.putInt("autoStart", autoStart);
        tag.putBoolean("paused", paused);
        tag.putBoolean("formed", formed);
        if (center != null) tag.putLong("center", center.asLong());
        tag.put("fuel", fuel.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        buffer.set(tag.getInt("energy"));
        burn = tag.getInt("burn");
        heat = tag.getInt("heat");
        if (tag.contains("fuelPercent")) fuelPercent = tag.getInt("fuelPercent");
        running = tag.getBoolean("running");
        auto = tag.getBoolean("auto");
        if (tag.contains("autoStop")) {
            autoStop = tag.getInt("autoStop");
            autoStart = tag.getInt("autoStart");
        }
        paused = tag.getBoolean("paused");
        formed = tag.getBoolean("formed");
        if (tag.contains("center")) center = BlockPos.of(tag.getLong("center"));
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
