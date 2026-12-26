package com.vomiter.farmerstrellis.common.condition;

import com.vomiter.farmerstrellis.registry.TrellisBlocks;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSerializer;
import com.mojang.serialization.JsonOps;
import com.google.gson.JsonElement;
import com.google.gson.JsonSyntaxException;
import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlock;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import net.minecraft.advancements.critereon.LightPredicate;
import net.minecraft.advancements.critereon.LocationPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ProblemReporter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LocationCheck;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public final class TrellisConditions {
    private static final DeferredRegister<LootItemConditionType> TYPES =
            DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, FarmersTrellis.MOD_ID);
    public static final DeferredHolder<LootItemConditionType, LootItemConditionType> MOISTURE =
            TYPES.register("moisture", () -> new LootItemConditionType(MoistureCondition.CODEC));
    public static final LootContextParamSet PARAMS = new LootContextParamSet.Builder()
            .required(LootContextParams.ORIGIN)
            .required(LootContextParams.BLOCK_STATE)
            .required(LootContextParams.BLOCK_ENTITY)
            .build();
    private TrellisConditions() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    /** Encodes typed datagen predicates using the same lookup-aware codec as runtime. */
    public static Gson gson(HolderLookup.Provider registries) {
        var ops = registries.createSerializationContext(JsonOps.INSTANCE);
        return new GsonBuilder().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
                .registerTypeHierarchyAdapter(LootItemCondition.class, (JsonSerializer<LootItemCondition>)
                        (condition, type, context) -> LootItemCondition.DIRECT_CODEC.encodeStart(ops, condition)
                                .getOrThrow(JsonSyntaxException::new))
                .create();
    }

    public static List<LootItemCondition> defaults() {
        var conditions = new ArrayList<LootItemCondition>();
        conditions.addAll(light());
        conditions.addAll(moisture());
        return List.copyOf(conditions);
    }

    public static Collection<? extends LootItemCondition> moisture() {
        return moisture(7);
    }

    public static Collection<? extends LootItemCondition> light() {
        return light(9);
    }

    public static List<LootItemCondition> light(int minLightLevel) {
        var conditions = new ArrayList<LootItemCondition>();
        conditions.add(LocationCheck.checkLocation(LocationPredicate.Builder.location()
                        .setLight(LightPredicate.Builder.light().setComposite(MinMaxBounds.Ints.atLeast(minLightLevel))))
                .build());
        return List.copyOf(conditions);
    }

    public static List<LootItemCondition> moisture(int minMoisture) {
        return List.of(MoistureCondition.moisture(MinMaxBounds.Ints.atLeast(minMoisture)).build());
    }

    public static LootItemCondition notWaterLogged() {
        return LootItemBlockStatePropertyCondition.hasBlockStateProperties(TrellisBlocks.TRELLIS.get())
                .setProperties(StatePropertiesPredicate.Builder.properties()
                        .hasProperty(TrellisBlock.WATER, false)).build();
    }

    public static List<LootItemCondition> parse(JsonElement json, HolderLookup.Provider registries) {
        if (!json.isJsonArray()) throw new JsonSyntaxException("Expected a loot condition array");
        var ops = registries.createSerializationContext(JsonOps.INSTANCE);
        var conditions = new ArrayList<LootItemCondition>();
        for (var entry : json.getAsJsonArray()) {
            if (!entry.isJsonObject()) throw new JsonSyntaxException("Expected a loot condition object");
            conditions.add(LootItemCondition.DIRECT_CODEC.parse(ops, entry).getOrThrow(JsonSyntaxException::new));
        }
        return List.copyOf(conditions);
    }

    public static void validate(List<LootItemCondition> conditions, HolderLookup.Provider registries) {
        var problems = new ProblemReporter.Collector();
        var validation = new ValidationContext(problems, PARAMS, registries.asGetterLookup());
        for (int i = 0; i < conditions.size(); i++)
            conditions.get(i).validate(validation.forChild(".conditions[" + i + "]"));
        if (!problems.get().isEmpty())
            throw new JsonSyntaxException("Invalid trellis conditions: " + problems.get());
    }

    public static LootContext context(ServerLevel level, TrellisBlockEntity plant) {
        return context(level, plant, 0);
    }

    public static LootContext previewContext(ServerLevel level, TrellisBlockEntity plant, int ruleIndex) {
        // Repeat the same random predicates during the preflight and execution of a single bone meal use.
        long key = ((level.getGameTime() * 31 + plant.getBlockPos().asLong()) * 31 + plant.stage()) * 31 + ruleIndex;
        // Adjacent rule indices otherwise yield correlated first rolls in the loot context's RNG.
        long seed = RandomSupport.mixStafford13(key);
        return context(level, plant, seed == 0 ? 1 : seed);
    }

    private static LootContext context(ServerLevel level, TrellisBlockEntity plant, long seed) {
        var params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(plant.getBlockPos()))
                .withParameter(LootContextParams.BLOCK_STATE, plant.getBlockState())
                .withParameter(LootContextParams.BLOCK_ENTITY, plant)
                .create(PARAMS);
        return new LootContext.Builder(params).withOptionalRandomSeed(seed).create(Optional.empty());
    }
}
