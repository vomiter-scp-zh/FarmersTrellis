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
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(FarmersTrellis.MOD_ID)
public class FarmersTrellis {
    public static final String MOD_ID = "farmerstrellis";

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public FarmersTrellis() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, TrellisConfig.SPEC);
        TrellisBlocks.register(bus);
        TrellisItems.register(bus);
        TrellisBlockEntities.register(bus);
        DataManager.init();
        TrellisNetWork.init();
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
