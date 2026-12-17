package com.vomiter.farmerstrellis.datagen.crop;

import net.minecraft.data.PackOutput;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.ModLoadedCondition;
import com.vomiter.farmerstrellis.common.condition.TrellisConditions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import static com.vomiter.farmerstrellis.datagen.crop.CropDefinition.*;

public final class CropData extends DefinitionProvider<CropDefinition> {
    private static final List<String> UP = List.of("up", "north", "south", "east", "west");
    static final List<String> DOWN = List.of("down", "north", "south", "east", "west");
    private static final List<String> BOTH = List.of("up", "down", "north", "south", "east", "west");

    public CropData(PackOutput output) { super(output, "trellis"); }

    @Override
    public String getName() { return "Farmer's Trellis crop definitions"; }

    @Override
    protected void build() {
        var flowerCondition = new ArrayList<LootItemCondition>();
        flowerCondition.addAll(TrellisConditions.notWaterLogged());
        flowerCondition.addAll(TrellisConditions.notWaterLogged());
        for (String flower : List.of("rose_bush", "peony", "sunflower", "lilac"))
            plant(flower, "minecraft:" + flower, 4, 2, UP, flowerCondition);
        for (String fruit : List.of("melon", "pumpkin"))
            fruit(fruit, "minecraft:" + fruit + "_seeds", 5, 2,
                    Fruit.block("farmerstrellis:" + fruit), 1, 3);
        fruit("tomato", "farmersdelight:tomato_seeds", 6, 3,
                Fruit.dynamic("farmerstrellis:tomato"), 2, null, new ModLoadedCondition("farmersdelight"));
        var berries = new Yielding(1, Fruit.block("farmerstrellis:glow_berries"), null);
        add("glow_berries", new CropDefinition(new Seed("minecraft:glow_berries"),
                stages(4, 2, DOWN, null, berries), TrellisConditions.notWaterLogged()));
        plant("vine", "minecraft:vine", 4, 2, BOTH, TrellisConditions.notWaterLogged());
        plant("twisting_vines", "minecraft:twisting_vines", 4, 2, UP, TrellisConditions.notWaterLogged());
        plant("weeping_vines", "minecraft:weeping_vines", 4, 2, DOWN, TrellisConditions.notWaterLogged());
    }

    private void plant(String name, String item, int stageCount, int spreadFrom,
            List<String> directions, List<LootItemCondition> conditions) {
        var seed = new Seed(item);
        add(name, new CropDefinition(seed,
                stages(stageCount, spreadFrom, directions, seed, null),
                conditions
                )
        );
    }

    private void fruit(String name, String seed, int count, int spreadFrom,
            Fruit fruit, int limit, Integer resultStage, ICondition... conditions) {
        add(name, new CropDefinition(new Seed(seed),
                stages(count, spreadFrom, UP, null, new Yielding(limit, fruit, resultStage)), TrellisConditions.defaults()), conditions);
    }

    private LinkedHashMap<String, List<Behavior>> stages(int count, int spreadFrom,
            List<String> directions, Seed matureItem, Yielding yielding) {
        var stages = new LinkedHashMap<String, List<Behavior>>();
        for (int stage = 0; stage < count; stage++) {
            var rules = new ArrayList<Behavior>();
            rules.add(new Noop());
            if (stage < count - 1) rules.add(new Aging(stage == count - 2 ? matureItem : null));
            if (stage >= spreadFrom) rules.add(new Spreading(directions));
            if (stage == count - 1 && yielding != null) rules.add(yielding);
            stages.put(Integer.toString(stage), List.copyOf(rules));
        }
        return stages;
    }
}
