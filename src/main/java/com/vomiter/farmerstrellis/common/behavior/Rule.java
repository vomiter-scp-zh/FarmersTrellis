package com.vomiter.farmerstrellis.common.behavior;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.vomiter.farmerstrellis.common.behavior.action.IAction;
import com.vomiter.farmerstrellis.common.condition.ConditionSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;
import java.util.Locale;

public record Rule(
        ResourceLocation type,
        int weight,
        BonemealEffect bonemeal,
        List<LootItemCondition> conditions,
        IAction action,
        List<ConditionSet.Requirement> requirements,
        List<LootItemCondition> bonemealConditions,
        List<ConditionSet.Requirement> bonemealRequirements,
        int bonemealWeight) {
    public Rule(ResourceLocation type, int weight, boolean bonemeal,
                List<LootItemCondition> conditions, IAction action, List<ConditionSet.Requirement> requirements) {
        this(type, weight, bonemeal ? BonemealEffect.DEFAULT : BonemealEffect.NONE,
                conditions, action, requirements, List.of(), List.of(), weight);
    }

    public static Rule parse(JsonObject json, ConditionSet defaults, HolderLookup.Provider registries) {
        var type = ResourceLocation.parse(GsonHelper.getAsString(json, "type"));
        var factory = CropBehaviors.actions.get(type);
        if (factory == null) throw new JsonSyntaxException("Unknown behavior " + type);
        int weight = GsonHelper.getAsInt(json, "weight", 1);
        if (weight <= 0) throw new JsonSyntaxException("weight must be positive, got " + weight);
        var conditions = json.has("conditions") ? ConditionSet.parse(json.get("conditions"), registries) : defaults;
        var mode = GsonHelper.getAsString(json, "bonemeal", type.equals(CropBehaviors.NOOP) ? "none" : "default");
        BonemealEffect effect = switch (mode.toLowerCase(Locale.ROOT)) {
            case "none" -> BonemealEffect.NONE;
            case "default" -> BonemealEffect.DEFAULT;
            case "forced" -> BonemealEffect.FORCED;
            case "custom" -> BonemealEffect.CUSTOM;
            default -> throw new JsonSyntaxException("Unknown bonemeal mode '" + mode + "'");
        };
        var meal = effect == BonemealEffect.CUSTOM && json.has("bonemeal_conditions")
                ? ConditionSet.parse(json.get("bonemeal_conditions"), registries) : new ConditionSet(List.of(), List.of());
        int mealWeight = GsonHelper.getAsInt(json, "bonemeal_weight", weight);
        if (mealWeight <= 0) throw new JsonSyntaxException("bonemeal_weight must be positive, got " + mealWeight);
        return new Rule(type, weight, effect, conditions.conditions(), factory.apply(json, registries), conditions.requirements(),
                meal.conditions(), meal.requirements(), mealWeight);
    }
}
