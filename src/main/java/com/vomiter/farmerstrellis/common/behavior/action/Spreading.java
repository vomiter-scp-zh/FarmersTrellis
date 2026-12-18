package com.vomiter.farmerstrellis.common.behavior.action;


import com.google.gson.JsonObject;
import com.vomiter.farmerstrellis.TrellisConfig;
import com.vomiter.farmerstrellis.common.behavior.CropBehaviors;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record Spreading(List<BlockPos> offsets, int initialStage, Integer resultStage)
        implements IAction {
    public static Spreading parse(JsonObject json) {
        return new Spreading(
                CropBehaviors.BehaviorTargets.directions(json, true),
                GsonHelper.getAsInt(json, "initial_stage", 0),
                json.has("result_stage") ? GsonHelper.getAsInt(json, "result_stage", 0) : null);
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

    private static ThreadLocal<HashSet<BlockPos>> bonemealApplied = ThreadLocal.withInitial(HashSet::new);
    private static ThreadLocal<BlockPos> bonemealablePos = ThreadLocal.withInitial(() -> null);
    private static ThreadLocal<BlockPos> bonemealStartPos = ThreadLocal.withInitial(() -> null);

    @Override
    public boolean run(ServerLevel level, TrellisBlockEntity plant, boolean simulate, boolean bonemeal) {
        boolean isFirstBonmealedBlock = bonemealApplied.get().isEmpty();
        if (isFirstBonmealedBlock){
            bonemealStartPos.set(plant.getBlockPos());
        }
        if (isFirstBonmealedBlock && simulate) bonemealablePos.remove();

        boolean ordinarySpread = spread(level, plant, simulate);
        try{
            if (ordinarySpread) {
                return true;
            }
            var limitCount = TrellisConfig.BONEMEAL_SPREAD_LIMIT.get();
            if (bonemeal && bonemealApplied.get().size() <= limitCount)
                return bonemealRelay(level, plant, simulate);
            return bonemealablePos.get() != null;
        }
        finally {
            if (plant.getBlockPos() == bonemealStartPos.get()){
                bonemealApplied.remove();
                bonemealStartPos.remove();
            }
        }

    }

    private boolean bonemealRelay(ServerLevel level, TrellisBlockEntity plant, boolean simulate) {
        bonemealApplied.get().add(plant.getBlockPos());
        if (simulate && bonemealablePos.get() != null){
            return true;
        }
        if (!simulate && bonemealablePos.get()!= null){
            try{
                var blockentity = level.getBlockEntity(bonemealablePos.get());
                bonemealablePos.remove();
                if (blockentity instanceof TrellisBlockEntity child)
                    return CropBehaviors.attempt(level, child, true, simulate);
            } finally {
                bonemealablePos.remove();
            }
        }
        if (!simulate) return false;

        var targets = CropBehaviors.BehaviorTargets.all(
                level, plant, offsets,
                        p ->
                                !bonemealApplied.get().contains(p) &&
                                level.getBlockEntity(p) instanceof TrellisBlockEntity child
                                && child.cropId() != null
                                && child.cropId().equals(plant.cropId())
                                && plant.crop().canSurvive(level, child)
        );
        boolean changed = false;
        for (var pos : targets) {
            if (bonemealApplied.get().contains(pos)) continue;
            var child = (TrellisBlockEntity) level.getBlockEntity(pos);
            if (CropBehaviors.attempt(level, child, true, simulate)) {
                if (bonemealablePos.get() == null) bonemealablePos.set(pos);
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
