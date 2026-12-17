package com.vomiter.farmerstrellis.common.behavior.action;


import com.google.gson.JsonObject;
import com.vomiter.farmerstrellis.TrellisConfig;
import com.vomiter.farmerstrellis.common.behavior.CropBehaviors;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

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

    @Override
    public boolean run(ServerLevel level, TrellisBlockEntity plant, boolean simulate, boolean bonemeal) {
        return spread(level, plant, simulate, pos -> {});
    }

    @Override
    public boolean runBonemeal(ServerLevel level, TrellisBlockEntity plant, Consumer<BlockPos> followups) {
        boolean mature = plant.stage() == plant.definition().max();
        return spread(level, plant, false, mature ? followups : pos -> {});
    }

    private boolean spread(ServerLevel level, TrellisBlockEntity plant, boolean simulate, Consumer<BlockPos> followups) {
        var crop = plant.definition();
        var pos = CropBehaviors.BehaviorTargets.choose(
                level, plant, offsets,
                p -> level.getBlockEntity(p) instanceof TrellisBlockEntity child
                        && child.crop() == null && crop.canSurvive(level, child), simulate);
        if (pos == null) return false;
        if (simulate) return true;
        var child = (TrellisBlockEntity) Objects.requireNonNull(level.getBlockEntity(pos));
        child.plant(plant.crop(), initialStage, ItemStack.EMPTY);
        if (resultStage != null) plant.setStage(resultStage);
        followups.accept(pos);
        return true;
    }

    /** The shared propagation state for one use of bone meal, across all of its starting attempts. */
    public static final class BonemealFollowups implements Consumer<BlockPos> {
        private final int limit = TrellisConfig.BONEMEAL_SPREAD_LIMIT.get();
        private final ArrayList<BlockPos> pending = new ArrayList<>();
        private int next;
        private int followed;

        @Override
        public void accept(BlockPos pos) {
            if (limit > 0 && !pending.contains(pos)) pending.add(pos.immutable());
        }

        public void drain(ServerLevel level) {
            // A successful spread can append another position while the list is being drained.
            while (followed < limit && next < pending.size()) {
                var pos = pending.get(next++);
                if (level.getBlockEntity(pos) instanceof TrellisBlockEntity child
                        && CropBehaviors.attempt(level, child, true, false, this)) followed++;
            }
        }
    }
}
