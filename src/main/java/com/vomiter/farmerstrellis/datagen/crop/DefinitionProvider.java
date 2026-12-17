package com.vomiter.farmerstrellis.datagen.crop;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import com.vomiter.farmerstrellis.common.condition.TrellisConditions;
import com.vomiter.farmerstrellis.FarmersTrellis;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Serializes typed definitions for formats without a built-in provider. */
abstract class DefinitionProvider<T> implements DataProvider {
    private static final Gson GSON = TrellisConditions.gson();
    private final PackOutput.PathProvider paths;
    private final Map<ResourceLocation, T> definitions = new LinkedHashMap<>();
    private final Map<ResourceLocation, ICondition[]> conditions = new LinkedHashMap<>();

    protected DefinitionProvider(PackOutput output, String folder) {
        this(output, PackOutput.Target.DATA_PACK, folder);
    }

    protected DefinitionProvider(PackOutput output, PackOutput.Target target, String folder) {
        paths = output.createPathProvider(target, folder);
    }

    protected abstract void build();

    protected final void add(String name, T definition, ICondition... conditions) {
        if (definitions.putIfAbsent(FarmersTrellis.id(name), definition) != null)
            throw new IllegalArgumentException("Duplicate definition: " + name);
        this.conditions.put(FarmersTrellis.id(name), conditions);
    }

    @Override
    public final CompletableFuture<?> run(CachedOutput cache) {
        definitions.clear();
        conditions.clear();
        build();
        return CompletableFuture.allOf(definitions.entrySet().stream()
                .map(entry -> DataProvider.saveStable(cache, serialize(entry.getKey(), entry.getValue()),
                        paths.json(entry.getKey())))
                .toArray(CompletableFuture[]::new));
    }
    private JsonObject serialize(ResourceLocation id, T definition) {
        var json = GSON.toJsonTree(definition).getAsJsonObject();
        var required = conditions.get(id);
        if (required.length > 0) json.add("forge:conditions", CraftingHelper.serialize(required));
        return json;
    }
}
