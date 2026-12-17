package com.vomiter.farmerstrellis.compat;

import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.TrellisConfig;
import com.vomiter.farmerstrellis.common.behavior.BonemealEffect;
import com.vomiter.farmerstrellis.common.behavior.CropBehaviors;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlockEntity;
import com.vomiter.farmerstrellis.common.block.trellis.TrellisBlock;
import com.vomiter.farmerstrellis.common.condition.ConditionSet;
import com.vomiter.farmerstrellis.common.condition.TrellisConditions;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

import java.util.EnumSet;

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
                boolean meal = accessor.getPlayer().isHolding(Items.BONE_MEAL);
                int actionCount = 0;
                int blockedCount = 0;
                int moistureBlockedCount = 0;
                int lightBlockedCount = 0;
                int waterloggingBlockedCount = 0;
                if (accessor.getLevel() instanceof ServerLevel serverLevel && definition != null) {
                    int stage = trellisBlockEntity.stage();
                    boolean ignoreDefault = meal && TrellisConfig.BONEMEAL_GROWTH_IGNORING_CONDITIONS.get();
                    var rules = definition.stages().get(stage);
                    var naturalContext = meal ? null : TrellisConditions.context(serverLevel, trellisBlockEntity);
                    for (int index = 0; index < rules.size(); index++) {
                        var rule = rules.get(index);
                        if (meal && rule.bonemeal() == BonemealEffect.NONE) continue;
                        if (!rule.action().canChangeCrop(stage, definition.max())) continue;
                        actionCount++;

                        var effective = meal ? CropBehaviors.bonemealConditions(rule, ignoreDefault)
                                : new ConditionSet(rule.conditions(), rule.requirements());
                        if (effective.conditions().isEmpty()) break;
                        var context = meal ? TrellisConditions.previewContext(serverLevel, trellisBlockEntity, index)
                                : naturalContext;
                        var failed = EnumSet.noneOf(ConditionSet.Kind.class);
                        for (int i = 0; i < effective.conditions().size(); i++) {
                            if (!effective.conditions().get(i).test(context))
                                failed.add(effective.requirements().get(i).kind());
                        }
                        if (failed.isEmpty()) break;

                        blockedCount++;
                        if (failed.contains(ConditionSet.Kind.MOISTURE)) moistureBlockedCount++;
                        if (failed.contains(ConditionSet.Kind.LIGHT)) lightBlockedCount++;
                        if (failed.contains(ConditionSet.Kind.DRY) || failed.contains(ConditionSet.Kind.NOT_DRY))
                            waterloggingBlockedCount++;
                    }
                }

                tag.putBoolean("Bonemeal", meal);
                tag.putBoolean("BonemealUnavailable", meal && definition != null && actionCount == 0);
                if (meal && actionCount > 0 && waterloggingBlockedCount == actionCount)
                    tag.putString("BonemealWaterlogging", trellisBlockEntity.getBlockState().getValue(TrellisBlock.WATER)
                            ? "dry" : "waterlogged");
                tag.putBoolean("Optimal", actionCount == 0 || blockedCount < actionCount);
                tag.putBoolean("WaterOptimal", actionCount == 0 || moistureBlockedCount < actionCount);
                tag.putBoolean("LightOptimal", actionCount == 0 || lightBlockedCount < actionCount);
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
            if (tag.getBoolean("BonemealUnavailable")) {
                tip.add(Component.translatable("info.farmerstrellis.bonemeal_unavailable").withStyle(ChatFormatting.RED));
            } else if (tag.contains("BonemealWaterlogging")) {
                tip.add(Component.translatable("info.farmerstrellis.bonemeal_requires_" + tag.getString("BonemealWaterlogging"))
                        .withStyle(ChatFormatting.RED));
            } else if (!tag.getBoolean("Optimal")) {
                String message = tag.getBoolean("Bonemeal")
                        ? "info.farmerstrellis.bonemeal_not_optimal" : "info.farmerstrellis.not_optimal";
                tip.add(Component.translatable(message).withStyle(ChatFormatting.RED));
            }
        }
    }
}
