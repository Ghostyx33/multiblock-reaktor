package de.reaktor;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import java.util.*;

// Verstaerker und Kuehlmittel
final class Tags {
    static final int[] COOLING = { 100, 130, 160 };   // Leistung in Prozent
    static final List<TagKey<Fluid>> COOLANTS = List.of(
            fluid("coolant_basic"), fluid("coolant_good"), fluid("coolant_extreme"));

    // Zusatz-Tags fuer Modpack-Ersteller
    private static final String[] EXTRA = { "boost_low", "boost_medium", "boost_high", "boost_extreme" };
    private static final int[] EXTRA_BONUS = { 2, 26, 32, 40 };
    private static final List<String> PRIORITY = List.of("minecraft", "reaktor", "mekanism", "thermal", "immersiveengineering", "create");

    // Je Material zaehlt genau EIN Block (keine Chisel-Varianten)
    private static Map<Block, Integer> cache;

    // nach jedem Neuladen der Tags neu berechnen
    static void reset() { cache = null; }

    static Map<Block, Integer> boosters() {
        if (cache == null) cache = build();
        return cache;
    }

    private static Map<Block, Integer> build() {
        Map<Block, Integer> map = new LinkedHashMap<>();
        map.put(Blocks.COPPER_BLOCK, 3);
        map.put(Blocks.IRON_BLOCK, 4);
        material(map, "tin", 5);
        material(map, "lead", 6);
        material(map, "aluminum", 7);
        map.put(Reaktor.GRAPHITE.get(), 8);
        map.put(Blocks.REDSTONE_BLOCK, 9);
        map.put(Blocks.LAPIS_BLOCK, 10);
        material(map, "nickel", 11);
        material(map, "bronze", 12);
        map.put(Blocks.GOLD_BLOCK, 13);
        material(map, "silver", 14);
        material(map, "steel", 15);
        map.put(Blocks.BLUE_ICE, 16);
        material(map, "osmium", 17);
        map.put(Blocks.EMERALD_BLOCK, 18);
        material(map, "platinum", 19);
        map.put(Blocks.DIAMOND_BLOCK, 20);
        map.put(Reaktor.REFLECTOR.get(), 22);
        map.put(Reaktor.URANIT_BLOCK.get(), 24);
        map.put(Blocks.NETHERITE_BLOCK, 27);
        material(map, "allthemodium", 30);
        material(map, "vibranium", 33);
        material(map, "unobtainium", 36);
        discover(map);
        for (int i = 0; i < EXTRA.length; i++) {
            var tag = TagKey.create(Registries.BLOCK, new ResourceLocation(Reaktor.ID, EXTRA[i]));
            for (var holder : BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) map.put(holder.value(), EXTRA_BONUS[i]);
        }
        return map;
    }

    // Sehr seltene Materialien: fester hoher Wert
    private static final Map<String, Integer> ENDGAME = new LinkedHashMap<>();
    static {
        ENDGAME.put("infinity", 90);
        ENDGAME.put("neutronium", 70);
        ENDGAME.put("crystal_matrix", 60);
        ENDGAME.put("awakened", 55);
        ENDGAME.put("chaotic", 75);
        ENDGAME.put("draconium", 42);
    }
    private static final Set<String> KNOWN = Set.of("copper", "iron", "tin", "lead", "aluminum", "redstone", "lapis",
            "nickel", "bronze", "gold", "silver", "steel", "osmium", "emerald", "platinum", "diamond", "netherite",
            "allthemodium", "vibranium", "unobtainium");

    // Findet alle weiteren Metall- und Legierungsbloecke aus dem Modpack
    private static void discover(Map<Block, Integer> map) {
        List<String> materials = BuiltInRegistries.BLOCK.getTagNames()
                .map(TagKey::location)
                .filter(l -> l.getNamespace().equals("forge") && l.getPath().startsWith("storage_blocks/"))
                .map(l -> l.getPath().substring("storage_blocks/".length()))
                .filter(n -> !n.startsWith("raw_") && !KNOWN.contains(n))
                .sorted().toList();
        Set<Integer> used = new HashSet<>(map.values());
        for (String name : materials) {
            Block block = canonical(name);
            if (block == null || map.containsKey(block)) continue;
            int bonus = rate(name, block);
            while (used.contains(bonus) && bonus < 95) bonus++;   // moeglichst jeder Wert nur einmal
            used.add(bonus);
            map.put(block, bonus);
        }
    }

    // Bewertung: Name, sonst Haerte, Werkzeugstufe und Seltenheit
    private static int rate(String name, Block block) {
        for (var entry : ENDGAME.entrySet())
            if (name.contains(entry.getKey())) return entry.getValue();
        int score = 5 + (int) Math.max(0, Math.min(12, block.defaultDestroyTime()));
        if (block.defaultBlockState().is(net.minecraftforge.common.Tags.Blocks.NEEDS_NETHERITE_TOOL)) score += 18;
        else if (block.defaultBlockState().is(BlockTags.NEEDS_DIAMOND_TOOL)) score += 10;
        if (block.getExplosionResistance() >= 600) score += 8;
        score += new ItemStack(block).getRarity().ordinal() * 6;
        return Math.min(score, 50);
    }

    private static void material(Map<Block, Integer> map, String name, int bonus) {
        Block block = canonical(name);
        if (block != null) map.put(block, bonus);
    }

    private static Block canonical(String name) {
        var tag = TagKey.create(Registries.BLOCK, new ResourceLocation("forge", "storage_blocks/" + name));
        Block best = null;
        String bestKey = null;
        for (var holder : BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(holder.value());
            if (id.getNamespace().contains("chisel")) continue;
            int rank = PRIORITY.indexOf(id.getNamespace());
            String key = (char) ('a' + (rank < 0 ? PRIORITY.size() : rank)) + id.toString();
            if (bestKey == null || key.compareTo(bestKey) < 0) {
                best = holder.value();
                bestKey = key;
            }
        }
        return best;
    }

    private static TagKey<Fluid> fluid(String n) {
        return TagKey.create(Registries.FLUID, new ResourceLocation(Reaktor.ID, n));
    }

    // -1 = kein Kuehlmittel
    static int coolant(FluidStack stack) {
        if (stack.isEmpty()) return -1;
        for (int i = COOLANTS.size() - 1; i >= 0; i--)
            if (stack.getFluid().defaultFluidState().is(COOLANTS.get(i))) return i;
        return -1;
    }
}
