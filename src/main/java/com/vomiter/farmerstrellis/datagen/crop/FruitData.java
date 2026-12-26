package com.vomiter.farmerstrellis.datagen.crop;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;

import java.util.concurrent.CompletableFuture;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;

import java.util.List;

public final class FruitData extends DefinitionProvider<FruitData.Definition> {
    record Definition(String lootTable, List<String> displayDrops, boolean rightClickHarvest, Integer light) {}

    public FruitData(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) { super(output, lookup, "trellis_fruit"); }

    @Override
    public String getName() { return "Farmer's Trellis fruit definitions"; }

    @Override
    protected void build() {
        add("tomato", new Definition("farmerstrellis:blocks/tomato",
                List.of("farmersdelight:tomato"), true, null), new ModLoadedCondition("farmersdelight"));
    }
}
