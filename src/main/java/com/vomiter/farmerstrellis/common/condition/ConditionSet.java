package com.vomiter.farmerstrellis.common.condition;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.HolderLookup;
import com.mojang.serialization.JsonOps;
import com.google.gson.JsonSyntaxException;
import net.minecraft.util.GsonHelper;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.ArrayList;
import java.util.List;

/** Runtime predicates and their display metadata are decoded at the same loading boundary. */
public record ConditionSet(List<LootItemCondition> conditions, List<Requirement> requirements) {
    private static final ResourceLocation LOCATION_CHECK = ResourceLocation.parse("minecraft:location_check");
    private static final ResourceLocation MOISTURE = ResourceLocation.parse("farmerstrellis:moisture");
    public static final ConditionSet EMPTY = new ConditionSet(List.of(), List.of());

    public enum Kind { LIGHT, MOISTURE, OTHER }

    public record Requirement(Kind kind, Integer minimum, Integer maximum) {}

    public ConditionSet {
        conditions = List.copyOf(conditions);
        requirements = List.copyOf(requirements);
    }

    public static ConditionSet defaults() {
        return new ConditionSet(TrellisConditions.defaults(), List.of(
                new Requirement(Kind.LIGHT, 9, null),
                new Requirement(Kind.MOISTURE, 7, null)));
    }

    public static ConditionSet parse(JsonElement json, HolderLookup.Provider registries) {
        var conditions = TrellisConditions.parse(json, registries);
        var requirements = new ArrayList<Requirement>();
        for (var element : json.getAsJsonArray()) requirements.add(describe(element.getAsJsonObject()));
        return new ConditionSet(conditions, requirements);
    }

    private static Requirement describe(JsonObject json) {
        var type = ResourceLocation.parse(GsonHelper.getAsString(json, "condition"));
        if (type.equals(LOCATION_CHECK) && json.get("predicate") instanceof JsonObject predicate) {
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
        if (type.equals(MOISTURE)) {
            return range(Kind.MOISTURE, json.get("moisture"));
        }
        return new Requirement(Kind.OTHER, null, null);
    }

    private static Requirement range(Kind kind, JsonElement json) {
        var range = MinMaxBounds.Ints.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow(JsonSyntaxException::new);
        return new Requirement(kind, range.min().orElse(null), range.max().orElse(null));
    }
}
