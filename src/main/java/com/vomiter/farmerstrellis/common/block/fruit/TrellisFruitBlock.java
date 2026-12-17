package com.vomiter.farmerstrellis.common.block.fruit;

import com.vomiter.farmerstrellis.registry.TrellisBlocks;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlock;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

public class TrellisFruitBlock extends Block {
    protected static final VoxelShape BODY = box(2, 0, 2, 14, 12, 14);
    public static final DirectionProperty PEDICLE = DirectionProperty.create("pedicle");

    private final boolean rightClickHarvest;
    private final Supplier<ItemStack> fruitItem;

    public TrellisFruitBlock(Properties properties) {
        this(properties, false);
    }

    public TrellisFruitBlock(Properties properties, boolean rightClickHarvest) {
        this(properties, rightClickHarvest, null);
    }

    public TrellisFruitBlock(Properties properties, boolean rightClickHarvest, Supplier<ItemStack> fruitItem) {
        super(properties.noOcclusion());
        this.fruitItem = fruitItem;
        this.rightClickHarvest = rightClickHarvest;
        registerDefaultState(defaultBlockState().setValue(PEDICLE, Direction.UP));
    }

    /** Returns the representative fruit item, not a loot-table roll. */
    public ItemStack getFruitItem(Level level, BlockPos pos) {
        return fruitItem == null ? new ItemStack(this) : fruitItem.get().copy();
    }

    protected boolean canRightClickHarvest(Level level, BlockPos pos) {
        return rightClickHarvest;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!canRightClickHarvest(level, pos)) return InteractionResult.PASS;
        if (!level.isClientSide) level.destroyBlock(pos, true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PEDICLE);
    }

    @Override
    public VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BODY;
    }

    @Override
    public VoxelShape getCollisionShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    public boolean supportsPedicle(Direction direction) {
        // The pedicle points back toward the supporting trellis.
        // DOWN would put this fruit directly above that trellis.
        return direction != Direction.DOWN;
    }

    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!supportsPedicle(state.getValue(PEDICLE))) return false;
        var support = level.getBlockState(pos.relative(state.getValue(PEDICLE)));
        return support.is(TrellisBlocks.TRELLIS.get()) && support.getValue(TrellisBlock.OCCUPIED);
    }

    public BlockState updateShape(
            BlockState state,
            Direction face,
            BlockState neighbor,
            LevelAccessor level,
            BlockPos pos,
            BlockPos other) {
        if (face == state.getValue(PEDICLE) && !canSurvive(state, level, pos))
            level.scheduleTick(pos, this, 1);
        return state;
    }

    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) level.destroyBlock(pos, true);
    }
}
