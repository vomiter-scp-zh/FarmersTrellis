package com.vomiter.farmerstrellis.compat.jei;

import com.vomiter.farmerstrellis.common.DataManager;
import com.vomiter.farmerstrellis.common.behavior.Spreading;
import com.vomiter.farmerstrellis.common.behavior.Yielding;
import com.vomiter.farmerstrellis.common.condition.ConditionSet;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class TrellisDescription {
    static Component text(String key, Object... args) {
        return Component.translatable("jei.farmerstrellis." + key, args);
    }

    record Description(List<Component> display, List<Component> tooltip, boolean hasEnvironment) {}

    static Description describe(ResourceLocation id, DataManager.Crop crop) {
        String override = id.toLanguageKey("crop") + ".description";
        if (I18n.exists(override)) {
            List<Component> custom = List.of(Component.translatable(override));
            return new Description(custom, custom, false);
        }
        var spread = new HashSet<BlockPos>();
        var fruit = new HashSet<BlockPos>();
        var rules = crop.stages().stream().flatMap(List::stream).toList();
        var lines = new ArrayList<Component>();
        // A per-rule override is not a requirement for the whole crop.
        var common = new ArrayList<ConditionSet.Requirement>();
        boolean first = true;
        boolean varies = false;
        for (var rule : rules) {
            if (rule.action() instanceof Spreading s) spread.addAll(s.offsets());
            if (rule.action() instanceof Yielding y && y.limit() > 0) fruit.addAll(y.offsets());
            var conditions = rule.requirements();
            if (first) common.addAll(conditions);
            first = false;
            varies |= !common.equals(conditions);
            common.retainAll(conditions);
        }
        var levels = Component.empty();
        var compactLevels = Component.empty();
        boolean notDry = false;
        for (var entry : common) {
            switch (entry.kind()) {
                case LIGHT -> {
                    range(levels, "light", entry);
                    compactRange(compactLevels, "\u2600", entry);
                }
                case MOISTURE -> {
                    range(levels, "moisture", entry);
                    compactRange(compactLevels, "\uD83C\uDF22", entry);
                }
                case DRY -> {}
                case NOT_DRY -> notDry = true;
                case OTHER -> varies = true;
            }
        }
        if (!levels.getSiblings().isEmpty()) lines.add(levels);
        if (!spread.isEmpty()) lines.add(text("spread." + direction(spread)));
        if (!fruit.isEmpty()) lines.add(text("fruit." + direction(fruit)));
        if (varies) lines.add(text("other"));
        var tooltip = new ArrayList<>(lines);
        if (notDry) tooltip.add(text("not_dry"));
        boolean hasLevels = !compactLevels.getSiblings().isEmpty();
        if (hasLevels) lines.set(0, compactLevels);
        else if (notDry && lines.isEmpty()) lines.add(text("more"));
        return new Description(List.copyOf(lines), List.copyOf(tooltip), hasLevels || notDry);
    }

    private static void range(MutableComponent line, String key, ConditionSet.Requirement requirement) {
        var min = requirement.minimum();
        var max = requirement.maximum();
        if (min == null && max == null) return;
        if (!line.getSiblings().isEmpty()) line.append("  ·  ");
        if (min != null && max != null) line.append(text(key + ".between", min, max));
        else if (max != null) line.append(text(key + ".at_most", max));
        else line.append(text(key, min));
    }

    private static void compactRange(
            MutableComponent line, String symbol, ConditionSet.Requirement requirement) {
        var min = requirement.minimum();
        var max = requirement.maximum();
        if (min == null && max == null) return;
        if (!line.getSiblings().isEmpty()) line.append("   ");
        String value = min != null && max != null ? min + "~ " + max
                : max != null ? "\u2264" + max : "\u2265" + min;
        line.append(symbol + ": " + value);
    }

    private static String direction(Set<BlockPos> offsets) {
        if (offsets.size() == 6 && offsets.stream().allMatch(p -> p.distManhattan(BlockPos.ZERO) == 1)) return "all";
        if (offsets.size() == 5 && offsets.stream().allMatch(p -> p.distManhattan(BlockPos.ZERO) == 1)) {
            if (!offsets.contains(BlockPos.ZERO.above())) return "down";
            if (!offsets.contains(BlockPos.ZERO.below())) return "up";
        }
        return "custom";
    }
}
