package com.vomiter.farmerstrellis.compat;

import com.vomiter.farmerstrellis.compat.jei.TrellisCategory;
import com.vomiter.farmerstrellis.compat.jei.TrellisRecipe;
import com.vomiter.farmerstrellis.registry.TrellisItems;
import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.common.DataManager;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public class JeiIntegration implements IModPlugin {

    @Override
    public ResourceLocation getPluginUid() {
        return FarmersTrellis.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var helper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new TrellisCategory(
                helper.createDrawableItemStack(new ItemStack(TrellisItems.TRELLIS.get()))));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(TrellisItems.TRELLIS.get()), TrellisCategory.TYPE);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(TrellisCategory.TYPE, DataManager.CLIENT.crops.entrySet().stream()
                .map(entry -> TrellisRecipe.create(entry.getKey(), entry.getValue())).toList());
    }
}
