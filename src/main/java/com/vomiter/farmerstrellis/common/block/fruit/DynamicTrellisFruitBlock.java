package com.vomiter.farmerstrellis.common.block.fruit;

import com.vomiter.farmerstrellis.common.DataManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.shapes.*;

import java.util.List;

public class DynamicTrellisFruitBlock extends TrellisFruitBlock implements EntityBlock {

    public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);

    public DynamicTrellisFruitBlock() {
        super(Properties.of().strength(.2F).noOcclusion().dynamicShape().sound(SoundType.CROP)
                .lightLevel(state -> state.getValue(LIGHT)));
        registerDefaultState(defaultBlockState().setValue(LIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIGHT);
    }

    public TrellisFruitBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrellisFruitBlockEntity(pos, state);
    }

    private static DataManager.Fruit definition(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TrellisFruitBlockEntity fruit ? fruit.definition() : null;
    }

    public VoxelShape getCollisionShape(
            BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        var fruit = definition(level, pos);
        return fruit != null && fruit.collision() ? BODY : Shapes.empty();
    }

    public float getDestroyProgress(
            BlockState state, Player player, BlockGetter level, BlockPos pos) {
        var fruit = definition(level, pos);
        if (fruit != null) {
            float hardness = fruit.hardness();
            return hardness < 0 ? 0 : player.getDigSpeed(state, pos) / hardness / 30;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected boolean canRightClickHarvest(Level level, BlockPos pos) {
        var fruit = definition(level, pos);
        return fruit != null && fruit.rightClickHarvest();
    }

    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (!(builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof TrellisFruitBlockEntity f))
            return List.of();
        var fruit = f.definition();
        if (fruit == null || fruit.lootTable() == null) return List.of();
        var table = builder.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, fruit.lootTable()));
        return table.getRandomItems(
                builder.withParameter(LootContextParams.BLOCK_STATE, state)
                        .create(LootContextParamSets.BLOCK));
    }
}
