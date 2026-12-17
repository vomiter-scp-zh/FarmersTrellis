package com.vomiter.farmerstrellis.compat;

import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlock;
import com.vomiter.farmerstrellis.common.condition.ConditionSet;
import com.vomiter.farmerstrellis.common.condition.TrellisConditions;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.checkerframework.checker.units.qual.C;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public class JadeIntegration implements IWailaPlugin {
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Provider.INSTANCE, TrellisBlockEntity.class);
    }

    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Provider.INSTANCE, TrellisBlock.class);
    }

    private enum Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        public ResourceLocation getUid() {
            return FarmersTrellis.id("crop");
        }

        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof TrellisBlockEntity trellisBlockEntity && trellisBlockEntity.crop() != null) {
                var definition = trellisBlockEntity.definition();
                tag.putString("Crop", trellisBlockEntity.crop().toLanguageKey("crop"));
                tag.putInt("Stage", trellisBlockEntity.stage());
                tag.putInt("Max", definition == null ? trellisBlockEntity.stage() : definition.max());
                tag.putInt("Water", trellisBlockEntity.moisture());
                tag.putInt("Light", accessor.getLevel().getMaxLocalRawBrightness(trellisBlockEntity.getBlockPos()));
                boolean optimal = true;
                boolean waterOptimal = true;
                boolean lightOptimal = true;

                if (accessor.getLevel() instanceof ServerLevel serverLevel && definition != null && definition.conditionSet() != null){
                    for (int i = 0; i < definition.conditionSet().conditions().size(); i++) {
                        var condition = definition.conditionSet().conditions().get(i);
                        var kind = definition.conditionSet().requirements().get(i).kind();
                        if (!condition.test(TrellisConditions.context(serverLevel, trellisBlockEntity))){
                            optimal = false;
                            if (kind.equals(ConditionSet.Kind.LIGHT)){
                                lightOptimal = false;
                            } else if (kind.equals(ConditionSet.Kind.MOISTURE)) {
                                waterOptimal = false;
                            }
                        }
                    }
                }
                tag.putBoolean("Optimal", optimal);
                tag.putBoolean("WaterOptimal", waterOptimal);
                tag.putBoolean("LightOptimal", lightOptimal);
            }
        }

        public void appendTooltip(ITooltip tip, BlockAccessor accessor, IPluginConfig config) {
            var tag = accessor.getServerData();
            if (!tag.contains("Crop")) return;
            tip.add(
                    Component.translatable(tag.getString("Crop"))
                            .append("  " + tag.getInt("Stage") + " / " + tag.getInt("Max")));
            tip.add(
                    Component.translatable(
                            "info.farmerstrellis.environment",
                            Component.literal(String.valueOf(tag.getInt("Water"))).withStyle(tag.getBoolean("WaterOptimal")? ChatFormatting.WHITE: ChatFormatting.RED),
                            Component.literal(String.valueOf(tag.getInt("Light"))).withStyle(tag.getBoolean("LightOptimal")? ChatFormatting.WHITE: ChatFormatting.RED)));
            if (!tag.getBoolean("Optimal")){
                tip.add(
                        Component.translatable("info.farmerstrellis.not_optimal")
                                .withStyle(ChatFormatting.RED)
                );
            }
        }
    }
}
