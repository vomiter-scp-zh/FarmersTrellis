package com.vomiter.farmerstrellis.common.condition;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

import java.util.Set;

public record MoistureCondition(MinMaxBounds.Ints moisture) implements LootItemCondition {
    public static final MapCodec<MoistureCondition> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(MinMaxBounds.Ints.CODEC.fieldOf("moisture").forGetter(MoistureCondition::moisture))
                    .apply(instance, MoistureCondition::new));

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

}
