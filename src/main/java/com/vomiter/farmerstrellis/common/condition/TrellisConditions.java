package com.vomiter.farmerstrellis.common.condition;

import com.vomiter.farmerstrellis.registry.TrellisBlocks;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonSyntaxException;
import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlock;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import net.minecraft.advancements.critereon.LightPredicate;
import net.minecraft.advancements.critereon.LocationPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.storage.loot.Deserializers;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootDataResolver;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LocationCheck;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class TrellisConditions {
    private static final DeferredRegister<LootItemConditionType> TYPES =
            DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, FarmersTrellis.MOD_ID);
    public static final RegistryObject<LootItemConditionType> MOISTURE =
            TYPES.register("moisture", () -> new LootItemConditionType(new MoistureCondition.JsonSerializer()));
    public static final LootContextParamSet PARAMS = new LootContextParamSet.Builder()
            .required(LootContextParams.ORIGIN)
            .required(LootContextParams.BLOCK_STATE)
            .required(LootContextParams.BLOCK_ENTITY)
            .build();
    private static final Gson GSON = Deserializers.createConditionSerializer()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();

    private TrellisConditions() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    /** Includes vanilla condition adapters for runtime and typed datagen definitions. */
    public static Gson gson() {
        return GSON;
    }

    public static List<LootItemCondition> defaults() {
        var conditions = new ArrayList<LootItemCondition>();
        conditions.addAll(light());
        conditions.addAll(moisture());
        conditions.addAll(notWaterLogged());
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
                        .setLight(LightPredicate.Builder.light().setComposite(MinMaxBounds.Ints.atLeast(minLightLevel)).build()))
                .build());
        return List.copyOf(conditions);
    }

    public static List<LootItemCondition> moisture(int minMoisture) {
        return List.of(MoistureCondition.moisture(MinMaxBounds.Ints.atLeast(minMoisture)).build());
    }

    public static List<LootItemCondition> notWaterLogged() {
        return List.of(LootItemBlockStatePropertyCondition.hasBlockStateProperties(TrellisBlocks.TRELLIS.get())
                        .setProperties(StatePropertiesPredicate.Builder.properties()
                                .hasProperty(TrellisBlock.WATER, false)).build());
    }

    public static List<LootItemCondition> withoutLight() {
        return List.of(
                MoistureCondition.moisture(MinMaxBounds.Ints.atLeast(7)).build(),
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(TrellisBlocks.TRELLIS.get())
                        .setProperties(StatePropertiesPredicate.Builder.properties()
                                .hasProperty(TrellisBlock.WATER, false)).build());
    }

    public static List<LootItemCondition> parse(JsonElement json) {
        if (!json.isJsonArray()) throw new JsonSyntaxException("Expected a loot condition array");
        var conditions = new ArrayList<LootItemCondition>();
        for (var entry : json.getAsJsonArray()) {
            if (!entry.isJsonObject()) throw new JsonSyntaxException("Expected a loot condition object");
            var condition = GSON.fromJson(entry, LootItemCondition.class);
            if (condition == null) throw new JsonSyntaxException("Null loot condition");
            conditions.add(condition);
        }
        return List.copyOf(conditions);
    }

    public static void validate(List<LootItemCondition> conditions, LootDataResolver resolver) {
        var validation = new ValidationContext(PARAMS, resolver);
        for (int i = 0; i < conditions.size(); i++)
            conditions.get(i).validate(validation.forChild(".conditions[" + i + "]"));
        if (!validation.getProblems().isEmpty())
            throw new JsonSyntaxException("Invalid trellis conditions: " + validation.getProblems());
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
        return new LootContext.Builder(params).withOptionalRandomSeed(seed).create(null);
    }
}
