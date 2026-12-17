package com.vomiter.farmerstrellis.common.behavior.action;

import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.function.Consumer;

public interface IAction {
    boolean run(ServerLevel level, TrellisBlockEntity trellisBlockEntity, boolean simulate, boolean bonemeal);

    default boolean runBonemeal(ServerLevel level, TrellisBlockEntity plant, Consumer<BlockPos> followups) {
        return run(level, plant, false, true);
    }

    /**
     * Whether this action can have an effect before checking conditions or the world.
     */
    default boolean canChangeCrop(int stage, int maxStage) {
        return true;
    }

    default void validate(int maxStage) {
    }

    /**
     * Nonfatal loading diagnostic, or null if no warning applies.
     */
    default String warning() {
        return null;
    }
}
