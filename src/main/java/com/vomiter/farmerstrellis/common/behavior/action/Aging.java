package com.vomiter.farmerstrellis.common.behavior.action;


import com.google.gson.JsonObject;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.HolderLookup;
import com.vomiter.farmerstrellis.common.DataManager;

import java.util.List;

public record Aging(int amount, ItemStack matureItem) implements IActionWithProduct {
    public static Aging parse(JsonObject json, HolderLookup.Provider registries) {
        return new Aging(
                GsonHelper.getAsInt(json, "amount", 1),
                json.has("mature_item")
                        ? DataManager.parseStack(json.get("mature_item"), registries)
                        : ItemStack.EMPTY);
    }

    @Override
    public String warning() {
        return amount == 0 ? "amount is zero, so this rule cannot change the stage" : null;
    }

    @Override
    public List<ItemStack> getProducts(Context context) {
        var product = matureProduct(context.stage(), context.maxStage());
        return product.isEmpty() ? List.of() : List.of(product);
    }

    private int nextStage(int stage, int max) {
        return (int) Mth.clamp((long) stage + amount, 0L, (long) max);
    }

    @Override
    public boolean canChangeCrop(int stage, int maxStage) {
        return nextStage(stage, maxStage) != stage;
    }

    /** The recoverable item supplied by this action when it changes the growth stage. */
    public ItemStack matureProduct(int stage, int max) {
        int next = nextStage(stage, max);
        return next != stage ? matureItem.copy() : ItemStack.EMPTY;
    }

    @Override
    public boolean run(ServerLevel level, TrellisBlockEntity plant, boolean simulate, boolean bonemeal) {
        int max = plant.crop().max();
        int stage = plant.stage();
        int next = nextStage(stage, max);
        if (stage == next) return false;
        if (simulate) return true;
        if (!matureItem.isEmpty())
            plant.setRecoverableItem(matureItem.copy());
        plant.setStage(next);
        return true;
    }
}
