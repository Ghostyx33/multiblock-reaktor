package de.reaktor;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Reaktor.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(Reaktor.MENU.get(), ReactorScreen::new);
            MenuScreens.register(Reaktor.PORT_MENU.get(), ItemPortScreen::new);
        });
    }

    @SubscribeEvent
    public static void renderers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Reaktor.MONITOR_ENTITY.get(), MonitorRenderer::new);
    }

    private static ResourceLocation oreModel(String ore, int mask) {
        return new ResourceLocation(Reaktor.ID, "block/ore/" + ore + "_" + mask);
    }

    @SubscribeEvent
    public static void extraModels(ModelEvent.RegisterAdditional event) {
        for (String ore : new String[] { "uranit_ore", "deepslate_uranit_ore" })
            for (int mask = 0; mask < 16; mask++) event.register(oreModel(ore, mask));
    }

    @SubscribeEvent
    public static void connectOres(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        for (var block : java.util.List.of(Reaktor.URANIT_ORE, Reaktor.DEEPSLATE_URANIT_ORE)) {
            String name = block.getId().getPath();
            BakedModel[] variants = new BakedModel[16];
            for (int mask = 0; mask < 16; mask++) variants[mask] = models.get(oreModel(name, mask));
            for (var state : block.get().getStateDefinition().getPossibleStates()) {
                var key = BlockModelShaper.stateToModelLocation(state);
                models.put(key, new ConnectedOreModel(models.get(key), variants));
            }
        }
    }
}
