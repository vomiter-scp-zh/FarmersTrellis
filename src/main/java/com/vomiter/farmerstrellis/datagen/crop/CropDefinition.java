package com.vomiter.farmerstrellis.datagen.crop;

import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;
import java.util.Map;

record CropDefinition(Seed seed, Map<String, List<Behavior>> stages,
        List<LootItemCondition> defaultConditions) {
    record Seed(String item) {}

    sealed interface Behavior permits Noop, Aging, Spreading, Yielding {}

    record Noop(String type, int weight, List<LootItemCondition> conditions) implements Behavior {
        Noop() { this("farmerstrellis:noop", 3, null); }
    }

    record Aging(String type, int weight, Seed matureItem, List<LootItemCondition> conditions) implements Behavior {
        Aging(Seed matureItem) { this("farmerstrellis:aging", 5, matureItem, null); }
    }

    record Spreading(String type, int weight, List<String> allowedDirections,
            List<LootItemCondition> conditions) implements Behavior {
        Spreading(List<String> directions) { this("farmerstrellis:spreading", 1, directions, null); }
    }

    record Yielding(String type, int weight, List<String> allowedDirections,
            int maxFruits, Fruit fruit, Integer resultStage, List<LootItemCondition> conditions) implements Behavior {
        Yielding(int limit, Fruit fruit, Integer resultStage) {
            this("farmerstrellis:yielding", 5,
                    CropData.DOWN, limit, fruit, resultStage, null);
        }
    }

    record Fruit(String block, String dynamic) {
        static Fruit block(String id) { return new Fruit(id, null); }
        static Fruit dynamic(String id) { return new Fruit(null, id); }
    }
}
