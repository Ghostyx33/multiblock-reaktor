package de.reaktor;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

// Zeigt die Werte beim Anschauen des Controllers (nur wenn Jade installiert ist)
@WailaPlugin
public class JadeSupport implements IWailaPlugin {
    private static final Provider PROVIDER = new Provider();

    @Override
    public void register(IWailaCommonRegistration r) {
        r.registerBlockDataProvider(PROVIDER, ControllerEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration r) {
        r.registerBlockComponent(PROVIDER, ControllerBlock.class);
    }

    private static class Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof ControllerEntity c) c.writeInfo(tag);
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag tag = accessor.getServerData();
            if (!tag.contains("made")) return;
            tooltip.add(Component.translatable("reaktor.screen.made").append(": " + tag.getInt("made") + " FE/t"));
            tooltip.add(Component.translatable("reaktor.gui.heat", tag.getInt("heat")));
        }

        @Override
        public ResourceLocation getUid() { return new ResourceLocation(Reaktor.ID, "reactor"); }
    }
}
