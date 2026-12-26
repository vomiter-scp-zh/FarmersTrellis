package com.vomiter.farmerstrellis.common.block.trellis;

import com.mojang.serialization.Dynamic;
import com.vomiter.farmerstrellis.client.TrellisModels;
import com.vomiter.farmerstrellis.common.DataManager;
import com.vomiter.farmerstrellis.registry.TrellisBlockEntities;
import net.minecraft.SharedConstants;
import net.minecraft.core.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.*;

public class TrellisBlockEntity extends BlockEntity {
    private ResourceLocation cropId;
    private final Map<BlockPos, ResourceLocation> external = new HashMap<>();
    private int stage;
    private int moisture;

    public int moisture() {
        return moisture;
    }

    void setMoisture(int value) {
        moisture = value;
        setChanged();
    }

    private ItemStack recoverableItem = ItemStack.EMPTY;

    public TrellisBlockEntity(BlockPos pos, BlockState state) {
        super(TrellisBlockEntities.TRELLIS.get(), pos, state);
    }

    public ResourceLocation cropId() {
        return cropId;
    }

    public int stage() {
        var def = crop();
        return def == null ? stage : Math.max(0, Math.min(stage, def.max()));
    }

    /** for datapack changes */
    public int normalizeStage(DataManager.Crop def) {
        int bounded = Math.max(0, Math.min(stage, def.max()));
        if (stage != bounded) setStage(bounded);
        return bounded;
    }

    public void refreshExternalFruits(ServerLevel level) {
        if (external.entrySet().removeIf(entry -> {
            var at = worldPosition.offset(entry.getKey());
            return level.hasChunkAt(at)
                    && !level.getBlockState(at).is(Objects.requireNonNull(BuiltInRegistries.BLOCK.get(entry.getValue())));
        })) setChanged();
    }

    public int externalFruitCount(ServerLevel level, ResourceLocation block) {
        int count = 0;
        var fruit = BuiltInRegistries.BLOCK.get(block);
        for (var entry : external.entrySet()) {
            if (!block.equals(entry.getValue())) continue;
            var at = worldPosition.offset(entry.getKey());
            if (!level.hasChunkAt(at) || level.getBlockState(at).is(fruit)) count++;
        }
        return count;
    }

    public int externalFruitCount(ResourceLocation block) {
        return Collections.frequency(external.values(), block);
    }

    public void trackExternalFruit(BlockPos offset, ResourceLocation block) {
        external.put(offset.immutable(), block);
        setChanged();
    }

    public ItemStack recoverableItem() {
        return recoverableItem;
    }

    public void setRecoverableItem(ItemStack item) {
        recoverableItem = item;
        setChanged();
    }

    public DataManager.Crop crop() {
        if (cropId == null || level == null) return null;
        return (level.isClientSide ? DataManager.CLIENT : DataManager.SERVER).crops.get(cropId);
    }

    public void setStage(int next) {
        stage = next;
        changed();
    }

    public void plant(ResourceLocation id, int initial, ItemStack item) {
        cropId = id;
        stage = initial;
        recoverableItem = item;
        level.setBlock(worldPosition, getBlockState().setValue(TrellisBlock.OCCUPIED, true), 3);
        TrellisHelpers.Irrigation.refresh((ServerLevel) level, this);
        changed();
    }

    public void prune(Direction face) {
        Block.popResourceFromFace(level, worldPosition, face, recoverableItem);
        clearCrop();
    }

    void clearCrop() {
        cropId = null;
        external.clear();
        stage = 0;
        moisture = 0;
        recoverableItem = ItemStack.EMPTY;
        level.setBlock(worldPosition, getBlockState().setValue(TrellisBlock.OCCUPIED, false), 3);
        changed();
    }

    void changed() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (cropId != null) {
            tag.putString("Crop", cropId.toString());
            var positions = new CompoundTag();
            external.forEach(
                    (pos, id) -> positions.putString(Long.toString(pos.asLong()), id.toString()));
            tag.put("External", positions);
            tag.putInt("Stage", stage);
            tag.putInt("Moisture", moisture);
            tag.put("Recoverable", recoverableItem.saveOptional(registries));
        }
    }

    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        external.clear();
        var positions = tag.getCompound("External");
        for (var key : positions.getAllKeys())
            external.put(
                    BlockPos.of(Long.parseLong(key)),
                    ResourceLocation.parse(positions.getString(key)));
        cropId = tag.contains("Crop") ? ResourceLocation.parse(tag.getString("Crop")) : null;
        stage = tag.getInt("Stage");
        moisture = tag.getInt("Moisture");
        recoverableItem = readRecoverable(registries, tag.getCompound("Recoverable"));
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
        }
    }

    private static ItemStack readRecoverable(HolderLookup.Provider registries, CompoundTag compoundTag) {
        // Vanilla's chunk fixer does not know about our nested 1.20.1 ItemStack.
        if (compoundTag.contains("Count", Tag.TAG_BYTE)) {
            if (compoundTag.getByte("Count") <= 0) return ItemStack.EMPTY;
            var oldStack = new Dynamic<>(NbtOps.INSTANCE, compoundTag);
            var upgraded = DataFixers.getDataFixer().update(References.ITEM_STACK, oldStack, 3465,
                    SharedConstants.getCurrentVersion().getDataVersion().getVersion());
            return ItemStack.parse(registries, upgraded.getValue()).orElse(ItemStack.EMPTY);
        }
        return ItemStack.parseOptional(registries, compoundTag);
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putInt("Stage", stage);
        if (cropId != null) tag.putString("Crop", cropId.toString());
        return tag;
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public ModelData getModelData() {
        return ModelData.builder().with(TrellisModels.KEY, new TrellisModels.Visual(cropId, stage())).build();
    }
}
