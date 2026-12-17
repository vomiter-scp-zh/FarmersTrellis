package com.vomiter.farmerstrellis.common.behavior;

import com.vomiter.farmerstrellis.common.DataManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** for recipe viewers */
public interface IActionWithProduct extends CropBehaviors.Action {
    record Context(int stage, int maxStage, DataManager data, @Nullable Level level, BlockPos pos) {}

    List<ItemStack> getProducts(Context context);
}
