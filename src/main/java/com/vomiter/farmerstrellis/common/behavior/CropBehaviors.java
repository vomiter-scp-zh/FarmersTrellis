package com.vomiter.farmerstrellis.common.behavior;

import static com.vomiter.farmerstrellis.FarmersTrellis.id;

import com.google.gson.*;
import com.vomiter.farmerstrellis.TrellisConfig;

import com.vomiter.farmerstrellis.common.behavior.action.IAction;
import com.vomiter.farmerstrellis.common.behavior.action.Aging;
import com.vomiter.farmerstrellis.common.behavior.action.Spreading;
import com.vomiter.farmerstrellis.common.behavior.action.Yielding;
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

    static final Map<ResourceLocation, Function<JsonObject, IAction>> actions = new HashMap<>();
    public static final ResourceLocation NOOP = id("noop");

    private static final IAction NOOP_ACTION = new IAction() {
        @Override
        public boolean run(ServerLevel level, TrellisBlockEntity plant, boolean simulate, boolean bonemeal) {
            return true;
        }

        @Override
        public boolean canChangeCrop(int stage, int maxStage) {
            return false;
        }
    };

    public static void init() {
        registerBehavior(NOOP, j -> NOOP_ACTION);
        registerBehavior(id("aging"), Aging::parse);
        registerBehavior(id("spreading"), Spreading::parse);
        registerBehavior(id("yielding"), Yielding::parse);
    }

    public static void registerBehavior(
            ResourceLocation key, Function<JsonObject, IAction> factory) {
        if (actions.putIfAbsent(key, Objects.requireNonNull(factory)) != null)
            throw new IllegalArgumentException("Duplicate trellis behavior " + key);
    }

    public static boolean bypassesConditions(Rule rule, boolean ignoreDefault) {
        return rule.bonemeal() == BonemealEffect.FORCED
                || rule.bonemeal() == BonemealEffect.DEFAULT && ignoreDefault;
    }

    public static ConditionSet bonemealConditions(Rule rule, boolean ignoreDefault) {
        if (rule.bonemeal() == BonemealEffect.CUSTOM)
            return new ConditionSet(rule.bonemealConditions(), rule.bonemealRequirements());
        if (!bypassesConditions(rule, ignoreDefault))
            return new ConditionSet(rule.conditions(), rule.requirements());

        var conditions = new ArrayList<LootItemCondition>();
        var requirements = new ArrayList<ConditionSet.Requirement>();
        for (int i = 0; i < rule.requirements().size(); i++) {
            var requirement = rule.requirements().get(i);
            if (!requirement.kind().isWaterlogging()) continue;
            conditions.add(rule.conditions().get(i));
            requirements.add(requirement);
        }
        return new ConditionSet(conditions, requirements);
    }

    public static boolean attempt(ServerLevel level, TrellisBlockEntity plant, boolean meal) {
        return attempt(level, plant, meal, false);
    }

    /** Simulation checks whether any rule could succeed without rolling for a rule or changing the world. */
    public static boolean attempt(ServerLevel level, TrellisBlockEntity plant, boolean meal, boolean simulate) {
        if (meal && !simulate) return applyBonemeal(level, plant, 1);
        return attempt(level, plant, meal, simulate, pos -> {});
    }

    public static boolean applyBonemeal(ServerLevel level, TrellisBlockEntity plant, int attempts) {
        var followups = new Spreading.BonemealFollowups();
        boolean changed = false;
        for (int i = 0; i < attempts; i++) {
            changed |= attempt(level, plant, true, false, followups);
            followups.drain(level);
        }
        return changed;
    }

    public static boolean attempt(ServerLevel level, TrellisBlockEntity plant, boolean meal, boolean simulate,
                                  Consumer<BlockPos> followups) {
        var crop = plant.definition();
        if (crop == null) return false;
        int stage = simulate ? plant.stage() : plant.normalizeStage(crop);
        var rules = crop.stages().get(stage);
        if (meal || simulate) {
            boolean ignoreDefault = meal && TrellisConfig.BONEMEAL_GROWTH_IGNORING_CONDITIONS.get();
            List<Rule> eligible = new ArrayList<>();
            int total = 0;
            for (int i = 0; i < rules.size(); i++) {
                var rule = rules.get(i);
                if (meal && rule.bonemeal() == BonemealEffect.NONE) continue;
                if (!rule.action().canChangeCrop(stage, crop.max())) continue;
                var conditions = meal ? bonemealConditions(rule, ignoreDefault).conditions() : rule.conditions();
                if (!conditions.isEmpty()) {
                    var context = TrellisConditions.previewContext(level, plant, i);
                    if (!conditions.stream().allMatch(condition -> condition.test(context))) continue;
                }
                if (!rule.action().run(level, plant, true, meal)) continue;
                if (simulate) return true;
                eligible.add(rule);
                total += rule.bonemealWeight();
            }
            if (total == 0) return false;
            int pick = level.random.nextInt(total);
            for (var rule : eligible) {
                if ((pick -= rule.bonemealWeight()) < 0)
                    return rule.action().runBonemeal(level, plant, followups);
            }
            return false;
        }

        int total = rules.stream().mapToInt(Rule::weight).sum();
        if (total == 0) return false;
        int pick = level.random.nextInt(total);
        for (var rule : rules) {
            if ((pick -= rule.weight()) < 0) {
                var context = TrellisConditions.context(level, plant);
                return rule.conditions().stream().allMatch(condition -> condition.test(context))
                        && rule.action().run(level, plant, false, false);
            }
        }
        return false;
    }

    public static void checkStage(String field, Integer stage, int maxStage) {
        if (stage != null && (stage < 0 || stage > maxStage))
            throw new JsonSyntaxException(field + " must be between 0 and " + maxStage + ", got " + stage);
    }

    public static final class BehaviorTargets {
        public static List<BlockPos> directions(JsonObject json, boolean diagonal) {
            Set<BlockPos> offsets = new LinkedHashSet<>();
            if (!json.has("allowed_directions")) {
                for (var face : Direction.values()) offsets.add(BlockPos.ZERO.relative(face));
            } else
                for (var value : GsonHelper.getAsJsonArray(json, "allowed_directions")) {
                    BlockPos offset;
                    if (value.isJsonArray()) {
                        var vec = value.getAsJsonArray();
                        if (vec.size() != 3)
                            throw new JsonSyntaxException("Direction offset must contain exactly three coordinates: " + vec);
                        offset =
                                new BlockPos(
                                        GsonHelper.convertToInt(vec.get(0), "allowed_directions X offset"),
                                        GsonHelper.convertToInt(vec.get(1), "allowed_directions Y offset"),
                                        GsonHelper.convertToInt(vec.get(2), "allowed_directions Z offset"));
                    } else {
                        var face = Direction.byName(GsonHelper.convertToString(value, "allowed_directions entry"));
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
                ServerLevel level, TrellisBlockEntity trellisBlockEntity, List<BlockPos> offsets,
                Predicate<BlockPos> valid, boolean simulate) {
            List<BlockPos> candidates = new ArrayList<>();
            for (var offset : offsets) {
                var pos = trellisBlockEntity.getBlockPos().offset(offset);
                if (!level.isOutsideBuildHeight(pos) && level.hasChunkAt(pos) && valid.test(pos)) {
                    if (simulate) return pos;
                    candidates.add(pos);
                }
            }
            return candidates.isEmpty()
                    ? null
                    : candidates.get(level.random.nextInt(candidates.size()));
        }
    }
}
