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
    private static ThreadLocal<Boolean> isBonemealable = ThreadLocal.withInitial(() -> false);

    @Override
    public boolean run(ServerLevel level, TrellisBlockEntity plant, boolean simulate, boolean bonemeal) {
        boolean ordinarySpread = spread(level, plant, simulate);
        if (ordinarySpread) {
            isBonemealable.set(true);
            return true;
        }
        var limitConfig = TrellisConfig.BONEMEAL_SPREAD_LIMIT.get();
        var limitCount = (limitConfig * 2 + 1) ^ 3;
        if (bonemeal && bonemealApplied.get().size() <= limitCount){
            boolean isFirstBonmealedBlock = bonemealApplied.get().isEmpty();
            try {
                bonemealApplied.get().add(plant.getBlockPos());
                if (isBonemealable.get()){
                    return true;
                }
                if (!isFirstBonmealedBlock){
                    CropBehaviors.BehaviorTargets.all(
                            level, plant, offsets,
                            p -> level.getBlockEntity(p) instanceof TrellisBlockEntity child
                                    && child.cropId() == plant.cropId() && plant.crop().canSurvive(level, child), simulate)
                            .forEach(pos -> {
                                CropBehaviors.attempt(level, (TrellisBlockEntity) level.getBlockEntity(pos), simulate, bonemeal);
                            });
                    ;
                    return false;
                }
            }
            finally {
                if (isFirstBonmealedBlock){
                    bonemealApplied.remove();
                }
            }
        }


        return spread(level, plant, simulate);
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
