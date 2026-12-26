package com.vomiter.farmerstrellis.compat.jei;

import com.vomiter.farmerstrellis.registry.TrellisBlocks;
import com.mojang.math.Axis;
import com.vomiter.farmerstrellis.client.TrellisModels;
import com.vomiter.farmerstrellis.common.behavior.action.Yielding;
import com.vomiter.farmerstrellis.common.block.fruit.TrellisFruitBlock;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.List;

final class TrellisPreview {
    private record Frame(int stage, ModelData model, List<Fruit> fruits) {}

    private final List<Frame> frames = new ArrayList<>();
    private final int previewY;
    private final float scale;
    private long lastDraw;
    private long elapsed;

    private static BlockPos offset(Yielding fruit) {
        BlockPos first = null;
        for (var pos : fruit.offsets()) {
            if (fruit.state().getBlock() instanceof TrellisFruitBlock block
                    && !block.supportsPedicle(pedicle(pos))) continue;
            if (pos.equals(BlockPos.ZERO.below())) return pos;
            if (first == null) first = pos;
        }
        return first;
    }

    private static Direction pedicle(BlockPos offset) {
        return Direction.fromDelta(-offset.getX(), -offset.getY(), -offset.getZ());
    }

    record Fruit(BlockState state, ModelData data, BlockPos offset) {
        static Fruit from(Yielding fruit) {
            var offset = TrellisPreview.offset(fruit);
            if (offset == null) return null;
            var state = fruit.state();
            var facing = pedicle(offset);
            if (facing != null && state.hasProperty(TrellisFruitBlock.PEDICLE)) {
                state = state.setValue(TrellisFruitBlock.PEDICLE, facing);
            }
            return new Fruit(state, fruit.dynamic() == null ? ModelData.EMPTY : visual(fruit.dynamic(), 0), offset);
        }
    }

    TrellisPreview(ResourceLocation id, List<List<Fruit>> yields) {
        boolean above = false;
        boolean below = false;
        boolean hasFruits = false;
        for (int i = 0; i < yields.size(); i++) {
            var model = visual(id, i);
            frames.add(new Frame(i, model, List.of()));
            // Hold each yielding stage for two extra seconds, and always pause at the end.
            var fruits = yields.get(i).stream().distinct().toList();
            for (var fruit : fruits) {
                hasFruits = true;
                above |= fruit.offset().getY() > 0;
                below |= fruit.offset().getY() < 0;
            }
            if (!fruits.isEmpty() || i == yields.size() - 1) {
                var hold = new Frame(i, model, fruits);
                frames.add(hold);
                frames.add(hold);
            }
        }
        // Keep the trellis stationary as fruits appear above or below it.
        if (above && below) {
            previewY = 42;
            scale = 17;
        } else {
            previewY = above ? 50 : below ? 34 : 41;
            scale = hasFruits ? 23 : 30;
        }
    }

    private static ModelData visual(ResourceLocation id, int stage) {
        return ModelData.builder().with(TrellisModels.KEY, new TrellisModels.Visual(id, stage)).build();
    }

    private long seconds() {
        return elapsed / 1000;
    }

    private Frame frame() {
        return frames.get((int) (seconds() % frames.size()));
    }

    int stage() {
        return frame().stage();
    }

    void draw(GuiGraphics gui) {
        long now = Util.getMillis();
        if (lastDraw != 0) elapsed += now - lastDraw;
        lastDraw = now;
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(82, previewY, 70);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(22));
        pose.mulPose(Axis.YP.rotationDegrees(40));
        pose.translate(-0.5, -0.5, -0.5);
        var frame = frame();
        render(gui, TrellisBlocks.TRELLIS.get().defaultBlockState(), frame.model());
        var fruits = frame.fruits();
        if (!fruits.isEmpty()) {
            var fruit = fruits.get((int) (seconds() / frames.size() % fruits.size()));
            var pos = fruit.offset();
            pose.translate(pos.getX(), pos.getY(), pos.getZ());
            render(gui, fruit.state(), fruit.data());
        }
        gui.flush();
        pose.popPose();
    }

    private static void render(GuiGraphics gui, BlockState state, ModelData data) {
        var renderer = Minecraft.getInstance().getBlockRenderer();
        var layer = RenderType.cutout();
        renderer.getModelRenderer().renderModel(gui.pose().last(), gui.bufferSource().getBuffer(layer),
                state, renderer.getBlockModel(state), 1, 1, 1, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, data, layer);
    }
}
