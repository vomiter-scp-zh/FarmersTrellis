package com.vomiter.farmerstrellis.common.block.trellis;

import com.vomiter.farmerstrellis.common.behavior.BonemealEffect;
import com.vomiter.farmerstrellis.common.behavior.CropBehaviors;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class TrellisBlock extends Block
        implements SimpleWaterloggedBlock, EntityBlock, BonemealableBlock {
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");
    public static final BooleanProperty WATER = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape TOP = box(0, 14, 0, 16, 16, 16);

    public TrellisBlock() {
        super(Properties.of().strength(0.8F).sound(SoundType.WOOD).noOcclusion().dynamicShape());
        registerDefaultState(defaultBlockState().setValue(OCCUPIED, false).setValue(WATER, false));
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OCCUPIED, WATER);
    }

    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WATER, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        if (!canPlaceLiquid(null, level, pos, state, fluid.getType())) return false;
        if (!level.isClientSide()) level.setBlock(pos, state.setValue(WATER, true), 3);
        return true;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return !state.getValue(WATER);
    }

    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATER) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
    
    @Override
    public boolean isScaffolding(
            BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return true;
    }

    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return context.isAbove(Shapes.block(), pos, false) && !context.isDescending()
                ? TOP
                : Shapes.empty();
    }

    public TrellisBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrellisBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack, BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TrellisBlockEntity trellisBlockEntity)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (trellisBlockEntity.cropId() != null) {
            if (!stack.is(TrellisHelpers.TOOLS)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            TrellisHelpers.prune(level, player, hand, hit, trellisBlockEntity, stack);
        } else {
            var matches = TrellisHelpers.findMatchedCrops(level, stack);
            if (matches.isEmpty() || stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (matches.size() > 1) {
                TrellisHelpers.seedConflict(level, player, matches, stack);
                return ItemInteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                trellisBlockEntity.plant(matches.get(0).getKey(), 0, stack.copyWithCount(1));
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())
                && !level.isClientSide
                && level.getBlockEntity(pos) instanceof TrellisBlockEntity trellisBlockEntity)
            popResource(level, pos, trellisBlockEntity.recoverableItem());
        super.onRemove(state, level, pos, next, moving);
    }

    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(OCCUPIED);
    }

    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof TrellisBlockEntity plant)) return;
        var crop = plant.crop();
        if (crop == null) return;
        TrellisHelpers.Irrigation.refresh(level, plant);
        if (!crop.canSurvive(level, plant)) {
            int stage = plant.stage();
            if (stage > 0) plant.setStage(stage - 1);
            else plant.clearCrop();
            return;
        }
        CropBehaviors.attempt(level, plant, false);
    }

    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof TrellisBlockEntity trellisBlockEntity && trellisBlockEntity.cropId() != null)
            TrellisHelpers.Irrigation.update(level, trellisBlockEntity, trellisBlockEntity.moisture());
    }

    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        if (!(level.getBlockEntity(pos) instanceof TrellisBlockEntity trellisBlockEntity)) return false;
        if (level instanceof ServerLevel serverLevel)
            return CropBehaviors.attempt(serverLevel, trellisBlockEntity, true, true);
        var def = trellisBlockEntity.crop();
        if (def == null) return false;
        int stage = trellisBlockEntity.stage();
        return def.stages().get(stage).stream().anyMatch(rule -> rule.bonemeal() != BonemealEffect.NONE
                && rule.action().canChangeCrop(stage, def.max()));
    }

    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof TrellisBlockEntity trellisBlockEntity) {
            CropBehaviors.applyBonemeal(level, trellisBlockEntity, 2 + random.nextInt(4));
        }
    }

    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof TrellisBlockEntity trellisBlockEntity) || trellisBlockEntity.cropId() == null) return 0;
        var crop = trellisBlockEntity.crop();
        if (crop == null) return 1;
        return crop.max() == 0 ? 15 : 1 + 14 * trellisBlockEntity.stage() / crop.max();
    }

}
