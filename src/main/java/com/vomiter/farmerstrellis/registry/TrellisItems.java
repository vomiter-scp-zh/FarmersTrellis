package com.vomiter.farmerstrellis.registry;

import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.common.item.TrellisItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class TrellisItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, FarmersTrellis.MOD_ID);
    public static final DeferredHolder<Item, Item> TRELLIS =
            ITEMS.register("trellis", () -> new TrellisItem(TrellisBlocks.TRELLIS.get()));

    private TrellisItems() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
