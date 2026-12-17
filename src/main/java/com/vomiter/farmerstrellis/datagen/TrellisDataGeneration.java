package com.vomiter.farmerstrellis.datagen;

import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.datagen.crop.CropAssets;
import com.vomiter.farmerstrellis.datagen.crop.CropData;
import com.vomiter.farmerstrellis.datagen.crop.FruitAssets;
import com.vomiter.farmerstrellis.datagen.crop.FruitData;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FarmersTrellis.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TrellisDataGeneration {
    private TrellisDataGeneration() {}

    @SubscribeEvent
    public static void gather(GatherDataEvent event) {
        var generator = event.getGenerator();
        var output = generator.getPackOutput();
        var files = event.getExistingFileHelper();
        var lookup = event.getLookupProvider();
        generator.addProvider(event.includeClient(), new TrellisBlockStates(output, files));
        generator.addProvider(event.includeClient(), new CropAssets(output));
        generator.addProvider(event.includeClient(), new FruitAssets(output));
        generator.addProvider(event.includeClient(), new TrellisLanguage(output, "en_us"));
        generator.addProvider(event.includeClient(), new TrellisLanguage(output, "zh_tw"));
        generator.addProvider(event.includeServer(), new TrellisRecipes(output));
        generator.addProvider(event.includeServer(), new TrellisLoot(output));
        generator.addProvider(event.includeServer(), new TrellisBlockTags(output, lookup, files));
        generator.addProvider(event.includeServer(), new TrellisItemTags(output, lookup, files));
        generator.addProvider(event.includeServer(), new TrellisFluidTags(output, lookup, files));
        generator.addProvider(event.includeServer(), new CropData(output));
        generator.addProvider(event.includeServer(), new FruitData(output));
    }
}
