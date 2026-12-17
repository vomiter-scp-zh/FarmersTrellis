package com.vomiter.farmerstrellis.common.behavior;

import static com.vomiter.farmerstrellis.FarmersTrellis.id;

import com.google.gson.*;

import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import com.vomiter.farmerstrellis.common.condition.TrellisConditions;
import com.vomiter.farmerstrellis.common.condition.ConditionSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;

import java.util.*;
import java.util.function.*;

public final class CropBehaviors {
    public interface Action {
        boolean run(ServerLevel level, TrellisBlockEntity trellisBlockEntity);

        default void validate(int maxStage) {}

        /** Nonfatal loading diagnostic, or null if no warning applies. */
        default String warning() { return null; }
    }

    public record Rule(
            ResourceLocation type,
            int weight,
            boolean bonemeal,
            List<LootItemCondition> conditions,
            Action action,
            JsonObject json,
            List<ConditionSet.Requirement> requirements) {}

    private static final Map<ResourceLocation, Function<JsonObject, Action>> actions = new HashMap<>();
    public static final ResourceLocation NOOP = id("noop");

    public static void init() {
        registerBehavior(NOOP, j -> (level, plant) -> true);
        registerBehavior(id("aging"), Aging::parse);
        registerBehavior(id("spreading"), Spreading::parse);
        registerBehavior(id("yielding"), Yielding::parse);
    }

    public static void registerBehavior(
            ResourceLocation key, Function<JsonObject, Action> factory) {
        if (actions.putIfAbsent(key, Objects.requireNonNull(factory)) != null)
            throw new IllegalArgumentException("Duplicate trellis behavior " + key);
    }

    public static Rule parse(JsonObject json, ConditionSet defaults) {
        var type = ResourceLocation.parse(GsonHelper.getAsString(json, "type"));
        var factory = actions.get(type);
        if (factory == null) throw new JsonSyntaxException("Unknown behavior " + type);
        int weight = GsonHelper.getAsInt(json, "weight", 1);
        if (weight <= 0) throw new JsonSyntaxException("weight must be positive, got " + weight);
        var conditions = json.has("conditions") ? ConditionSet.parse(json.get("conditions")) : defaults;
        return new Rule(
                type,
                weight,
                GsonHelper.getAsBoolean(json, "bonemeal", true),
                conditions.conditions(),
                factory.apply(json),
                json,
                conditions.requirements());
    }

    /** Returns the selected action's result. A failed roll never retries another rule. */
    public static boolean attempt(ServerLevel level, TrellisBlockEntity trellisBlockEntity, boolean meal) {
        var crop = trellisBlockEntity.definition();
        if (crop == null) return false;
        int stage = trellisBlockEntity.normalizeStage(crop);
        var rules = crop.stages().get(stage);
        int total = 0;
        for (Rule rule : rules) if (!meal || rule.bonemeal()) total += rule.weight();
        if (total == 0) return false;
        int pick = level.random.nextInt(total);
        for (Rule rule : rules) {
            if (meal && !rule.bonemeal()) continue;
            pick -= rule.weight();
            if (pick < 0) {
                var context = TrellisConditions.context(level, trellisBlockEntity);
                return rule.conditions().stream().allMatch(condition -> condition.test(context))
                        && rule.action().run(level, trellisBlockEntity);
            }
        }
        return false;
    }

    static void checkStage(String field, Integer stage, int maxStage) {
        if (stage != null && (stage < 0 || stage > maxStage))
            throw new JsonSyntaxException(field + " must be between 0 and " + maxStage + ", got " + stage);
    }

    public static final class BehaviorTargets {
        public static List<BlockPos> directions(JsonObject json, boolean diagonal) {
            Set<BlockPos> offsets = new LinkedHashSet<>();
            if (!json.has("allowed_directions")) {
                for (var face : Direction.values()) offsets.add(BlockPos.ZERO.relative(face));
            } else
                for (var value : json.getAsJsonArray("allowed_directions")) {
                    BlockPos offset;
                    if (value.isJsonArray()) {
                        var vec = value.getAsJsonArray();
                        if (vec.size() != 3)
                            throw new JsonSyntaxException("Direction offset must contain exactly three coordinates: " + vec);
                        offset =
                                new BlockPos(
                                        vec.get(0).getAsInt(),
                                        vec.get(1).getAsInt(),
                                        vec.get(2).getAsInt());
                    } else {
                        var face = Direction.byName(value.getAsString());
                        if (face == null) throw new JsonSyntaxException("Invalid direction " + value);
                        offset = BlockPos.ZERO.relative(face);
                    }
                    if (offset.equals(BlockPos.ZERO)
                            || offset.distSqr(BlockPos.ZERO) > 3
                            || (!diagonal && offset.distManhattan(BlockPos.ZERO) != 1))
                        throw new JsonSyntaxException("Invalid offset " + offset);
                    offsets.add(offset);
                }
            return List.copyOf(offsets);
        }

        public static BlockPos choose(
                ServerLevel level, TrellisBlockEntity trellisBlockEntity, List<BlockPos> offsets, Predicate<BlockPos> valid) {
            List<BlockPos> candidates = new ArrayList<>();
            for (var offset : offsets) {
                var pos = trellisBlockEntity.getBlockPos().offset(offset);
                if (!level.isOutsideBuildHeight(pos) && level.hasChunkAt(pos) && valid.test(pos))
                    candidates.add(pos);
            }
            return candidates.isEmpty()
                    ? null
                    : candidates.get(level.random.nextInt(candidates.size()));
        }
    }
}
