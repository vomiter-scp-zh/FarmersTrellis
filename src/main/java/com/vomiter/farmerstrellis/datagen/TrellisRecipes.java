package com.vomiter.farmerstrellis.datagen;

import com.vomiter.farmerstrellis.registry.TrellisItems;
import com.vomiter.farmerstrellis.FarmersTrellis;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

final class TrellisRecipes extends RecipeProvider {
    TrellisRecipes(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) { super(output, lookup); }

    @Override
    protected void buildRecipes(RecipeOutput recipes) {
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, TrellisItems.TRELLIS.get())
                .pattern(" S ").pattern("S#S")
                .define('S', Items.STICK).define('#', Items.SCAFFOLDING)
                .unlockedBy("has_scaffolding", has(Items.SCAFFOLDING))
                .save(recipes, FarmersTrellis.id("trellis"));
    }
}
