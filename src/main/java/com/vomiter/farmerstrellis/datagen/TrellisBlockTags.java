package com.vomiter.farmerstrellis.datagen;

import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.registry.TrellisBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

final class TrellisBlockTags extends BlockTagsProvider {
    TrellisBlockTags(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
            ExistingFileHelper files) {
        super(output, lookup, FarmersTrellis.MOD_ID, files);
    }

    @Override
    protected void addTags(HolderLookup.Provider lookup) {
        tag(BlockTags.CLIMBABLE).add(TrellisBlocks.TRELLIS.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(
                TrellisBlocks.TRELLIS.get(),
                TrellisBlocks.MELON.get(),
                TrellisBlocks.PUMPKIN.get()
        );
    }
}
