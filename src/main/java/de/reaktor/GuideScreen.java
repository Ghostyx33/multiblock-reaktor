package de.reaktor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.ItemLike;
import java.util.ArrayList;
import java.util.List;

// Aufgeschlagenes Buch: links Text, rechts Bild, Rezept oder Liste
public class GuideScreen extends Screen {
    private interface Visual { void draw(GuiGraphics g, int x, int y); }
    private record Spread(int chapter, String title, String text, Visual visual) {}
    private record Chapter(String name, ItemLike icon) {}

    private final List<Chapter> chapters = new ArrayList<>();
    private final List<Spread> spreads = new ArrayList<>();
    private ItemStack hovered = ItemStack.EMPTY;
    private int page, left, top, mx, my;

    private GuideScreen() {
        super(Component.literal("Reaktor-Handbuch"));
        chapter("Willkommen", Reaktor.HANDBUCH.get());
        add("Willkommen", "Dieses Buch erkl\u00e4rt den Multiblock-Reaktor.\n\nOben w\u00e4hlst du ein Kapitel, unten bl\u00e4tterst du um.\n\nFahre \u00fcber ein Bild, um den Namen zu sehen.", recipe("handbuch"));
        chapter("Uranit", Reaktor.URANIT_INGOT.get());
        add("Uranit finden", "H\u00f6he -64 bis 32.\nDu brauchst mindestens eine Eisenspitzhacke.\n\nNur in neu erzeugten Chunks!\n\nRoh-Uranit im Ofen oder Schmelzofen zu Barren brennen.", recipe("fuel_rod"));
        chapter("Aufbau", Reaktor.CASING.get());
        add("Aufbau 5x5x5", "H\u00fclle: Geh\u00e4use.\n\nKerne: S\u00e4ule genau in der Mitte, Ebene 2 bis 4.\n\nController: \u00fcberall in der H\u00fclle, nur nicht ganz unten.\n\nRest innen: Luft oder Verst\u00e4rker.", this::layers);
        add("Schritt f\u00fcr Schritt", "1. Boden 5x5 legen.\n2. W\u00e4nde hochziehen.\n3. Drei Kerne in der Mitte stapeln.\n4. Controller und Ports einsetzen.\n5. Verst\u00e4rker f\u00fcllen.\n6. Deckel schlie\u00dfen.\n\nFertig: Funken, Ton, und die H\u00fclle leuchtet.", this::layers);
        add("Selbstbau", "Geh\u00e4use auf den Boden setzen, Controller obendrauf. Dann 'Bauen' dr\u00fccken.\n\nEr nimmt Bl\u00f6cke aus deinem Inventar.\n\nFehlt etwas, nennt der Chat die Position.", recipe("controller"));
        chapter("Stufen", Reaktor.CONTROLLER4.get());
        add("Vier Stufen", "Normal 5x5x5\n3 Kerne, 200 FE/t\n\nElite 7x7x7\n5 Kerne, 2.000 FE/t\n\nUltimate 7x7x7\n5 Kerne, 20.000 FE/t\n\nOmega 9x9x9\n7 Kerne, 200.000 FE/t", recipe("controller2"));
        add("Ultimate & Omega", "Jede Stufe braucht Controller, Kern und Geh\u00e4use der Stufe davor.\n\nMische keine Stufen in einem Reaktor.", recipe("controller4"));
        chapter("Bedienung", Reaktor.FUEL_ROD.get());
        add("Start & Brennstoff", "Brennstab in den Controller legen und 'Start' dr\u00fccken.\n\n1 Stab h\u00e4lt 60 Sekunden.\n\nStromkabel direkt an den Controller anschlie\u00dfen.", recipe("fuel_rod"));
        add("Item-Port", "Ersetzt 1 Geh\u00e4use.\n\nNicht in die unterste Ebene!\n9 Pl\u00e4tze Vorrat, f\u00fcllt den Controller von selbst nach.\n\nTrichter und Rohre gehen auch.", recipe("item_port"));
        chapter("K\u00fchlung", Reaktor.FLUID_PORT.get());
        add("Fluid-Port", "Ersetzt 1 Geh\u00e4use.\nTank: 16.000 mB.\nNicht ganz unten!\n\nWasser: 100 %\nNatrium: 130 %\nCryotheum: 160 %\n\nOhne K\u00fchlung sinkt die Leistung auf 50 %.", recipe("fluid_port"));
        chapter("Verst\u00e4rker", Reaktor.REFLECTOR.get());
        List<ItemStack> stacks = new ArrayList<>();
        List<Integer> values = new ArrayList<>();
        Tags.boosters().forEach((b, v) -> { stacks.add(new ItemStack(b)); values.add(v); });
        for (int start = 0; start < stacks.size(); start += 16) {
            int from = start;
            add("Verst\u00e4rker", "Jeder Block innen erh\u00f6ht den Strom um seinen Wert.\n\nDie Werte addieren sich. Du darfst beliebig mischen.\n\nBl\u00f6cke aus anderen Mods erscheinen nur, wenn der Mod installiert ist.",
                (g, x, y) -> {
                    for (int i = from; i < Math.min(from + 16, stacks.size()); i++) {
                        int cx = x + ((i - from) % 2) * 64, cy = y + ((i - from) / 2) * 18;
                        item(g, stacks.get(i), cx, cy);
                        g.drawString(font, "+" + values.get(i) + "%", cx + 20, cy + 4, 0x302A20, false);
                    }
                });
        }
    }

    static void open() { Minecraft.getInstance().setScreen(new GuideScreen()); }

    private void chapter(String name, ItemLike icon) { chapters.add(new Chapter(name, icon)); }

    private void add(String title, String text, Visual visual) {
        spreads.add(new Spread(chapters.size() - 1, title, text, visual));
    }

    private void item(GuiGraphics g, ItemStack stack, int x, int y) {
        g.renderItem(stack, x, y);
        if (mx >= x && mx < x + 16 && my >= y && my < y + 16) hovered = stack;
    }

    // Rezept wird aus dem Spiel gelesen und ist damit immer aktuell
    private Visual recipe(String name) {
        return (g, x, y) -> {
            var level = Minecraft.getInstance().level;
            var found = level.getRecipeManager().byKey(new ResourceLocation(Reaktor.ID, name));
            if (found.isEmpty()) return;
            var recipe = found.get();
            int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            g.drawString(font, "Rezept", x + 46, y + 4, 0x6B4A1E, false);
            var inputs = recipe.getIngredients();
            for (int i = 0; i < 9; i++) slot(g, x + 37 + (i % 3) * 19, y + 20 + (i / 3) * 19);
            for (int i = 0; i < inputs.size(); i++) {
                ItemStack[] options = inputs.get(i).getItems();
                if (options.length > 0) item(g, options[0], x + 37 + (i % width) * 19, y + 20 + (i / width) * 19);
            }
            g.drawString(font, "\u2193", x + 62, y + 82, 0x6B4A1E, false);
            ItemStack result = recipe.getResultItem(level.registryAccess());
            slot(g, x + 56, y + 96);
            item(g, result, x + 56, y + 96);
            g.renderItemDecorations(font, result, x + 56, y + 96);
        };
    }

    private void slot(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF8A7650);
        g.fill(x, y, x + 16, y + 16, 0xFFD2C49C);
    }

    // Die fuenf Ebenen des kleinen Reaktors, von oben gesehen
    private void layers(GuiGraphics g, int x, int y) {
        for (int l = 0; l < 5; l++) {
            int ox = x + 8 + (l % 2) * 66, oy = y + (l / 2) * 48;
            g.drawString(font, "E" + (l + 1), ox, oy + 14, 0x302A20, false);
            for (int cz = 0; cz < 5; cz++)
                for (int cx = 0; cx < 5; cx++) {
                    boolean shell = l == 0 || l == 4 || cx == 0 || cx == 4 || cz == 0 || cz == 4;
                    int color = shell ? 0xFF8A929C : cx == 2 && cz == 2 ? 0xFF2E9E5B : 0xFF8FD4E8;
                    if (l == 1 && cx == 2 && cz == 4) color = 0xFFE0A030;
                    g.fill(ox + 14 + cx * 8, oy + cz * 8, ox + 21 + cx * 8, oy + 7 + cz * 8, color);
                }
        }
        int lx = x + 74, ly = y + 100;
        String[] names = { "Geh\u00e4use", "Kern", "Controller", "Verst\u00e4rker" };
        int[] colors = { 0xFF8A929C, 0xFF2E9E5B, 0xFFE0A030, 0xFF8FD4E8 };
        for (int i = 0; i < 4; i++) {
            g.fill(lx, ly + i * 11, lx + 7, ly + 7 + i * 11, colors[i]);
            g.drawString(font, names[i], lx + 10, ly + i * 11, 0x302A20, false);
        }
    }

    @Override
    protected void init() {
        left = (width - 310) / 2;
        top = (height - 220) / 2 + 12;
        for (int i = 0; i < chapters.size(); i++) {
            int chapter = i;
            addRenderableWidget(Button.builder(Component.empty(), b -> {
                for (int s = 0; s < spreads.size(); s++)
                    if (spreads.get(s).chapter() == chapter) { page = s; break; }
            }).bounds(left + 8 + i * 26, top - 22, 24, 22).build());
        }
        addRenderableWidget(Button.builder(Component.literal("<"), b -> page = Math.max(0, page - 1))
                .bounds(left + 10, top + 197, 24, 18).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> page = Math.min(spreads.size() - 1, page + 1))
                .bounds(left + 276, top + 197, 24, 18).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        mx = mouseX;
        my = mouseY;
        hovered = ItemStack.EMPTY;
        g.fill(left, top, left + 310, top + 196, 0xFF1E4A30);
        g.fill(left + 2, top + 2, left + 308, top + 194, 0xFF2C7648);
        g.fill(left + 7, top + 6, left + 303, top + 190, 0xFFEDE3C4);
        g.fillGradient(left + 145, top + 6, left + 155, top + 190, 0xFFCDBF98, 0xFFCDBF98);
        g.fill(left + 154, top + 6, left + 156, top + 190, 0xFF9C8B62);
        Spread s = spreads.get(page);
        super.render(g, mouseX, mouseY, partial);
        for (int i = 0; i < chapters.size(); i++) {
            int x = left + 12 + i * 26;
            g.renderItem(new ItemStack(chapters.get(i).icon()), x, top - 19);
            if (i == s.chapter()) g.fill(x - 4, top - 1, x + 20, top + 2, 0xFF46E678);
            if (mouseX >= x - 4 && mouseX < x + 20 && mouseY >= top - 22 && mouseY < top)
                g.renderTooltip(font, Component.literal(chapters.get(i).name()), mouseX, mouseY);
        }
        g.drawString(font, "\u00a7l" + s.title(), left + 14, top + 13, 0x1B4D2A, false);
        g.fill(left + 14, top + 24, left + 140, top + 25, 0xFF9C8B62);
        g.drawWordWrap(font, Component.literal(s.text()), left + 14, top + 30, 128, 0x302A20);
        s.visual().draw(g, left + 164, top + 14);
        g.drawCenteredString(font, (page + 1) + " / " + spreads.size(), left + 155, top + 201, 0xFFFFFF);
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
