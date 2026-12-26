package com.vomiter.farmerstrellis.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.math.Transformation;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.client.resources.model.WeightedBakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.client.model.QuadTransformers;

import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public record CropVariant(ResourceLocation model, int weight, int y) {
    public static List<CropVariant> parse(JsonElement value) {
        if (!value.isJsonArray()) return List.of(read(value));
        var variants = new ArrayList<CropVariant>();
        long total = 0;
        for (var entry : value.getAsJsonArray()) {
            var variant = read(entry);
            variants.add(variant);
            total += variant.weight();
        }
        if (total == 0 || total > Integer.MAX_VALUE)
            throw new JsonParseException("Invalid crop variant weight total: " + total);
        return List.copyOf(variants);
    }

    private static CropVariant read(JsonElement entry) {
        if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString())
            return new CropVariant(ResourceLocation.parse(entry.getAsString()), 1, 0);
        if (!entry.isJsonObject() || !entry.getAsJsonObject().has("model"))
            throw new JsonParseException("Expected a crop model or variant with a model");
        var obj = entry.getAsJsonObject();
        var model = ResourceLocation.parse(obj.get("model").getAsString());
        int weight = obj.has("weight") ? obj.get("weight").getAsBigDecimal().intValueExact() : 1;
        int y = obj.has("y") ? obj.get("y").getAsBigDecimal().intValueExact() : 0;
        if (weight < 1 || y < 0 || y > 270 || y % 90 != 0)
            throw new JsonParseException("Expected positive weight and y = 0/90/180/270 for " + model);
        return new CropVariant(model, weight, y);
    }

    public static BakedModel bake(List<CropVariant> variants, Map<ModelResourceLocation, BakedModel> models) {
        var builder = new WeightedBakedModel.Builder();
        for (var variant : variants) {
            var source = models.get(ModelResourceLocation.standalone(variant.model()));
            if (source != null) builder.add(variant.rotate(source), variant.weight());
        }
        return builder.build();
    }

    private BakedModel rotate(BakedModel source) {
        if (y == 0) return source;
        var rotation = switch (y) {
            case 90 -> Rotation.CLOCKWISE_90;
            case 180 -> Rotation.CLOCKWISE_180;
            case 270 -> Rotation.COUNTERCLOCKWISE_90;
            default -> throw new IllegalArgumentException("Invalid crop rotation: " + y);
        };
        var transform = new Matrix4f().translation(.5f, .5f, .5f)
                .rotateY((float) Math.toRadians(-y))
                .translate(-.5f, -.5f, -.5f);
        var transformer = QuadTransformers.applying(new Transformation(transform));
        // NeoForge transforms vertex data but leaves the quad's lighting direction unchanged.
        Function<BakedQuad, BakedQuad> rotateFace = quad -> new BakedQuad(
                transformer.process(quad).getVertices(), quad.getTintIndex(),
                rotation.rotate(quad.getDirection()), quad.getSprite(),
                quad.isShade(), quad.hasAmbientOcclusion());
        var culled = new EnumMap<Direction, List<BakedQuad>>(Direction.class);
        for (var side : Direction.values())
            culled.put(rotation.rotate(side), faces(source, side, rotateFace));
        return new SimpleBakedModel(
                faces(source, null, rotateFace), culled, source.useAmbientOcclusion(),
                source.isGui3d(), source.usesBlockLight(), source.getParticleIcon(),
                source.getTransforms(), source.getOverrides());
    }

    private static List<BakedQuad> faces(BakedModel source, Direction side,
            Function<BakedQuad, BakedQuad> rotateFace) {
        return source.getQuads(null, side, RandomSource.create(0)).stream().map(rotateFace).toList();
    }
}
