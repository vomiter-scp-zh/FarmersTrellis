package com.vomiter.farmerstrellis.client;

import com.vomiter.farmerstrellis.registry.TrellisBlocks;
import com.mojang.math.Transformation;

import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlock;
import com.vomiter.farmerstrellis.common.block.fruit.TrellisFruitBlock;
import com.vomiter.farmerstrellis.common.block.fruit.DynamicTrellisFruitBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.*;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

import java.util.*;

@EventBusSubscriber(
        modid = FarmersTrellis.MOD_ID,
        value = Dist.CLIENT)
public final class TrellisModels {
    public static final ModelProperty<Visual> KEY = new ModelProperty<>();

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        AssetsManager.load(Minecraft.getInstance().getResourceManager(), id -> event.register(ModelResourceLocation.standalone(id)));
    }

    @SubscribeEvent
    public static void bake(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        Map<Direction, BakedModel> fruitModels = new EnumMap<>(Direction.class);
        for (var block : List.of(TrellisBlocks.TRELLIS.get(), TrellisBlocks.DYNAMIC_FRUIT.get())) {
            for (var state : block.getStateDefinition().getPossibleStates()) {
                var key = BlockModelShaper.stateToModelLocation(state);
                models.computeIfPresent(key, (k, base) -> {
                    if (!state.is(TrellisBlocks.DYNAMIC_FRUIT.get())) return new Combined(base, models, state);
                    // Light levels share geometry for each pedicle direction.
                    return fruitModels.computeIfAbsent(state.getValue(TrellisFruitBlock.PEDICLE),
                            face -> new Combined(base, models, state));
                });
            }
        }
    }

    private static class Combined extends BakedModelWrapper<BakedModel> {
        private final Map<ResourceLocation, List<BakedQuad>> fruitQuads = new HashMap<>();
        private final Map<ResourceLocation, NavigableMap<Integer, BakedModel>> stages =
                new HashMap<>();

        Combined(BakedModel base, Map<ModelResourceLocation, BakedModel> models, BlockState state) {
            super(base);
            if (state.getBlock() instanceof TrellisBlock) {
                AssetsManager.crops.forEach((id, definitions) -> {
                    var baked = new TreeMap<Integer, BakedModel>();
                    definitions.forEach((stage, variants) ->
                            baked.put(stage, CropVariant.bake(variants, models)));
                    stages.put(id, baked);
                });
                return;
            }
            var face = state.getValue(TrellisFruitBlock.PEDICLE);
            // Side models point north. Keep the fruit upright for every pedicle.
            int yaw = switch (face) {
                case EAST -> -90;
                case SOUTH -> 180;
                case WEST -> 90;
                default -> 0;
            };
            var transform =
                    new Matrix4f()
                            .translation(.5f, .5f, .5f)
                            .rotateY((float) Math.toRadians(yaw))
                            .translate(-.5f, -.5f, -.5f);
            var rotate = QuadTransformers.applying(new Transformation(transform));
            AssetsManager.fruits.forEach(
                    (key, variants) -> {
                        var override = variants.get(face.getName());
                        var baseModel = face.getAxis().isHorizontal()
                                ? variants.getOrDefault("horizontal", variants.get("model"))
                                : variants.get("model");
                        var model = models.get(ModelResourceLocation.standalone(override != null ? override : baseModel));
                        if (model == null) return;
                        var quads = new ArrayList<BakedQuad>();
                        var random = RandomSource.create(0);
                        quads.addAll(model.getQuads(null, null, random));
                        for (var side : Direction.values())
                            quads.addAll(model.getQuads(null, side, random));
                        fruitQuads.put(key, override == null && yaw != 0
                                ? quads.stream().map(quad -> new BakedQuad(
                                        rotate.process(quad).getVertices(), quad.getTintIndex(),
                                        Direction.rotate(transform, quad.getDirection()),
                                        quad.getSprite(), quad.isShade(),
                                        quad.hasAmbientOcclusion())).toList()
                                : quads);
                    });
        }

        public ChunkRenderTypeSet getRenderTypes(
                BlockState state, RandomSource random, ModelData data) {
            return ChunkRenderTypeSet.of(RenderType.cutout());
        }

        public @NotNull List<BakedQuad> getQuads(
                BlockState state,
                Direction side,
                @NotNull RandomSource random,
                ModelData data,
                RenderType layer) {
            var visual = data.get(KEY);
            var base = originalModel.getQuads(state, side, random);
            if (visual == null || visual.id() == null) return base;
            if (state.getBlock() instanceof DynamicTrellisFruitBlock)
                return side == null ? fruitQuads.getOrDefault(visual.id(), base) : List.of();
            var crop = stages.get(visual.id());
            if (crop == null) return base;
            var stage = crop.floorEntry(visual.stage());
            if (stage == null || stage.getValue() == null) return base;
            var result = new ArrayList<>(base);
            for (var quad : stage.getValue().getQuads(state, side, random, data, layer)) {
                result.add(quad.hasAmbientOcclusion()
                        ? new BakedQuad(quad.getVertices(), quad.getTintIndex(),
                                quad.getDirection(), quad.getSprite(), quad.isShade(), false)
                        : quad);
            }
            return result;
        }
    }

    public record Visual(ResourceLocation id, int stage) {
    }
}
