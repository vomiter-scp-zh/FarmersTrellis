package com.vomiter.farmerstrellis.common.behavior.action;


import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.gson.JsonObject;
import com.vomiter.farmerstrellis.TrellisConfig;
import com.vomiter.farmerstrellis.common.behavior.CropBehaviors;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.WeakHashMap;

public record Spreading(List<BlockPos> offsets, int initialStage, Integer resultStage)
        implements IAction {
    public static Spreading parse(JsonObject json) {
        return new Spreading(
                CropBehaviors.BehaviorTargets.directions(json, true),
                GsonHelper.getAsInt(json, "initial_stage", 0),
                json.has("result_stage") ? GsonHelper.getAsInt(json, "result_stage", 0) : null);
    }

    private static class BonemealTraverse implements AutoCloseable{
        static ThreadLocal<BonemealTraverse> current = new ThreadLocal<>();
        static final Cache<TrellisBlockEntity, BlockPos> bonemealablePosCache =
                CacheBuilder.newBuilder()
                        .weakKeys()
                        .expireAfterWrite(Duration.ofSeconds(1))
                        .build();

        final TrellisBlockEntity starting;
        HashSet<BlockPos> attempted;
        private int depth = 0;

        BonemealTraverse(TrellisBlockEntity starting){
            this.starting = starting;
            attempted = new HashSet<>();
            current.set(this);
            depth = 1;
        }

        public static BonemealTraverse traverse(TrellisBlockEntity plant){
            if (current.get() == null){
                return new BonemealTraverse(plant);
            }
            current.get().depth++;
            return current.get();
        }

        public static int getDepth(){
            return current.get().depth;
        }

        public static HashSet<BlockPos> getAttempted(){
            return current.get().attempted;
        }

        public static TrellisBlockEntity getStarting(){
            return current.get().starting;
        }

        @Nullable
        public static BlockPos getBonemealable(TrellisBlockEntity pos){
            return bonemealablePosCache.getIfPresent(pos);
        }

        @Override
        public void close(){
            if (--depth <= 0) current.remove();
        }
    }


    @Override
    public boolean canChangeCrop(int stage, int maxStage) {
        return !offsets.isEmpty();
    }

    @Override
    public String warning() {
        return offsets.isEmpty() ? "allowed_directions is empty, so this rule has no targets" : null;
    }

    @Override
    public void validate(int maxStage) {
        CropBehaviors.checkStage("initial_stage", initialStage, maxStage);
        CropBehaviors.checkStage("result_stage", resultStage, maxStage);
    }

    @Override
    public boolean run(ServerLevel level, TrellisBlockEntity plant, boolean simulate, boolean bonemeal) {
        try (var ignore = BonemealTraverse.traverse(plant)){
            if (simulate && BonemealTraverse.getDepth() == 1){
                BonemealTraverse.bonemealablePosCache.invalidate(plant);
            }
            boolean ordinarySpread = spread(level, plant, simulate);
            if (ordinarySpread) {
                return true;
            }
            var limitCount = TrellisConfig.BONEMEAL_SPREAD_LIMIT.get();
            if (bonemeal && BonemealTraverse.getAttempted().size() <= limitCount)
                return bonemealRelay(level, plant, simulate);
            return false;
        }
    }

    private boolean bonemealRelay(ServerLevel level, TrellisBlockEntity plant, boolean simulate) {
        BonemealTraverse.getAttempted().add(plant.getBlockPos());
        var bonemealable = BonemealTraverse.getBonemealable(plant);
        if (!simulate && bonemealable!= null){
            var blockentity = level.getBlockEntity(bonemealable);
            BonemealTraverse.bonemealablePosCache.invalidate(plant);
            if (blockentity instanceof TrellisBlockEntity child)
                return CropBehaviors.attempt(level, child, true, simulate);
        }
        if (!simulate) return false;

        var targets = CropBehaviors.BehaviorTargets.all(
                level, plant, offsets,
                        p ->
                                !BonemealTraverse.getAttempted().contains(p) &&
                                level.getBlockEntity(p) instanceof TrellisBlockEntity child
                                && child.cropId() != null
                                && child.cropId().equals(plant.cropId())
                                && plant.crop().canSurvive(level, child)
        );
        boolean changed = false;
        for (var pos : targets) {
            if (BonemealTraverse.getAttempted().contains(pos)) continue;
            var child = (TrellisBlockEntity) level.getBlockEntity(pos);
            if (CropBehaviors.attempt(level, child, true, simulate)) {
                BonemealTraverse.bonemealablePosCache.asMap().putIfAbsent(
                        BonemealTraverse.getStarting(), pos);
                return true;
            }
        }
        return changed;
    }

    private boolean spread(ServerLevel level, TrellisBlockEntity plant, boolean simulate) {
        var crop = plant.crop();
        var pos = CropBehaviors.BehaviorTargets.choose(
                level, plant, offsets,
                p -> level.getBlockEntity(p) instanceof TrellisBlockEntity child
                        && child.cropId() == null && crop.canSurvive(level, child), simulate);
        if (pos == null) return false;
        if (simulate) return true;
        var child = (TrellisBlockEntity) Objects.requireNonNull(level.getBlockEntity(pos));
        child.plant(plant.cropId(), initialStage, ItemStack.EMPTY);
        if (resultStage != null) plant.setStage(resultStage);
        return true;
    }

}
