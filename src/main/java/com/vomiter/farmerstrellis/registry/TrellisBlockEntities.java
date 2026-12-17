package com.vomiter.farmerstrellis.registry;

import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.common.block.fruit.TrellisFruitBlockEntity;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class TrellisBlockEntities {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, FarmersTrellis.MOD_ID);
    public static final RegistryObject<BlockEntityType<TrellisBlockEntity>> TRELLIS =
            BLOCK_ENTITIES.register(
                    "trellis",
                    () -> BlockEntityType.Builder.of(TrellisBlockEntity::new, TrellisBlocks.TRELLIS.get()).build(null));
    public static final RegistryObject<BlockEntityType<TrellisFruitBlockEntity>> FRUIT =
            BLOCK_ENTITIES.register(
                    "fruit",
                    () -> BlockEntityType.Builder.of(TrellisFruitBlockEntity::new, TrellisBlocks.DYNAMIC_FRUIT.get()).build(null));

    private TrellisBlockEntities() {}

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }
}
