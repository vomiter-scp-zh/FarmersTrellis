package com.vomiter.farmerstrellis.common.behavior;


import com.google.gson.JsonObject;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Objects;

public record Spreading(List<BlockPos> offsets, int initialStage, Integer resultStage)
        implements CropBehaviors.Action {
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

    @Override
    public boolean run(ServerLevel level, TrellisBlockEntity plant) {
        var pos = CropBehaviors.BehaviorTargets.choose(
                level, plant, offsets,
                p -> level.getBlockEntity(p) instanceof TrellisBlockEntity child
                        && child.crop() == null);
        if (pos == null) return false;
        ((TrellisBlockEntity) Objects.requireNonNull(level.getBlockEntity(pos)))
                .plant(plant.crop(), initialStage, ItemStack.EMPTY);
        if (resultStage != null) plant.setStage(resultStage);
        return true;
    }
}
