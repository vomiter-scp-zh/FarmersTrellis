package com.vomiter.farmerstrellis.common.block.fruit;

import com.vomiter.farmerstrellis.client.TrellisModels;
import com.vomiter.farmerstrellis.common.DataManager;
import com.vomiter.farmerstrellis.registry.TrellisBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

public class TrellisFruitBlockEntity extends BlockEntity {
    public ResourceLocation id;

    public TrellisFruitBlockEntity(BlockPos pos, BlockState state) {
        super(TrellisBlockEntities.FRUIT.get(), pos, state);
    }

    public DataManager.Fruit definition() {
        return (level.isClientSide ? DataManager.CLIENT : DataManager.SERVER).fruits.get(id);
    }

    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        id = tag.contains("TrellisFruitBlockEntity") ? ResourceLocation.parse(tag.getString("TrellisFruitBlockEntity")) : null;
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
        }
    }

    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (id != null) tag.putString("TrellisFruitBlockEntity", id.toString());
    }

    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public ModelData getModelData() {
        return ModelData.builder().with(TrellisModels.KEY, new TrellisModels.Visual(id, 0)).build();
    }
}
