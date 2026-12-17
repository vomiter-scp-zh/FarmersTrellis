package com.vomiter.farmerstrellis.common.condition;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSyntaxException;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

import java.util.Set;

public record MoistureCondition(MinMaxBounds.Ints moisture) implements LootItemCondition {
    @Override
    public LootItemConditionType getType() {
        return TrellisConditions.MOISTURE.get();
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.BLOCK_ENTITY);
    }

    @Override
    public boolean test(LootContext context) {
        return context.getParamOrNull(LootContextParams.BLOCK_ENTITY) instanceof TrellisBlockEntity plant
                && moisture.matches(plant.moisture());
    }

    public static LootItemCondition.Builder moisture(MinMaxBounds.Ints range) {
        return () -> new MoistureCondition(range);
    }

    public static final class JsonSerializer implements Serializer<MoistureCondition> {
        @Override
        public void serialize(JsonObject json, MoistureCondition condition, JsonSerializationContext context) {
            json.add("moisture", condition.moisture().serializeToJson());
        }

        @Override
        public MoistureCondition deserialize(JsonObject json, JsonDeserializationContext context) {
            if (!json.has("moisture")) throw new JsonSyntaxException("Missing moisture");
            return new MoistureCondition(MinMaxBounds.Ints.fromJson(json.get("moisture")));
        }
    }
}
