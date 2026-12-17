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

    static List<Component> describe(ResourceLocation id, DataManager.Crop crop) {
        String override = id.toLanguageKey("crop") + ".description";
        if (I18n.exists(override)) return List.of(Component.translatable(override));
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
            if (rule.action() instanceof Yielding y) fruit.addAll(y.offsets());
            var conditions = rule.requirements();
            if (first) common.addAll(conditions);
            first = false;
            varies |= !common.equals(conditions);
            common.retainAll(conditions);
        }
        var levels = Component.empty();
        boolean dry = false;
        for (var entry : common) {
            switch (entry.kind()) {
                case LIGHT -> range(levels, "light", entry);
                case MOISTURE -> range(levels, "moisture", entry);
                case DRY -> dry = true;
                case OTHER -> varies = true;
            }
        }
        if (!levels.getSiblings().isEmpty()) lines.add(levels);
        //if (dry) lines.add(text("dry"));
        if (!spread.isEmpty()) lines.add(text("spread." + direction(spread)));
        if (!fruit.isEmpty()) lines.add(text("fruit." + direction(fruit)));
        if (varies) lines.add(text("other"));
        return List.copyOf(lines);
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

    private static String direction(Set<BlockPos> offsets) {
        if (offsets.size() == 6 && offsets.stream().allMatch(p -> p.distManhattan(BlockPos.ZERO) == 1)) return "all";
        if (offsets.size() == 5 && offsets.stream().allMatch(p -> p.distManhattan(BlockPos.ZERO) == 1)) {
            if (!offsets.contains(BlockPos.ZERO.above())) return "down";
            if (!offsets.contains(BlockPos.ZERO.below())) return "up";
        }
        return "custom";
    }
}
