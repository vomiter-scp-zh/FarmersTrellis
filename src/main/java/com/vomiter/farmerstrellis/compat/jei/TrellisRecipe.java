package com.vomiter.farmerstrellis.compat.jei;

import com.vomiter.farmerstrellis.common.DataManager;
import com.vomiter.farmerstrellis.common.behavior.Yielding;
import com.vomiter.farmerstrellis.common.behavior.IActionWithProduct;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public record TrellisRecipe(ResourceLocation id, DataManager.Crop crop, List<ItemStack> products,
                            List<Component> description, List<FormattedCharSequence> lines, boolean hasEnvironment,
                            TrellisPreview preview) {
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
        var description = TrellisDescription.describe(id, crop);
        var font = Minecraft.getInstance().font;
        var lines = description.display().stream().flatMap(line -> font.split(line, 160).stream()).toList();
        return new TrellisRecipe(id, crop, List.copyOf(products), description.tooltip(), lines, description.hasEnvironment(),
                new TrellisPreview(id, yields));
    }

    private static void add(List<ItemStack> products, ItemStack stack) {
        if (!stack.isEmpty() && products.stream().noneMatch(p -> ItemStack.matches(p, stack))) {
            products.add(stack);
        }
    }
}
