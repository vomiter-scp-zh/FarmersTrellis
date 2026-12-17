package com.vomiter.farmerstrellis.datagen.crop;

import net.minecraft.data.PackOutput;
import net.minecraftforge.common.crafting.conditions.ModLoadedCondition;

import java.util.List;

public final class FruitData extends DefinitionProvider<FruitData.Definition> {
    record Definition(String lootTable, List<String> displayDrops, boolean rightClickHarvest, Integer light) {}

    public FruitData(PackOutput output) { super(output, "trellis_fruit"); }

    @Override
    public String getName() { return "Farmer's Trellis fruit definitions"; }

    @Override
    protected void build() {
        add("tomato", new Definition("farmerstrellis:blocks/tomato",
                List.of("farmersdelight:tomato"), true, null), new ModLoadedCondition("farmersdelight"));
    }
}
