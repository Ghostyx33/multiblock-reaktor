package de.reaktor;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.Locale;

public class ReactorScreen extends AbstractContainerScreen<ReactorMenu> {
    private static final int[] COOLANT_COLOR = { 0xFF2F7FE8, 0xFFE8B030, 0xFF78ECF4 };

    public ReactorScreen(ReactorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageHeight = 206;
        inventoryLabelY = 112;
    }

    private Button toggle, autoButton;
    private final int[] history = new int[30];   // Stromverlauf, je Wert eine halbe Sekunde
    private int ticks;

    @Override
    protected void init() {
        super.init();
        autoButton = addRenderableWidget(Button.builder(Component.translatable("reaktor.gui.auto_off"), b -> press(2))
                .bounds(leftPos - 62, topPos + 22, 56, 20)
                .tooltip(Tooltip.create(Component.translatable("reaktor.gui.auto_tip"))).build());
        toggle = addRenderableWidget(Button.builder(Component.translatable("reaktor.gui.start"), b -> press(0))
                .bounds(leftPos + 8, topPos + 90, 78, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("reaktor.gui.build"), b -> press(1))
                .bounds(leftPos + 90, topPos + 90, 78, 20).build());
    }

    private void press(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (ticks++ % 10 != 0) return;
        System.arraycopy(history, 1, history, 0, history.length - 1);
        history[history.length - 1] = menu.power();
    }

    private void chart(GuiGraphics g, int x, int y) {
        box(g, x, y, 68, 56, 0xFF2A313C);
        box(g, x + 3, y + 13, 60, 39, 0xFF10161D);
        int max = 1;
        for (int v : history) max = Math.max(max, v);
        for (int i = 0; i < history.length; i++) {
            int h = (int) (37L * history[i] / max);
            g.fill(x + 3 + i * 2, y + 52 - h, x + 5 + i * 2, y + 52, 0xFF2E9E5B);
            if (h > 0) g.fill(x + 3 + i * 2, y + 52 - h, x + 5 + i * 2, y + 53 - h, 0xFF8CFFB0);
        }
        g.drawString(font, "FE/t", x + 4, y + 3, 0xB0BAC6, false);
    }

    private void box(GuiGraphics g, int x, int y, int w, int h, int fill) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF0D1014);
        g.fill(x, y, x + w, y + h, fill);
    }

    private void bar(GuiGraphics g, int x, int y, long value, long max, int color) {
        box(g, x, y, 14, 62, 0xFF1B2028);
        int h = max <= 0 ? 0 : (int) (62 * value / max);
        g.fill(x, y + 62 - h, x + 14, y + 62, color);
        g.fill(x + 1, y + 62 - h, x + 4, y + 62, 0x50FFFFFF);
        for (int i = 1; i < 4; i++) g.fill(x + 9, y + i * 15, x + 14, y + i * 15 + 1, 0x80FFFFFF);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        box(g, x - 66, y + 18, 66, 28, 0xFF2A313C);   // Lasche fuer den Auto-Knopf
        chart(g, x + imageWidth + 1, y + 18);
        box(g, x, y, imageWidth, imageHeight, 0xFF2A313C);
        g.fill(x, y, x + imageWidth, y + 14, 0xFF1B2028);
        g.fill(x, y + 14, x + imageWidth, y + 15, 0xFF46E678);
        for (var slot : menu.slots) box(g, x + slot.x, y + slot.y, 16, 16, 0xFF4A5360);

        if (menu.tankAmount() >= 0)
            bar(g, x + 10, y + 22, menu.tankAmount(), 16_000,
                    menu.tankQuality() < 0 ? 0 : COOLANT_COLOR[menu.tankQuality()]);
        bar(g, x + 152, y + 22, menu.energy(), menu.capacity(), 0xFFE8463A);

        // Abbrand des Brennstabs
        box(g, x + 32, y + 54, 32, 5, 0xFF1B2028);
        g.fill(x + 32, y + 54, x + 32 + 32 * menu.burn() / ControllerEntity.rodTicks(), y + 59, 0xFF46E678);

        // Anzeige mit Hitzebalken
        box(g, x + 69, y + 20, 78, 66, 0xFF10161D);
        box(g, x + 73, y + 76, 70, 5, 0xFF252D38);
        g.fill(x + 73, y + 76, x + 73 + 70 * menu.heat() / 100, y + 81, menu.heat() > 50 ? 0xFFE8463A : 0xFFE8A030);
    }

    private static String compact(int v) {
        if (v >= 1_000_000) return String.format(Locale.GERMANY, "%.1f M", v / 1_000_000.0);
        if (v >= 10_000) return String.format(Locale.GERMANY, "%.1f k", v / 1_000.0);
        return String.valueOf(v);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 4, 0xE8EEF4, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0xB0BAC6, false);
        Component state = !menu.formed() ? Component.translatable("reaktor.gui.missing", menu.missing()) : !menu.running() ? Component.translatable("reaktor.gui.off")
                : menu.paused() ? Component.translatable("reaktor.gui.paused")
                : menu.power() > 0 ? Component.translatable("reaktor.gui.active") : Component.translatable("reaktor.gui.waiting");
        int color = !menu.formed() ? 0xFF6055 : menu.power() > 0 ? 0x46E678 : 0xE8C040;
        g.drawString(font, state, 73, 23, color, false);
        g.drawString(font, compact(menu.power()) + " FE/t", 73, 34, 0xE8EEF4, false);
        g.drawString(font, "Bonus +" + menu.bonus() + "%", 73, 45, 0x9AD8FF, false);
        // Zeigt den Tankinhalt an, auch wenn der Reaktor gerade steht
        Component cool;
        if (menu.tankAmount() < 0) cool = Component.translatable("reaktor.gui.noport");
        else if (menu.tankAmount() == 0 || menu.tankQuality() < 0) cool = Component.translatable("reaktor.gui.empty");
        else if (menu.cooling() >= 0) cool = Component.translatable("reaktor.gui.cooling", Config.cooling(menu.cooling()));
        else if (menu.power() > 0) cool = Component.translatable("reaktor.gui.low");      // laeuft, aber zu wenig im Tank
        else cool = Component.translatable("reaktor.gui.ready", Config.cooling(menu.tankQuality()));
        g.drawString(font, cool, 73, 56, 0x9AD8FF, false);
        g.drawString(font, Component.translatable("reaktor.gui.heat", menu.heat()), 73, 66, 0xB0BAC6, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        autoButton.setMessage(Component.translatable(menu.auto() ? "reaktor.gui.auto_on" : "reaktor.gui.auto_off")
                .withStyle(menu.auto() ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.GRAY));
        toggle.setMessage(menu.running() ? Component.translatable("reaktor.gui.stop") : Component.translatable("reaktor.gui.start"));
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        if (isHovering(152, 22, 14, 62, mouseX, mouseY))
            g.renderTooltip(font, Component.literal(menu.energy() + " / " + menu.capacity() + " FE"), mouseX, mouseY);
        if (menu.tankAmount() >= 0 && isHovering(10, 22, 14, 62, mouseX, mouseY))
            g.renderTooltip(font, Component.literal(menu.tankAmount() + " / 16000 mB"), mouseX, mouseY);
    }
}
