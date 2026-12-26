package com.vomiter.farmerstrellis.datagen;

import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.common.block.fruit.TrellisFruitBlock;
import com.vomiter.farmerstrellis.registry.TrellisBlocks;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

final class TrellisBlockStates extends BlockStateProvider {
    TrellisBlockStates(PackOutput output, ExistingFileHelper files) {
        super(output, FarmersTrellis.MOD_ID, files);
    }

    @Override
    protected void registerStatesAndModels() {
        simpleBlock(TrellisBlocks.TRELLIS.get(), models().getExistingFile(modLoc("block/trellis")));
        simpleBlock(TrellisBlocks.DYNAMIC_FRUIT.get(), models().getExistingFile(modLoc("block/dynamic_fruit")));
        fruit(TrellisBlocks.GLOW_BERRIES.get(), "glow_berries");
        fruit(TrellisBlocks.MELON.get(), "melon");
        fruit(TrellisBlocks.PUMPKIN.get(), "pumpkin");
    }

    private void fruit(Block block, String name) {
        var vertical = models().getExistingFile(modLoc("block/" + name));
        var horizontal = models().getExistingFile(modLoc("block/" + name + "_side"));
        var variants = getVariantBuilder(block);
        for (Direction face : Direction.values()) {
            boolean side = face.getAxis().isHorizontal();
            int y = switch (face) {
                case EAST -> 90;
                case SOUTH -> 180;
                case WEST -> 270;
                default -> 0;
            };
            variants.partialState().with(TrellisFruitBlock.PEDICLE, face)
                    .modelForState().modelFile(side ? horizontal : vertical).rotationY(y).addModel();
        }
    }
}
