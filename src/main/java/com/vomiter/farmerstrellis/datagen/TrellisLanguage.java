package com.vomiter.farmerstrellis.datagen;

import com.vomiter.farmerstrellis.FarmersTrellis;
import net.minecraft.data.PackOutput;
import net.minecraftforge.common.data.LanguageProvider;

final class TrellisLanguage extends LanguageProvider {
    private final boolean traditionalChinese;

    TrellisLanguage(PackOutput output, String locale) {
        super(output, FarmersTrellis.MOD_ID, locale);
        traditionalChinese = locale.equals("zh_tw");
    }

    @Override
    protected void addTranslations() {
        add("block.farmerstrellis.trellis", traditionalChinese ? "棚架" : "Trellis");
        add("block.farmerstrellis.dynamic_fruit", traditionalChinese ? "棚架果實" : "Trellis Fruit");
        add("block.farmerstrellis.pumpkin", traditionalChinese ? "南瓜" : "Pumpkin");
        add("block.farmerstrellis.glow_berries", traditionalChinese ? "螢光莓" : "Glow Berries");
        add("crop.farmerstrellis.glow_berries", traditionalChinese ? "螢光莓" : "Glow Berries");
        add("block.farmerstrellis.melon", traditionalChinese ? "西瓜" : "Melon");
        add("crop.farmerstrellis.rose_bush", traditionalChinese ? "玫瑰叢" : "Rose Bush");
        add("crop.farmerstrellis.peony", traditionalChinese ? "牡丹" : "Peony");
        add("crop.farmerstrellis.sunflower", traditionalChinese ? "向日葵" : "Sunflower");
        add("crop.farmerstrellis.lilac", traditionalChinese ? "紫丁香" : "Lilac");
        add("crop.farmerstrellis.tomato", traditionalChinese ? "番茄" : "Tomato");
        add("crop.farmerstrellis.melon", traditionalChinese ? "西瓜" : "Melon");
        add("crop.farmerstrellis.pumpkin", traditionalChinese ? "南瓜" : "Pumpkin");
        add("info.farmerstrellis.environment", traditionalChinese ? "水分 %s　光照 %s" : "Moisture %s   Light %s");
        add("info.farmerstrellis.not_optimal", traditionalChinese? "該作物並未處於理想環境": "The current environment is not optimal for this crop.");
        add("config.jade.plugin_farmerstrellis.crop", traditionalChinese ? "棚架作物" : "Trellis crop");
        add("crop.farmerstrellis.vine", traditionalChinese ? "藤蔓" : "Vines");
        add("crop.farmerstrellis.twisting_vines", traditionalChinese ? "扭曲藤" : "Twisting Vines");
        add("crop.farmerstrellis.weeping_vines", traditionalChinese ? "垂泣藤" : "Weeping Vines");
        add("error.farmerstrellis.conflicting_crops", traditionalChinese
                ? "無法種植「%1$s」。這個種子同時符合多種作物：%2$s。"
                : "Cannot plant %1$s. Multiple crops match this seed: %2$s.");
        add("jei.farmerstrellis.category.trellis", traditionalChinese? "棚架作物": "Trellis Crop");
        add("jei.farmerstrellis.dry", traditionalChinese ? "棚架本身不可含水。" : "The trellis is not waterlogged.");
        add("jei.farmerstrellis.fruit.all", traditionalChinese ? "果實可在任一空面生長。" : "Fruit grows on any free face.");
        add("jei.farmerstrellis.fruit.custom", traditionalChinese ? "請預留果實生長空間。" : "Leave room for fruit to grow.");
        add("jei.farmerstrellis.fruit.down", traditionalChinese ? "棚架下方或側面需留空間供果實生長。" : "Leave space below or beside the trellis for fruit.");
        add("jei.farmerstrellis.fruit.up", traditionalChinese ? "果實可在棚架上方或側面生長。" : "Fruit grows above or beside the trellis.");
        add("jei.farmerstrellis.light", traditionalChinese ? "光照至少 %s" : "Light level is at least %s");
        add("jei.farmerstrellis.light.at_most", traditionalChinese ? "光照至多 %s" : "Light level is at most %s");
        add("jei.farmerstrellis.light.between", traditionalChinese ? "光照介於 %1$s 至 %2$s" : "Light level is between %1$s and %2$s");
        add("jei.farmerstrellis.moisture", traditionalChinese ? "水分至少 %s" : "Moisture is at least %s");
        add("jei.farmerstrellis.moisture.at_most", traditionalChinese ? "水分至多 %s" : "Moisture is at most %s");
        add("jei.farmerstrellis.moisture.between", traditionalChinese ? "水分介於 %1$s 至 %2$s" : "Moisture is between %1$s and %2$s");
        add("jei.farmerstrellis.more", traditionalChinese ? "查看完整說明……" : "Hover for details…");
        add("jei.farmerstrellis.other", traditionalChinese ? "還有其他生長條件。" : "Other conditions may apply.");
        add("jei.farmerstrellis.spread.all", traditionalChinese ? "可朝六個方向蔓延。" : "Spreads in all six directions.");
        add("jei.farmerstrellis.spread.custom", traditionalChinese ? "可蔓延至附近的棚架。" : "Spreads to nearby trellises.");
        add("jei.farmerstrellis.spread.down", traditionalChinese ? "可向下及水平蔓延。" : "Spreads down and sideways.");
        add("jei.farmerstrellis.spread.up", traditionalChinese ? "可向上及水平蔓延。" : "Spreads up and sideways.");
        add("jei.farmerstrellis.stage", traditionalChinese ? "生長階段 %s / %s" : "Growth stage %s of %s");
    }
}
