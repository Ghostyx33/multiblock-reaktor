package de.reaktor;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class ReactorScreen extends AbstractContainerScreen<ReactorMenu> {
    public ReactorScreen(ReactorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2B2F36);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFC6C6C6);
        for (var slot : menu.slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF555555);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF8B8B8B);
        }
        // Energiebalken
        g.fill(x + 151, y + 15, x + 167, y + 73, 0xFF222222);
        int height = menu.capacity() == 0 ? 0 : (int) (56L * menu.energy() / menu.capacity());
        g.fill(x + 152, y + 72 - height, x + 166, y + 72, 0xFFE03A2F);
        // Tank nur mit Fluid-Port
        if (menu.tankAmount() >= 0) {
            g.fill(x + 10, y + 15, x + 26, y + 73, 0xFF222222);
            int level = 56 * menu.tankAmount() / 16_000;
            int[] colors = { 0xFF2F6FE0, 0xFFE0B030, 0xFF70E8F0 };
            if (menu.tankQuality() >= 0)
                g.fill(x + 11, y + 72 - level, x + 25, y + 72, colors[menu.tankQuality()]);
        }
        // Abbrand des aktuellen Brennstabs
        g.fill(x + 36, y + 58, x + 68, y + 63, 0xFF222222);
        int width = 30 * menu.burn() / ControllerEntity.TICKS_PER_ROD;
        g.fill(x + 37, y + 59, x + 37 + width, y + 62, 0xFF5CE65C);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        g.drawString(font, menu.formed() ? "Aktiv" : "Unvollst.", 74, 17, menu.formed() ? 0x207020 : 0xA02020, false);
        g.drawString(font, menu.power() + " FE/t", 74, 28, 0x404040, false);
        g.drawString(font, "Bonus +" + menu.bonus() + "%", 74, 39, 0x404040, false);
        g.drawString(font, "Hitze " + menu.heat() + "%", 74, 50, menu.heat() > 50 ? 0xA02020 : 0x404040, false);
        String[] names = { "Normal", "Gut", "Extrem" };
        if (menu.tankAmount() >= 0)
            g.drawString(font, "K\u00fchl: " + (menu.cooling() < 0 ? "-" : names[menu.cooling()]), 74, 61, 0x205080, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        if (menu.tankAmount() >= 0 && isHovering(10, 15, 16, 58, mouseX, mouseY)) {
            g.renderTooltip(font, Component.literal(menu.tankAmount() + " / 16000 mB"), mouseX, mouseY);
        }
        if (isHovering(151, 15, 16, 58, mouseX, mouseY)) {
            g.renderTooltip(font, Component.literal(menu.energy() + " / " + menu.capacity() + " FE"), mouseX, mouseY);
        }
    }
}
