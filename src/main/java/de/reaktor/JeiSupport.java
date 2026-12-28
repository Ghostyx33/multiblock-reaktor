package de.reaktor;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.renderer.Rect2i;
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
import java.util.HashSet;
import java.util.Set;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import java.util.List;

@JeiPlugin
public class JeiSupport implements IModPlugin {
    // Ein Eintrag ist entweder ein Block oder eine Fluessigkeit
    record Entry(ItemStack block, Fluid fluid, Component text) {}

    static final RecipeType<Entry> COOLING = RecipeType.create(Reaktor.ID, "cooling", Entry.class);
    static final RecipeType<Entry> BOOST = RecipeType.create(Reaktor.ID, "boost", Entry.class);

    @Override
    public ResourceLocation getPluginUid() { return new ResourceLocation(Reaktor.ID, "jei"); }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration r) {
        r.addGuiContainerHandler(ReactorScreen.class, new IGuiContainerHandler<ReactorScreen>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(ReactorScreen screen) {
                return List.of(new Rect2i(screen.getGuiLeft() - 67, screen.getGuiTop() + 17, 67, 82),
                        new Rect2i(screen.getGuiLeft() + 176, screen.getGuiTop() + 77, 71, 60),
                        new Rect2i(screen.getGuiLeft() + 176, screen.getGuiTop() + 17, 71, 59));
            }
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration r) {
        IGuiHelper gui = r.getJeiHelpers().getGuiHelper();
        r.addRecipeCategories(
                new Category(gui, COOLING, Component.translatable("reaktor.jei.cooling"), new ItemStack(Reaktor.FLUID_PORT.get())),
                new Category(gui, BOOST, Component.translatable("reaktor.jei.boost"), new ItemStack(Reaktor.REFLECTOR.get())));
    }

    // Liest die Tags aus, dadurch erscheinen auch Eintraege aus anderen Mods
    @Override
    public void registerRecipes(IRecipeRegistration r) {
        List<Entry> cooling = new ArrayList<>();
        Set<Fluid> shown = new HashSet<>();
        for (int i = 0; i < Tags.COOLANTS.size(); i++)
            for (var holder : BuiltInRegistries.FLUID.getTagOrEmpty(Tags.COOLANTS.get(i))) {
                Fluid fluid = holder.value();
                // nur die ruhende Form mit Textur: fliessende Varianten waeren doppelt und ohne Icon
                if (!fluid.defaultFluidState().isSource()
                        || IClientFluidTypeExtensions.of(fluid).getStillTexture() == null
                        || !shown.add(fluid)) continue;
                cooling.add(new Entry(ItemStack.EMPTY, fluid, Component.translatable("reaktor.jei.output", Config.cooling(i))));
            }
        r.addRecipes(COOLING, cooling);

        List<Entry> boost = new ArrayList<>();
        Tags.boosters().forEach((block, bonus) -> {
            ItemStack stack = new ItemStack(block);
            if (!stack.isEmpty()) boost.add(new Entry(stack, null, Component.translatable("reaktor.jei.bonus", bonus)));
        });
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

        Category(IGuiHelper gui, RecipeType<Entry> type, Component title, ItemStack icon) {
            this.type = type;
            this.title = title;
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
