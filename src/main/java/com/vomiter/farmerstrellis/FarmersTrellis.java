package com.vomiter.farmerstrellis;

import com.vomiter.farmerstrellis.common.*;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisHelpers;
import com.vomiter.farmerstrellis.common.condition.TrellisConditions;
import com.vomiter.farmerstrellis.network.TrellisNetWork;
import com.vomiter.farmerstrellis.common.behavior.CropBehaviors;
import com.vomiter.farmerstrellis.registry.TrellisBlocks;
import com.vomiter.farmerstrellis.registry.TrellisItems;
import com.vomiter.farmerstrellis.registry.TrellisBlockEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.bus.api.IEventBus;

@Mod(FarmersTrellis.MOD_ID)
public class FarmersTrellis {
    public static final String MOD_ID = "farmerstrellis";

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public FarmersTrellis(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, TrellisConfig.SPEC);
        TrellisBlocks.register(bus);
        TrellisItems.register(bus);
        TrellisBlockEntities.register(bus);
        DataManager.init();
        TrellisNetWork.init(bus);
        TrellisConditions.register(bus);
        CropBehaviors.init();
        bus.addListener(this::tab);
        bus.addListener(this::setup);
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(TrellisHelpers.Pruning::register);
    }

    private void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(TrellisItems.TRELLIS.get());
    }
}
