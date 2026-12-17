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
        addLang("block", "trellis", "棚架", "Trellis");
        addLang("block", "dynamic_fruit", "棚架果實", "Trellis Fruit");
        addLang("block", "pumpkin", "南瓜", "Pumpkin");
        addLang("block", "glow_berries", "螢光莓", "Glow Berries");
        addLang("crop", "glow_berries", "螢光莓", "Glow Berries");
        addLang("block", "melon", "西瓜", "Melon");
        addLang("crop", "rose_bush", "玫瑰叢", "Rose Bush");
        addLang("crop", "peony", "牡丹", "Peony");
        addLang("crop", "sunflower", "向日葵", "Sunflower");
        addLang("crop", "lilac", "紫丁香", "Lilac");
        addLang("crop", "tomato", "番茄", "Tomato");
        addLang("crop", "melon", "西瓜", "Melon");
        addLang("crop", "pumpkin", "南瓜", "Pumpkin");
        addLang("info", "environment", "水分：%s　光照：%s", "Moisture: %s · Light: %s");
        addLang("info", "not_optimal", "目前不符合生長條件。", "Growth conditions aren't met.");
        addLang("config.jade", "crop", "棚架作物", "Trellis crop");
        addLang("crop", "vine", "藤蔓", "Vines");
        addLang("crop", "twisting_vines", "扭曲藤", "Twisting Vines");
        addLang("crop", "weeping_vines", "垂泣藤", "Weeping Vines");
        addLang("error", "conflicting_crops", "無法種植 %1$s：同時對應多種棚架作物（%2$s）。", "Cannot plant %1$s: it matches more than one trellis crop (%2$s).");
        addLang("jei", "not_dry", "棚架必須含水。", "The trellis must be waterlogged.");
        addLang("jei", "fruit.all", "果實可長在棚架任一側的空位。", "Fruit can grow on any open side of the trellis.");
        addLang("jei", "fruit.custom", "請預留果實生長空間。", "Leave room for fruit to grow.");
        addLang("jei", "fruit.down", "果實可長在棚架下方或旁邊。", "Fruit can grow below or beside the trellis.");
        addLang("jei", "fruit.up", "果實可長在棚架上方或旁邊。", "Fruit can grow above or beside the trellis.");
        addLang("jei", "light", "光照至少 %s", "Light level is at least %s");
        addLang("jei", "light.at_most", "光照至多 %s", "Light level is at most %s");
        addLang("jei", "light.between", "光照為 %1$s～%2$s", "Light level is between %1$s and %2$s");
        addLang("jei", "moisture", "水分至少 %s", "Moisture is at least %s");
        addLang("jei", "moisture.at_most", "水分至多 %s", "Moisture is at most %s");
        addLang("jei", "moisture.between", "水分為 %1$s～%2$s", "Moisture is between %1$s and %2$s");
        addLang("jei", "more", "將游標移到這裡查看詳情", "Hover for details");
        addLang("jei", "other", "還有其他生長條件。", "Other conditions may apply.");
        addLang("jei", "spread.all", "可朝六個方向蔓延。", "Spreads in all six directions.");
        addLang("jei", "spread.custom", "可蔓延至附近的棚架。", "Spreads to nearby trellises.");
        addLang("jei", "spread.down", "可向下及水平蔓延。", "Spreads down and sideways.");
        addLang("jei", "spread.up", "可向上及水平蔓延。", "Spreads up and sideways.");
        addLang("jei", "stage", "生長階段 %s / %s", "Growth stage %s of %s");
    }

    private void addLang(String category, String entry, String zh, String en) {
        String prefix = category.equals("config.jade")
                ? category + ".plugin_" + FarmersTrellis.MOD_ID
                : category + "." + FarmersTrellis.MOD_ID;
        add(prefix + "." + entry, traditionalChinese ? zh : en);
    }
}
