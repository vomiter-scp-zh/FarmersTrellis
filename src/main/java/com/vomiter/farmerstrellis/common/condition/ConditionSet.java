package com.vomiter.farmerstrellis.common.condition;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.ArrayList;
import java.util.List;

/** Runtime predicates and their display metadata are decoded at the same loading boundary. */
public record ConditionSet(List<LootItemCondition> conditions, List<Requirement> requirements) {
    public enum Kind {
        LIGHT, MOISTURE, DRY, NOT_DRY, OTHER;

        public boolean isWaterlogging() {
            return this == DRY || this == NOT_DRY;
        }
    }
    public record Requirement(Kind kind, Integer minimum, Integer maximum) {}

    public ConditionSet {
        conditions = List.copyOf(conditions);
        requirements = List.copyOf(requirements);
    }

    public static ConditionSet defaults() {
        return new ConditionSet(TrellisConditions.defaults(), List.of(
                new Requirement(Kind.LIGHT, 9, null),
                new Requirement(Kind.MOISTURE, 7, null),
                new Requirement(Kind.DRY, null, null)));
    }

    public static ConditionSet parse(JsonElement json) {
        var conditions = TrellisConditions.parse(json);
        var requirements = new ArrayList<Requirement>();
        for (var element : json.getAsJsonArray()) requirements.add(describe(element.getAsJsonObject()));
        return new ConditionSet(conditions, requirements);
    }

    private static Requirement describe(JsonObject json) {
        String type = json.get("condition").getAsString();
        if (type.equals("minecraft:location_check") && json.get("predicate") instanceof JsonObject predicate) {
            boolean offset = false;
            for (var axis : List.of("offsetX", "offsetY", "offsetZ")) {
                offset |= GsonHelper.getAsInt(json, axis, 0) != 0;
            }
            if (!offset && predicate.size() == 1 && predicate.get("light") instanceof JsonObject light) {
                if (light.size() == 1 && light.has("light")) {
                    return range(Kind.LIGHT, light.get("light"));
                }
            }
        }
        if (type.equals("farmerstrellis:moisture")) {
            return range(Kind.MOISTURE, json.get("moisture"));
        }
        if (type.equals("minecraft:block_state_property") && json.has("block") && json.get("properties") instanceof JsonObject properties
                && json.get("block").getAsString().equals("farmerstrellis:trellis")) {
            if (properties.size() == 1 && properties.has("waterlogged")
                    && properties.get("waterlogged").isJsonPrimitive()) {
                String waterlogged = properties.get("waterlogged").getAsString();
                if (waterlogged.equals("false")) return new Requirement(Kind.DRY, null, null);
                if (waterlogged.equals("true")) return new Requirement(Kind.NOT_DRY, null, null);
            }
        }
        return new Requirement(Kind.OTHER, null, null);
    }

    private static Requirement range(Kind kind, JsonElement json) {
        var range = MinMaxBounds.Ints.fromJson(json);
        return new Requirement(kind, range.getMin(), range.getMax());
    }
}
