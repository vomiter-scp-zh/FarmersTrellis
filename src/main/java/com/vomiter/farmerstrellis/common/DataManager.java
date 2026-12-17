package com.vomiter.farmerstrellis.common;

import com.google.gson.*;
import com.mojang.logging.LogUtils;

import com.vomiter.farmerstrellis.common.behavior.BonemealEffect;
import com.vomiter.farmerstrellis.common.behavior.Rule;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import com.vomiter.farmerstrellis.common.condition.TrellisConditions;
import com.vomiter.farmerstrellis.common.condition.ConditionSet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.storage.loot.LootDataResolver;
import com.vomiter.farmerstrellis.common.behavior.action.Yielding;
import net.minecraft.ResourceLocationException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.event.*;

import java.util.*;

public final class DataManager extends SimplePreparableReloadListener<JsonObject> {

    public record Fruit(int light, float hardness, boolean collision, boolean rightClickHarvest,
                        ResourceLocation lootTable, List<ItemStack> displayDrops) {
        public Fruit {
            displayDrops = displayDrops.stream().map(ItemStack::copy).toList();
        }

        @Override
        public List<ItemStack> displayDrops() {
            return displayDrops.stream().map(ItemStack::copy).toList();
        }
    }

    public record Crop(Ingredient seed, List<List<Rule>> stages, ConditionSet conditionSet,
                       List<LootItemCondition> survivalConditions) {
        public boolean canSurvive(ServerLevel level, TrellisBlockEntity trellis) {
            if (survivalConditions.isEmpty()) return true;
            var context = TrellisConditions.previewContext(level, trellis, -1);
            return survivalConditions.stream().allMatch(condition -> condition.test(context));
        }

        public int max() {
            return stages.size() - 1;
        }
    }


    public static final DataManager SERVER = new DataManager();
    public static final DataManager CLIENT = new DataManager();
    private final Map<ResourceLocation, Crop> loadedCrops = new LinkedHashMap<>();
    private final Map<ResourceLocation, Fruit> loadedFruits = new LinkedHashMap<>();
    public final Map<ResourceLocation, Crop> crops = Collections.unmodifiableMap(loadedCrops);
    public final Map<ResourceLocation, Fruit> fruits = Collections.unmodifiableMap(loadedFruits);
    private LootDataResolver lootData;
    private ICondition.IContext conditionContext = ICondition.IContext.EMPTY;

    public List<ItemStack> fruitItems(ResourceLocation id) {
        var fruit = fruits.get(id);
        return fruit == null ? List.of() : fruit.displayDrops();
    }

    private JsonObject accepted = new JsonObject();
    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(DataManager::registerLoader);
    }

    private static void registerLoader(AddReloadListenerEvent event) {
        SERVER.lootData = event.getServerResources().getLootData();
        SERVER.conditionContext = event.getConditionContext();
        event.addListener(SERVER);
    }

    public JsonObject snapshot() {
        return accepted.deepCopy();
    }

    protected JsonObject prepare(ResourceManager manager, ProfilerFiller profiler) {
        var result = new JsonObject();
        for (String folder : List.of("trellis_fruit", "trellis")) {
            Map<ResourceLocation, JsonElement> entries = new TreeMap<>();
            SimpleJsonResourceReloadListener.scanDirectory(manager, folder, new Gson(), entries);
            JsonObject group = new JsonObject();
            entries.forEach((key, value) -> group.add(key.toString(), value));
            result.add(folder, group);
        }
        return result;
    }

    protected void apply(JsonObject data, ResourceManager manager, ProfilerFiller profiler) {
        load(data);
    }

    public void load(JsonObject data) {
        loadedCrops.clear();
        loadedFruits.clear();
        accepted = new JsonObject();
        for (String folder : List.of("trellis_fruit", "trellis")) {
            var valid = new JsonObject();
            accepted.add(folder, valid);
            for (var entry : data.getAsJsonObject(folder).entrySet()) {
                String source = folder + "/" + entry.getKey();
                try {
                    var key = ResourceLocation.parse(entry.getKey());
                    source = "data/" + key.getNamespace() + "/" + folder + "/" + key.getPath() + ".json";
                    var json = GsonHelper.convertToJsonObject(entry.getValue(), "definition");
                    if (!GsonHelper.getAsBoolean(json, "enabled", true)) continue;
                    // Client snapshots already contain only server-accepted definitions.
                    if (this != CLIENT && !CraftingHelper.processConditions(json, "forge:conditions", conditionContext)) continue;
                    if (folder.equals("trellis_fruit")) loadedFruits.put(key, parseFruit(json));
                    else loadedCrops.put(key, parse(json, source));
                    valid.add(entry.getKey(), json);
                } catch (ResourceLocationException | JsonParseException ex) {
                    LogUtils.getLogger().warn("Failed to load {}; definition skipped. {}", source, ex.getMessage());
                    LogUtils.getLogger().debug("Exception while loading " + source, ex);
                }
            }
        }
    }

    private static Fruit parseFruit(JsonObject json) {
        int light = GsonHelper.getAsInt(json, "light", 0);
        if (light < 0 || light > 15)
            throw new JsonSyntaxException("light must be an integer from 0 to 15, got " + light);
        float hardness = GsonHelper.getAsFloat(json, "hardness", .2F);
        if (!Float.isFinite(hardness))
            throw new JsonSyntaxException("hardness must be valid float number, got " + json.get("hardness"));
        var table = json.has("loot_table")
                ? ResourceLocation.parse(GsonHelper.getAsString(json, "loot_table"))
                : null;
        var items = new ArrayList<ItemStack>();
        if (json.has("display_drops")) {
            var drops = GsonHelper.getAsJsonArray(json, "display_drops");
            for (int i = 0; i < drops.size(); i++) {
                var drop = drops.get(i);
                items.add(drop.isJsonPrimitive()
                        ? new ItemStack(GsonHelper.convertToItem(drop, "item"))
                        : ShapedRecipe.itemStackFromJson(GsonHelper.convertToJsonObject(drop, "item stack")));
            }
        }
        return new Fruit(light, hardness, GsonHelper.getAsBoolean(json, "collision", false),
                GsonHelper.getAsBoolean(json, "right_click_harvest", false), table, items);
    }

    private Crop parse(JsonObject json, String source) {
        var stages = GsonHelper.getAsJsonObject(json, "stages");
        var list = new ArrayList<List<Rule>>();
        var defaults = json.has("default_conditions")
                ? ConditionSet.parse(json.get("default_conditions"))
                : ConditionSet.defaults();
        var survival = json.has("can_survive")
                ? TrellisConditions.parse(json.get("can_survive"))
                : List.of(TrellisConditions.notWaterLogged());
        if (lootData != null) TrellisConditions.validate(survival, lootData);
        if (stages.size() == 0)
            throw new JsonSyntaxException("stages must contain at least stage '0'");
        for (int i = 0; i < stages.size(); i++) {
            String stageKey = Integer.toString(i);
            String path = "stages." + stageKey;
            if (!stages.has(stageKey))
                throw new JsonSyntaxException("Missing required growth stage '" + path
                        + "'; stage keys must be consecutive starting at 0");
            var behaviors = GsonHelper.getAsJsonArray(stages, stageKey);
            List<Rule> rules = new ArrayList<>();
            long totalWeight = 0;
            long totalBonemealWeight = 0;
            for (int j = 0; j < behaviors.size(); j++) {
                var element = behaviors.get(j);
                String rulePath = path + "[" + j + "]";
                var behavior = GsonHelper.convertToJsonObject(element, "behavior");
                var rule = parseRule(behavior, defaults, stages.size() - 1);
                if (rule.bonemeal() != BonemealEffect.NONE) totalBonemealWeight += rule.bonemealWeight();
                if (totalBonemealWeight > Integer.MAX_VALUE)
                    throw new JsonSyntaxException(rulePath + ".bonemeal_weight raises total stage bonemeal weight above "
                            + Integer.MAX_VALUE);
                if (this != CLIENT && rule.bonemeal() != BonemealEffect.CUSTOM && behavior.has("bonemeal_conditions"))
                    LogUtils.getLogger().warn("{} at {}: bonemeal_conditions is ignored outside CUSTOM mode", source, rulePath);
                totalWeight += rule.weight();
                if (totalWeight > Integer.MAX_VALUE)
                    throw new JsonSyntaxException(rulePath + ".weight raises total stage weight to "
                            + totalWeight + " (maximum " + Integer.MAX_VALUE + ")");
                var warning = rule.action().warning();
                if (warning != null && this != CLIENT)
                    LogUtils.getLogger().warn("{} at {} ({}): {}", source, rulePath, rule.type(), warning);
                rules.add(rule);
            }
            list.add(List.copyOf(rules));
        }
        var seed = Ingredient.fromJson(GsonHelper.getNonNull(json, "seed"));
        return new Crop(seed, List.copyOf(list), defaults, survival);
    }

    private Rule parseRule(JsonObject behavior, ConditionSet defaults, int maxStage) {
        var rule = Rule.parse(behavior, defaults);
        rule.action().validate(maxStage);
        // LootDataManager has applied before this appended reload listener.
        // Client snapshots parse conditions for display, never evaluate them.
        if (lootData != null) {
            TrellisConditions.validate(rule.conditions(), lootData);
            TrellisConditions.validate(rule.bonemealConditions(), lootData);
        }
        if (rule.action() instanceof Yielding y
                && y.dynamic() != null
                && !fruits.containsKey(y.dynamic()))
            throw new JsonSyntaxException("Unknown fruit definition '" + y.dynamic()
                    + "' (missing, disabled, or invalid)");
        return rule;
    }

}
