package de.reaktor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import java.util.List;

public class GuideScreen extends Screen {
    private record Chapter(String title, ItemLike icon, String text) {}

    private final List<Chapter> chapters = List.of(
        new Chapter("Start", Reaktor.URANIT_INGOT.get(),
            "Uranit findest du zwischen H\u00f6he -64 und 32 (Eisenspitzhacke, neue Chunks).\n\nBrenne Roh-Uranit zu Barren. Daraus baust du Geh\u00e4use, Kern, Controller und Brennst\u00e4be."),
        new Chapter("Aufbau", Reaktor.CONTROLLER.get(),
            "H\u00fclle aus Geh\u00e4usen, Kern genau in die Mitte, Controller mittig in eine Seitenwand, Front nach au\u00dfen.\n\nKnopf 'Bauen': setzt H\u00fclle und Kern aus deinem Inventar, auch Ports.\n\nKnopf 'Start': schaltet den Reaktor ein."),
        new Chapter("Stufen", Reaktor.CONTROLLER4.get(),
            "Normal 5x5x5: 200 FE/t\nElite 7x7x7: 2.000 FE/t\nUltimate 7x7x7: 20.000 FE/t\nOmega 9x9x9: 200.000 FE/t\n\nJede Stufe braucht die Teile der vorherigen."),
        new Chapter("Brennstoff", Reaktor.ITEM_PORT.get(),
            "1 Brennstab h\u00e4lt 60 Sekunden.\n\nEin Item-Port ersetzt 1 Geh\u00e4use. Er hat 9 Pl\u00e4tze und f\u00fcllt den Controller nach, auch per Trichter oder Rohr."),
        new Chapter("K\u00fchlung", Reaktor.FLUID_PORT.get(),
            "1 Fluid-Port mit 16.000 mB.\n\nWasser 100 %\nNatrium 130 %\nCryotheum 160 %\n\nBessere K\u00fchlmittel werden sparsamer verbraucht. Ohne K\u00fchlung sinkt die Leistung bis 50 %."),
        new Chapter("Verst\u00e4rker", Reaktor.REFLECTOR.get(),
            "Innen platzieren.\n\nKupfer +3 %, Eisen +4 %\nGraphit +6 %, Gold +8 %\nBlaueis +10 %, Smaragd +12 %\nDiamant +14 %, Reflektor +16 %\nUranit +18 %, Netherit +25 %\n\nAlle Werte zeigt JEI."));
    private int page;
    private int left, top;

    private GuideScreen() { super(Component.literal("Reaktor-Handbuch")); }

    static void open() { Minecraft.getInstance().setScreen(new GuideScreen()); }

    @Override
    protected void init() {
        left = (width - 280) / 2;
        top = (height - 190) / 2;
        for (int i = 0; i < chapters.size(); i++) {
            int index = i;
            addRenderableWidget(Button.builder(Component.literal(chapters.get(i).title()), b -> page = index)
                    .bounds(left + 8, top + 30 + i * 24, 76, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.fill(left - 2, top - 2, left + 282, top + 192, 0xFF0D1014);
        g.fill(left, top, left + 280, top + 190, 0xFF2A313C);
        g.fill(left, top, left + 280, top + 22, 0xFF1B2028);
        g.fill(left, top + 22, left + 280, top + 24, 0xFF46E678);
        g.fill(left + 90, top + 30, left + 274, top + 184, 0xFFE9E2CC);
        g.drawString(font, title, left + 8, top + 8, 0x46E678, false);
        Chapter c = chapters.get(page);
        g.renderItem(new ItemStack(c.icon()), left + 96, top + 35);
        g.drawString(font, c.title(), left + 118, top + 39, 0x1B4D2A, false);
        g.drawWordWrap(font, Component.literal(c.text()), left + 96, top + 56, 174, 0x302A20);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
