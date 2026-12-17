package com.vomiter.farmerstrellis.compat.jei;

import com.vomiter.farmerstrellis.TrellisConfig;
import com.vomiter.farmerstrellis.common.DataManager;
import com.vomiter.farmerstrellis.common.behavior.action.Yielding;
import com.vomiter.farmerstrellis.common.behavior.action.IActionWithProduct;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public record TrellisRecipe(ResourceLocation id, DataManager.Crop crop, List<ItemStack> products,
                            DescriptionCache descriptionCache, TrellisPreview preview) {
    static final int MAX_DESCRIPTION_LINES = 5;

    record DescriptionLayout(List<FormattedCharSequence> lines, List<Component> tooltip) {}

    DescriptionLayout description() {
        return descriptionCache.get(Minecraft.getInstance().font, id, crop);
    }

    static final class DescriptionCache {
        private DescriptionLayout cached;
        private boolean ignoreDefault;

        DescriptionLayout get(Font font, ResourceLocation id, DataManager.Crop crop) {
            boolean current = TrellisConfig.SPEC.isLoaded() && TrellisConfig.BONEMEAL_GROWTH_IGNORING_CONDITIONS.get();
            if (cached == null || ignoreDefault != current) {
                var description = TrellisDescription.describe(id, crop);
                cached = layout(font, description, TrellisDescription.bonemealText(crop, current));
                ignoreDefault = current;
            }
            return cached;
        }
    }
    public static TrellisRecipe create(ResourceLocation id, DataManager.Crop crop) {
        List<ItemStack> products = new ArrayList<>();
        List<List<TrellisPreview.Fruit>> yields = new ArrayList<>();
        var minecraft = Minecraft.getInstance();
        var pos = minecraft.player == null ? BlockPos.ZERO : minecraft.player.blockPosition();
        for (int stage = 0; stage <= crop.max(); stage++) {
            List<TrellisPreview.Fruit> fruits = new ArrayList<>();
            yields.add(fruits);
            var context = new IActionWithProduct.Context(stage, crop.max(), DataManager.CLIENT, minecraft.level, pos);
            for (var rule : crop.stages().get(stage)) {
                if (rule.action() instanceof Yielding fruit) {
                    if (fruit.limit() == 0) continue;
                    var preview = TrellisPreview.Fruit.from(fruit);
                    if (preview == null) continue;
                    fruits.add(preview);
                }
                if (rule.action() instanceof IActionWithProduct provider)
                    provider.getProducts(context).forEach(item -> add(products, item));
            }
        }
        return new TrellisRecipe(id, crop, List.copyOf(products), new DescriptionCache(), new TrellisPreview(id, yields));
    }

    static DescriptionLayout layout(Font font, TrellisDescription.Description description, List<Component> bonemeal) {
        var lines = new ArrayList<FormattedCharSequence>();
        for (var line : description.display()) lines.addAll(font.split(line, 160));
        for (var line : bonemeal) lines.addAll(font.split(line, 160));

        var tooltip = new ArrayList<Component>();
        boolean overflow = lines.size() > MAX_DESCRIPTION_LINES;
        if (description.hasDetails() || overflow) tooltip.addAll(description.tooltip());
        if (overflow) tooltip.addAll(bonemeal);
        return new DescriptionLayout(List.copyOf(lines), List.copyOf(tooltip));
    }

    private static void add(List<ItemStack> products, ItemStack stack) {
        if (!stack.isEmpty() && products.stream().noneMatch(p -> ItemStack.matches(p, stack))) {
            products.add(stack);
        }
    }
}
