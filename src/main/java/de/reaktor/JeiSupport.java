package de.reaktor;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class JeiSupport implements IModPlugin {
    // Ein Eintrag ist entweder ein Block oder eine Fluessigkeit
    record Entry(ItemStack block, Fluid fluid, String text) {}

    static final RecipeType<Entry> COOLING = RecipeType.create(Reaktor.ID, "cooling", Entry.class);
    static final RecipeType<Entry> BOOST = RecipeType.create(Reaktor.ID, "boost", Entry.class);

    @Override
    public ResourceLocation getPluginUid() { return new ResourceLocation(Reaktor.ID, "jei"); }

    @Override
    public void registerCategories(IRecipeCategoryRegistration r) {
        IGuiHelper gui = r.getJeiHelpers().getGuiHelper();
        r.addRecipeCategories(
                new Category(gui, COOLING, "Reaktor-K\u00fchlung", new ItemStack(Reaktor.FLUID_PORT.get())),
                new Category(gui, BOOST, "Reaktor-Verst\u00e4rker", new ItemStack(Reaktor.REFLECTOR.get())));
    }

    // Liest die Tags aus, dadurch erscheinen auch Eintraege aus anderen Mods
    @Override
    public void registerRecipes(IRecipeRegistration r) {
        List<Entry> cooling = new ArrayList<>();
        for (int i = 0; i < Tags.COOLANTS.size(); i++)
            for (var holder : BuiltInRegistries.FLUID.getTagOrEmpty(Tags.COOLANTS.get(i)))
                cooling.add(new Entry(ItemStack.EMPTY, holder.value(), "Leistung " + Tags.COOLING[i] + "%"));
        r.addRecipes(COOLING, cooling);

        List<Entry> boost = new ArrayList<>();
        for (int i = 0; i < Tags.BOOSTERS.size(); i++)
            for (var holder : BuiltInRegistries.BLOCK.getTagOrEmpty(Tags.BOOSTERS.get(i))) {
                ItemStack stack = new ItemStack(holder.value());
                if (!stack.isEmpty()) boost.add(new Entry(stack, null, "+" + Tags.BOOST[i] + "% Strom"));
            }
        r.addRecipes(BOOST, boost);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
        for (var c : List.of(Reaktor.CONTROLLER, Reaktor.CONTROLLER2, Reaktor.CONTROLLER3, Reaktor.CONTROLLER4))
            r.addRecipeCatalyst(new ItemStack(c.get()), COOLING, BOOST);
    }

    private static class Category implements IRecipeCategory<Entry> {
        private final RecipeType<Entry> type;
        private final Component title;
        private final IDrawable background, icon;

        Category(IGuiHelper gui, RecipeType<Entry> type, String title, ItemStack icon) {
            this.type = type;
            this.title = Component.literal(title);
            this.background = gui.createBlankDrawable(140, 24);
            this.icon = gui.createDrawableItemStack(icon);
        }

        @Override public RecipeType<Entry> getRecipeType() { return type; }
        @Override public Component getTitle() { return title; }
        @Override public IDrawable getBackground() { return background; }
        @Override public IDrawable getIcon() { return icon; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Entry e, IFocusGroup focuses) {
            var slot = builder.addSlot(RecipeIngredientRole.INPUT, 4, 4);
            if (e.fluid() != null) slot.addFluidStack(e.fluid(), 1000);
            else slot.addItemStack(e.block());
        }

        @Override
        public void draw(Entry e, IRecipeSlotsView view, GuiGraphics g, double mouseX, double mouseY) {
            g.drawString(Minecraft.getInstance().font, e.text(), 28, 8, 0x404040, false);
        }
    }
}
