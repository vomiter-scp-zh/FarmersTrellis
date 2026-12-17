package com.vomiter.farmerstrellis.common.behavior.action;

import static com.vomiter.farmerstrellis.common.block.fruit.TrellisFruitBlock.PEDICLE;

import com.google.gson.*;

import com.vomiter.farmerstrellis.common.DataManager;
import com.vomiter.farmerstrellis.common.behavior.CropBehaviors;
import com.vomiter.farmerstrellis.common.block.fruit.TrellisFruitBlock;
import com.vomiter.farmerstrellis.common.block.fruit.DynamicTrellisFruitBlock;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import com.vomiter.farmerstrellis.common.block.fruit.TrellisFruitBlockEntity;
import com.vomiter.farmerstrellis.registry.TrellisBlocks;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

public record Yielding(
        Integer resultStage,
        BlockState state,
        ResourceLocation dynamic,
        List<BlockPos> offsets,
        int limit)
        implements IActionWithProduct {
    public static Yielding parse(JsonObject json) {
        var fruit = GsonHelper.getAsJsonObject(json, "fruit");
        var key =
                fruit.has("dynamic")
                        ? ResourceLocation.parse(GsonHelper.getAsString(fruit, "dynamic"))
                        : null;
        var block =
                key == null
                        ? ForgeRegistries.BLOCKS.getValue(
                                ResourceLocation.parse(GsonHelper.getAsString(fruit, "block")))
                        : TrellisBlocks.DYNAMIC_FRUIT.get();
        if (block == null || block.defaultBlockState().isAir())
            throw new JsonSyntaxException("Missing fruit block " + fruit);
        var state = block.defaultBlockState();
        if (fruit.has("properties"))
            for (var entry : GsonHelper.getAsJsonObject(fruit, "properties").entrySet())
                state =
                        apply(
                                state,
                                block.getStateDefinition().getProperty(entry.getKey()),
                                GsonHelper.convertToString(entry.getValue(), "fruit property " + entry.getKey()));
        return new Yielding(
                json.has("result_stage") ? GsonHelper.getAsInt(json, "result_stage", 0) : null,
                state,
                key,
                CropBehaviors.BehaviorTargets.directions(json, false),
                GsonHelper.getAsInt(json, "max_fruits", Integer.MAX_VALUE));
    }

    private static <T extends Comparable<T>> BlockState apply(
            BlockState state, Property<T> property, String value) {
        if (property == null) throw new JsonSyntaxException("Unknown property on " + state);
        return state.setValue(property, property.getValue(value).orElseThrow(() ->
                new JsonSyntaxException("Invalid value '" + value + "' for property '" + property.getName() + "' on " + state)));
    }

    private BlockState target(BlockPos pos, TrellisBlockEntity trellisBlockEntity) {
        if (!state.hasProperty(PEDICLE)) return state;
        var delta = trellisBlockEntity.getBlockPos().subtract(pos);
        return state.setValue(
                PEDICLE, Direction.fromDelta(delta.getX(), delta.getY(), delta.getZ()));
    }

    private int count(ServerLevel level, TrellisBlockEntity trellisBlockEntity) {
        int count = 0;
        for (var face : Direction.values()) {
            var at = trellisBlockEntity.getBlockPos().relative(face);
            if (!level.hasChunkAt(at)) continue;
            var current = level.getBlockState(at);
            if (current.is(state.getBlock())
                    && current.getValue(PEDICLE) == face.getOpposite()
                    && (dynamic == null
                            || level.getBlockEntity(at) instanceof TrellisFruitBlockEntity f && dynamic.equals(f.id)))
                count++;
        }
        return count;
    }

    @Override
    public boolean canChangeCrop(int stage, int maxStage) {
        return limit > 0 && !offsets.isEmpty();
    }

    @Override
    public String warning() {
        return offsets.isEmpty() ? "allowed_directions is empty, so this rule has no targets" : null;
    }

    @Override
    public void validate(int maxStage) {
        if (limit < 0) throw new JsonSyntaxException("max_fruits must be nonnegative, got " + limit);
        CropBehaviors.checkStage("result_stage", resultStage, maxStage);
    }

    @Override
    public List<ItemStack> getProducts(Context context) {
        if (limit == 0 || offsets.isEmpty()) return List.of();
        if (dynamic != null) return context.data().fruitItems(dynamic);
        var stack = state.getBlock() instanceof TrellisFruitBlock block
                ? block.getFruitItem(context.level(), context.pos())
                : new ItemStack(state.getBlock());
        return stack.isEmpty() ? List.of() : List.of(stack);
    }

    @Override
    public boolean run(ServerLevel level, TrellisBlockEntity trellisBlockEntity, boolean simulate, boolean bonemeal) {
        var key = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        var origin = trellisBlockEntity.getBlockPos();
        if (!simulate) trellisBlockEntity.refreshExternalFruits(level);
        boolean attached = state.hasProperty(PEDICLE);
        int fruits = attached ? count(level, trellisBlockEntity)
                : simulate ? trellisBlockEntity.externalFruitCount(level, key) : trellisBlockEntity.externalFruitCount(key);
        if (fruits >= limit) return false;
        var pos =
                CropBehaviors.BehaviorTargets.choose(
                        level,
                        trellisBlockEntity,
                        offsets,
                        p -> level.isEmptyBlock(p) && target(p, trellisBlockEntity).canSurvive(level, p), simulate);
        if (pos == null) return false;
        var placed = target(pos, trellisBlockEntity);
        if (dynamic != null) {
            var definition = DataManager.SERVER.fruits.get(dynamic);
            if (definition == null) return false;
            placed = placed.setValue(DynamicTrellisFruitBlock.LIGHT, definition.light());
        }
        if (simulate) return true;
        if (!level.setBlock(pos, placed, 3)) return false;
        if (dynamic != null && level.getBlockEntity(pos) instanceof TrellisFruitBlockEntity f) {
            f.id = dynamic;
            f.setChanged();
            level.sendBlockUpdated(pos, f.getBlockState(), f.getBlockState(), 3);
        }
        if (!attached) trellisBlockEntity.trackExternalFruit(pos.subtract(origin), key);
        if (resultStage != null) trellisBlockEntity.setStage(resultStage);
        return true;
    }
}
