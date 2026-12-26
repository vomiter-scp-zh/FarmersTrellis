package com.vomiter.farmerstrellis.datagen.crop;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;

import java.util.concurrent.CompletableFuture;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CropAssets extends DefinitionProvider<CropAssets.Definition> {
    record Definition(Map<String, List<Variant>> stages) {}
    record Variant(String model, int weight, int y) {}

    public CropAssets(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup, PackOutput.Target.RESOURCE_PACK, "trellis");
    }

    @Override
    public String getName() { return "Farmer's Trellis crop assets"; }

    @Override
    protected void build() {
        for (String flower : List.of("rose_bush", "peony", "sunflower", "lilac"))
            crop(flower, 4, true);
        for (String fruit : List.of("melon", "pumpkin")) crop(fruit, 5, false);
        crop("tomato", 6, false);
        for (String vine : List.of("vine", "twisting_vines", "weeping_vines", "glow_berries"))
            crop(vine, 4, false);
    }

    private void crop(String crop, int count, boolean rotateMature) {
        var stages = new LinkedHashMap<String, List<Variant>>();
        for (int stage = 0; stage < count; stage++) {
            String model = "farmerstrellis:block/trellis/" + crop + "/" + stage;
            List<Variant> variants = rotateMature && stage == count - 1
                    ? List.of(new Variant(model, 1, 0), new Variant(model, 1, 90),
                            new Variant(model, 1, 180), new Variant(model, 1, 270))
                    : List.of(new Variant(model, 1, 0));
            stages.put(Integer.toString(stage), variants);
        }
        add(crop, new Definition(stages));
    }
}
