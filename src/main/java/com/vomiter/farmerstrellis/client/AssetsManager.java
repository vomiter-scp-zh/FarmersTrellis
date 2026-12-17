package com.vomiter.farmerstrellis.client;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;

import java.util.*;
import java.util.function.Consumer;

public final class AssetsManager {
    static final Map<ResourceLocation, NavigableMap<Integer, List<CropVariant>>> crops =
            new HashMap<>();
    static final Map<ResourceLocation, Map<String, ResourceLocation>> fruits =
            new HashMap<>();

    public static void load(ResourceManager manager, Consumer<ResourceLocation> register) {
        crops.clear();
        fruits.clear();
        Map<ResourceLocation, JsonElement> files = new HashMap<>();
        SimpleJsonResourceReloadListener.scanDirectory(manager, "trellis", new Gson(), files);
        files.forEach(
                (key, json) -> {
                    var stages = new TreeMap<Integer, List<CropVariant>>();
                    var entries = json.getAsJsonObject().getAsJsonObject("stages");
                    for (var entry : entries.entrySet()) {
                        var variants = CropVariant.parse(entry.getValue());
                        stages.put(Integer.parseInt(entry.getKey()), variants);
                        for (var variant : variants) register.accept(variant.model());
                    }
                    crops.put(key, stages);
                });
        files.clear();
        SimpleJsonResourceReloadListener.scanDirectory(manager, "trellis_fruit", new Gson(), files);
        files.forEach(
                (key, json) -> {
                    Map<String, ResourceLocation> models = new HashMap<>();
                    var obj = json.getAsJsonObject();
                    models.put("model", ResourceLocation.parse(obj.get("model").getAsString()));
                    if (obj.has("horizontal"))
                        models.put("horizontal", ResourceLocation.parse(obj.get("horizontal").getAsString()));
                    if (obj.has("overrides"))
                        obj.getAsJsonObject("overrides")
                                .entrySet()
                                .forEach(
                                        e ->
                                                models.put(
                                                        e.getKey(),
                                                        ResourceLocation.parse(
                                                                e.getValue().getAsString())));
                    models.values().forEach(register::accept);
                    fruits.put(key, models);
                });
    }

}
