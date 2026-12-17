package com.vomiter.farmerstrellis.registry;

import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.common.item.TrellisItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class TrellisItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, FarmersTrellis.MOD_ID);
    public static final RegistryObject<Item> TRELLIS =
            ITEMS.register("trellis", () -> new TrellisItem(TrellisBlocks.TRELLIS.get()));

    private TrellisItems() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
