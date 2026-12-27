package de.reaktor;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class ItemPortScreen extends AbstractContainerScreen<ItemPortMenu> {
    public ItemPortScreen(ItemPortMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x - 1, y - 1, x + imageWidth + 1, y + imageHeight + 1, 0xFF0D1014);
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2A313C);
        g.fill(x, y + 14, x + imageWidth, y + 15, 0xFF46E678);
        for (var slot : menu.slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF0D1014);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF4A5360);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 4, 0xE8EEF4, false);
        g.drawString(font, Component.translatable("reaktor.gui.stock"), 8, 24, 0xB0BAC6, false);
        g.drawString(font, menu.connected() ? Component.translatable("reaktor.gui.connected") : Component.translatable("reaktor.gui.noreactor"), 8, 58,
                menu.connected() ? 0x46E678 : 0xFF6055, false);
        g.drawString(font, Component.translatable("reaktor.gui.incontroller", menu.rods()), 8, 69, 0xE8EEF4, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }
}
