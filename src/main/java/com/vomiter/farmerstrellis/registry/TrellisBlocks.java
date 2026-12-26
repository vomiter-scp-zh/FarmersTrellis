package com.vomiter.farmerstrellis.registry;

import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.common.block.fruit.DynamicTrellisFruitBlock;
import com.vomiter.farmerstrellis.common.block.fruit.TrellisFruitBlock;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlock;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class TrellisBlocks {
    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, FarmersTrellis.MOD_ID);
    public static final DeferredHolder<Block, TrellisBlock> TRELLIS =
            BLOCKS.register("trellis", TrellisBlock::new);
    public static final DeferredHolder<Block, DynamicTrellisFruitBlock> DYNAMIC_FRUIT =
            BLOCKS.register("dynamic_fruit", DynamicTrellisFruitBlock::new);
    public static final DeferredHolder<Block, TrellisFruitBlock> GLOW_BERRIES =
            BLOCKS.register("glow_berries", () -> new TrellisFruitBlock(
                    BlockBehaviour.Properties.of().instabreak().sound(SoundType.CAVE_VINES)
                            .lightLevel(state -> 14), true, () -> new ItemStack(Items.GLOW_BERRIES)));
    public static final DeferredHolder<Block, TrellisFruitBlock> PUMPKIN =
            BLOCKS.register(
                    "pumpkin",
                    () ->
                            new TrellisFruitBlock(
                                    BlockBehaviour.Properties.ofFullCopy(Blocks.PUMPKIN)
                                            .dropsLike(Blocks.PUMPKIN), false,
                                    () -> new ItemStack(Items.PUMPKIN)));
    public static final DeferredHolder<Block, TrellisFruitBlock> MELON =
            BLOCKS.register(
                    "melon",
                    () ->
                            new TrellisFruitBlock(
                                    BlockBehaviour.Properties.ofFullCopy(Blocks.MELON)
                                            .dropsLike(Blocks.MELON), false,
                                    () -> new ItemStack(Items.MELON_SLICE)));

    private TrellisBlocks() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
