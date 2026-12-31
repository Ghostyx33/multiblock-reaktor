package de.reaktor;

import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;
import java.util.function.Supplier;

@Mod(Reaktor.ID)
public class Reaktor {
    public static final String ID = "reaktor";
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);
    static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ID);

    static final RegistryObject<Block> CASING = block("casing", () -> new OpenCasingBlock(props()
            .lightLevel(s -> s.getValue(CasingBlock.FORMED) && s.getValue(CasingBlock.LIT) ? 8 : 0)));
    static final RegistryObject<Block> CORE = block("core", () -> new CoreBlock(props().lightLevel(s -> 15).noOcclusion()));
    static final RegistryObject<Block> CONTROLLER = block("controller", () -> new ControllerBlock(props().lightLevel(st -> st.getValue(ControllerBlock.LIT) ? 10 : 0), Tier.BASIC));
    static final RegistryObject<Block> CASING2 = block("casing2", () -> new CasingBlock(props()));
    static final RegistryObject<Block> CORE2 = block("core2", () -> new CoreBlock(props().lightLevel(s -> 15).noOcclusion()));
    static final RegistryObject<Block> CONTROLLER2 = block("controller2", () -> new ControllerBlock(props().lightLevel(st -> st.getValue(ControllerBlock.LIT) ? 10 : 0), Tier.ADVANCED));
    static final RegistryObject<Block> CASING3 = block("casing3", () -> new CasingBlock(props()));
    static final RegistryObject<Block> CORE3 = block("core3", () -> new CoreBlock(props().lightLevel(s -> 15).noOcclusion()));
    static final RegistryObject<Block> CONTROLLER3 = block("controller3", () -> new ControllerBlock(props().lightLevel(st -> st.getValue(ControllerBlock.LIT) ? 10 : 0), Tier.ULTIMATE));
    static final RegistryObject<Block> CASING4 = block("casing4", () -> new CasingBlock(props()));
    static final RegistryObject<Block> CORE4 = block("core4", () -> new CoreBlock(props().lightLevel(s -> 15).noOcclusion()));
    static final RegistryObject<Block> CONTROLLER4 = block("controller4", () -> new ControllerBlock(props().lightLevel(st -> st.getValue(ControllerBlock.LIT) ? 10 : 0), Tier.OMEGA));
    static final RegistryObject<Block> GRAPHITE = block("graphite", () -> new Block(props()));
    static final RegistryObject<Block> REFLECTOR = block("reflector", () -> new Block(props()));
    static final RegistryObject<Block> FLUID_PORT = block("fluid_port", () -> new PortBlock(props()));
    static final RegistryObject<Block> ITEM_PORT = block("item_port", () -> new ItemPortBlock(props()));
    static final RegistryObject<Block> ENERGY_PORT = block("energy_port", () -> new EnergyPortBlock(props()));
    static final RegistryObject<Block> MONITOR = block("monitor", () -> new MonitorBlock(props()));
    static final RegistryObject<Block> REACTOR_GLASS = block("reactor_glass", () -> new ReactorGlass(
            BlockBehaviour.Properties.of().strength(2.0f, 9.0f).sound(SoundType.GLASS).noOcclusion()));
    static final RegistryObject<Block> WARN_LAMP = block("warn_lamp", () -> new WarnLampBlock(BlockBehaviour.Properties.of()
            .strength(2.0f, 6.0f).sound(SoundType.METAL).noOcclusion()
            .lightLevel(s -> s.getValue(WarnLampBlock.LIT) ? 14 : 0)));
    static final RegistryObject<Block> URANIT_ORE = block("uranit_ore", () -> new DropExperienceBlock(ore(3.0f), UniformInt.of(2, 5)));
    static final RegistryObject<Block> DEEPSLATE_URANIT_ORE = block("deepslate_uranit_ore", () -> new DropExperienceBlock(ore(4.5f), UniformInt.of(2, 5)));
    static final RegistryObject<Block> URANIT_BLOCK = block("uranit_block", () -> new Block(props().requiresCorrectToolForDrops()));
    static final RegistryObject<Item> RAW_URANIT = ITEMS.register("raw_uranit", () -> new Item(new Item.Properties()));
    static final RegistryObject<Item> URANIT_INGOT = ITEMS.register("uranit_ingot", () -> new Item(new Item.Properties()));
    static final RegistryObject<Item> HANDBUCH = ITEMS.register("handbuch", () -> new GuideItem(new Item.Properties().stacksTo(1)));
    static final RegistryObject<Item> FUEL_ROD = ITEMS.register("fuel_rod", () -> new Item(new Item.Properties()));

    static final RegistryObject<Item> FUEL_ROD2 = ITEMS.register("fuel_rod2", () -> new Item(new Item.Properties()));
    static final RegistryObject<Item> FUEL_ROD3 = ITEMS.register("fuel_rod3", () -> new Item(new Item.Properties()));

    static final RegistryObject<BlockEntityType<ControllerEntity>> CONTROLLER_ENTITY = ENTITIES.register("controller",
            () -> BlockEntityType.Builder.of(ControllerEntity::new,
                    CONTROLLER.get(), CONTROLLER2.get(), CONTROLLER3.get(), CONTROLLER4.get()).build(null));

    static final RegistryObject<BlockEntityType<PortEntity>> PORT_ENTITY = ENTITIES.register("fluid_port",
            () -> BlockEntityType.Builder.of(PortEntity::new, FLUID_PORT.get()).build(null));

    static final RegistryObject<BlockEntityType<ItemPortEntity>> ITEM_PORT_ENTITY = ENTITIES.register("item_port",
            () -> BlockEntityType.Builder.of(ItemPortEntity::new, ITEM_PORT.get()).build(null));

    static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);
    static final RegistryObject<SoundEvent> HUM = sound("hum"), START = sound("start"), STOP = sound("stop"),
            ALARM = sound("alarm");
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    static final RegistryObject<CreativeModeTab> TAB = TABS.register("reaktor", () -> CreativeModeTab.builder()
            .title(Component.translatable("reaktor.tab"))
            .icon(() -> new ItemStack(CONTROLLER4.get()))
            .displayItems((params, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get())))
            .build());

    static final RegistryObject<BlockEntityType<EnergyPortEntity>> ENERGY_PORT_ENTITY = ENTITIES.register("energy_port",
            () -> BlockEntityType.Builder.of(EnergyPortEntity::new, ENERGY_PORT.get()).build(null));

    static final RegistryObject<BlockEntityType<MonitorEntity>> MONITOR_ENTITY = ENTITIES.register("monitor",
            () -> BlockEntityType.Builder.of(MonitorEntity::new, MONITOR.get()).build(null));

    static final RegistryObject<MenuType<ItemPortMenu>> PORT_MENU = MENUS.register("item_port",
            () -> IForgeMenuType.create((id, inv, buf) -> new ItemPortMenu(id, inv)));

    static final RegistryObject<MenuType<ReactorMenu>> MENU = MENUS.register("reactor",
            () -> IForgeMenuType.create((id, inv, buf) -> new ReactorMenu(id, inv)));

    public Reaktor() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        SOUND_EVENTS.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> {
            if (ModList.get().isLoaded("computercraft")) e.enqueueWork(() -> ComputerSupport.register());
        });
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> Tags.reset());
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ID, name)));
    }

    private static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.of().strength(3.0f, 9.0f).sound(SoundType.METAL);
    }

    private static BlockBehaviour.Properties ore(float strength) {
        return BlockBehaviour.Properties.of().strength(strength, 3.0f).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> supplier) {
        RegistryObject<Block> block = BLOCKS.register(name, supplier);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }
}
