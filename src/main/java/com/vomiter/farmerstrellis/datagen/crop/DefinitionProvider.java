package com.vomiter.farmerstrellis.datagen.crop;

import com.google.gson.Gson;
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

    protected DefinitionProvider(PackOutput output, String folder) {
        this(output, PackOutput.Target.DATA_PACK, folder);
    }

    protected DefinitionProvider(PackOutput output, PackOutput.Target target, String folder) {
        paths = output.createPathProvider(target, folder);
    }

    protected abstract void build();

    protected final void add(String name, T definition) {
        if (definitions.putIfAbsent(FarmersTrellis.id(name), definition) != null)
            throw new IllegalArgumentException("Duplicate definition: " + name);
    }

    @Override
    public final CompletableFuture<?> run(CachedOutput cache) {
        definitions.clear();
        build();
        return CompletableFuture.allOf(definitions.entrySet().stream()
                .map(entry -> DataProvider.saveStable(cache, GSON.toJsonTree(entry.getValue()),
                        paths.json(entry.getKey())))
                .toArray(CompletableFuture[]::new));
    }
}
