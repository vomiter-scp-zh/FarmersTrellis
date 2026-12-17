package com.vomiter.farmerstrellis.datagen;

import com.vomiter.farmerstrellis.registry.TrellisItems;
import com.vomiter.farmerstrellis.FarmersTrellis;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Items;

import java.util.function.Consumer;

final class TrellisRecipes extends RecipeProvider {
    TrellisRecipes(PackOutput output) { super(output); }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> recipes) {
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, TrellisItems.TRELLIS.get())
                .pattern(" S ").pattern("S#S")
                .define('S', Items.STICK).define('#', Items.SCAFFOLDING)
                .unlockedBy("has_scaffolding", has(Items.SCAFFOLDING))
                .save(recipes, FarmersTrellis.id("trellis"));
    }
}
