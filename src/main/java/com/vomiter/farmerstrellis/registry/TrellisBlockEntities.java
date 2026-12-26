package com.vomiter.farmerstrellis.registry;

import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.common.block.fruit.TrellisFruitBlockEntity;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class TrellisBlockEntities {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, FarmersTrellis.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrellisBlockEntity>> TRELLIS =
            BLOCK_ENTITIES.register(
                    "trellis",
                    () -> BlockEntityType.Builder.of(TrellisBlockEntity::new, TrellisBlocks.TRELLIS.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrellisFruitBlockEntity>> FRUIT =
            BLOCK_ENTITIES.register(
                    "fruit",
                    () -> BlockEntityType.Builder.of(TrellisFruitBlockEntity::new, TrellisBlocks.DYNAMIC_FRUIT.get()).build(null));

    private TrellisBlockEntities() {}

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }
}
