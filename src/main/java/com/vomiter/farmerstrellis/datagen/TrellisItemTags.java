package com.vomiter.farmerstrellis.datagen;

import com.vomiter.farmerstrellis.FarmersTrellis;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

final class TrellisItemTags extends ItemTagsProvider {
    TrellisItemTags(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
            ExistingFileHelper files) {
        super(output, lookup, CompletableFuture.completedFuture(TagsProvider.TagLookup.empty()),
                FarmersTrellis.MOD_ID, files);
    }

    @Override
    protected void addTags(HolderLookup.Provider lookup) {
        tag(key(FarmersTrellis.id("pruning_tools")))
                .addTag(key(ResourceLocation.parse("forge:shears")))
                .addOptionalTag(ResourceLocation.parse("forge:tools/shears"));
        tag(key(FarmersTrellis.id("tomato_drop")))
                .addOptional(ResourceLocation.parse("farmersdelight:tomato"));
    }

    private static TagKey<Item> key(ResourceLocation id) {
        return TagKey.create(Registries.ITEM, id);
    }
}
