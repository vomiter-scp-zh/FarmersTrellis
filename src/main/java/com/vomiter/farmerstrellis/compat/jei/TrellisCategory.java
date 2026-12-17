package com.vomiter.farmerstrellis.compat.jei;

import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.registry.TrellisBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;


public record TrellisCategory(IDrawable icon) implements IRecipeCategory<TrellisRecipe> {
    public static final RecipeType<TrellisRecipe> TYPE =
            new RecipeType<>(FarmersTrellis.id("growth"), TrellisRecipe.class);

    @Override public RecipeType<TrellisRecipe> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return TrellisBlocks.TRELLIS.get().getName(); }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return 164; }
    @Override public int getHeight() { return 128; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, TrellisRecipe recipe, IFocusGroup focuses) {
        builder.addInputSlot(8, 33).setStandardSlotBackground().addIngredients(recipe.crop().seed());
        var products = recipe.products();
        int count = Math.min(3, products.size());
        for (int i = 0; i < count; i++) {
            int y = 33 + i * 20 - (count - 1) * 10;
            var slot = builder.addOutputSlot(140, y).setStandardSlotBackground();
            if (i == count - 1) slot.addItemStacks(products.subList(i, products.size()));
            else slot.addItemStack(products.get(i));
        }
    }

    @Override
    public void draw(TrellisRecipe recipe, IRecipeSlotsView slots, GuiGraphics gui, double x, double y) {
        var font = Minecraft.getInstance().font;
        var name = Component.translatable(recipe.id().toLanguageKey("crop"));
        var title = font.substrByWidth(name, 160);
        gui.drawString(font, title.getString(), (164 - font.width(title)) / 2, 1, 0x304632, false);
        recipe.preview().draw(gui);
        gui.hLine(2, 161, 73, 0xff959595);
        var lines = recipe.description().lines();
        int max = TrellisRecipe.MAX_DESCRIPTION_LINES;
        for (int i = 0; i < Math.min(lines.size(), max); i++) {
            if (i == max - 1 && lines.size() > max) {
                gui.drawString(font, TrellisDescription.text("more").plainCopy().withStyle(ChatFormatting.ITALIC), 2, 78 + i * 10, 0x304632, false);
            } else {
                gui.drawString(font, lines.get(i), 2, 78 + i * 10, 0x353535, false);
            }
        }
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, TrellisRecipe recipe, IRecipeSlotsView slots, double x, double y) {
        if (y < 74 || y >= getHeight() || x < 0 || x >= getWidth()) return;
        tooltip.addAll(recipe.description().tooltip());
    }
}
