package com.vomiter.farmerstrellis.datagen.crop;

import net.minecraft.data.PackOutput;

public final class FruitAssets extends DefinitionProvider<FruitAssets.Definition> {
    record Definition(String model, String horizontal) {}

    public FruitAssets(PackOutput output) {
        super(output, PackOutput.Target.RESOURCE_PACK, "trellis_fruit");
    }

    @Override
    public String getName() { return "Farmer's Trellis fruit assets"; }

    @Override
    protected void build() {
        add("tomato", new Definition("farmerstrellis:block/tomato",
                "farmerstrellis:block/tomato_side"));
    }
}
