package com.vomiter.farmerstrellis.common.item;

import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

public class TrellisItem extends BlockItem {
    public TrellisItem(Block block) {
        super(block, new Properties());
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        var level = context.getLevel();
        var origin = context.getClickedPos().relative(context.getClickedFace().getOpposite());
        if (context.isSecondaryUseActive() || !level.getBlockState(origin).is(getBlock()))
            return super.place(context);
        var next = origin.above();
        while (level.getBlockState(next).is(getBlock())) next = next.above();
        var target = BlockPlaceContext.at(context, next, Direction.UP);
        return target.canPlace() && !level.isOutsideBuildHeight(next)
                ? super.place(target)
                : InteractionResult.FAIL;
    }
}
