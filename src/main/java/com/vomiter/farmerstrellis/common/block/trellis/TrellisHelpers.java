package com.vomiter.farmerstrellis.common.block.trellis;

import com.mojang.logging.LogUtils;
import com.vomiter.farmerstrellis.FarmersTrellis;
import com.vomiter.farmerstrellis.common.DataManager;
import com.vomiter.farmerstrellis.registry.TrellisBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.ShearsDispenseItemBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

public class TrellisHelpers {
    static final TagKey<Item> TOOLS = ItemTags.create(FarmersTrellis.id("pruning_tools"));

    static void seedConflict(Level level, Player player, List<Map.Entry<ResourceLocation, DataManager.Crop>> matches, ItemStack stack) {
        if (!level.isClientSide()) {
            var ids = matches.stream().map(e -> e.getKey().toString()).toList();
            LogUtils.getLogger().warn("Conflicting crops {}", ids);
            player.displayClientMessage(Component.translatable("error.farmerstrellis.conflicting_crops",
                    stack.getHoverName(), String.join(", ", ids)).withStyle(ChatFormatting.RED), false);
        }
    }

    static void prune(Level level, Player player, InteractionHand hand, BlockHitResult hit, TrellisBlockEntity trellisBlockEntity, ItemStack stack) {
        if (!level.isClientSide) {
            trellisBlockEntity.prune(hit.getDirection());
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
    }

    static List<Map.Entry<ResourceLocation, DataManager.Crop>> findMatchedCrops(Level level, ItemStack stack) {
        var definitions = level.isClientSide() ? DataManager.CLIENT : DataManager.SERVER;
        return definitions.crops.entrySet().stream()
                .filter(e -> e.getValue().seed().test(stack))
                .toList();
    }

    static final class Irrigation {
        private static final TagKey<Fluid> SOURCES =
                TagKey.create(Registries.FLUID, FarmersTrellis.id("irrigation"));

        static void refresh(ServerLevel level, TrellisBlockEntity trellisBlockEntity) {
            var pos = trellisBlockEntity.getBlockPos();
            boolean wet = level.isRainingAt(pos.above());
            if (!wet) {
                for (var check : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, 0, 4))) {
                    if (level.hasChunkAt(check) && level.getFluidState(check).is(SOURCES)) {
                        wet = true;
                        break;
                    }
                }
            }
            update(level, trellisBlockEntity, wet ? 15 : 0);
        }

        static void update(ServerLevel level, TrellisBlockEntity trellisBlockEntity, int minimum) {
            int next = minimum;
            var pos = trellisBlockEntity.getBlockPos();
            for (Direction face : Direction.values()) {
                var at = pos.relative(face);
                if (level.hasChunkAt(at)
                        && level.getBlockEntity(at) instanceof TrellisBlockEntity other
                        && other.cropId() != null)
                    next = Math.max(next, other.moisture() - 1);
            }
            int before = trellisBlockEntity.moisture();
            if (next == before) return;
            trellisBlockEntity.setMoisture(next);
            if (next > before)
                for (Direction face : Direction.values()) {
                    var at = pos.relative(face);
                    if (level.hasChunkAt(at)
                            && level.getBlockEntity(at) instanceof TrellisBlockEntity other
                            && other.cropId() != null
                            && other.moisture() < next - 1)
                        level.scheduleTick(
                                at, TrellisBlocks.TRELLIS.get(), 1 + level.random.nextInt(5));
                }
        }
    }

    public static final class Pruning extends ShearsDispenseItemBehavior {
        public static void register() {
            var previous = DispenserBlock.DISPENSER_REGISTRY.get(Items.SHEARS);
            var pruning = new Pruning();
            DispenserBlock.registerBehavior(Items.SHEARS, (source, stack) -> {
                var face = source.getBlockState().getValue(DispenserBlock.FACING);
                if (source.getLevel().getBlockEntity(source.getPos().relative(face))
                        instanceof TrellisBlockEntity trellis && trellis.cropId() != null)
                    return pruning.dispense(source, stack);
                return previous.dispense(source, stack);
            });
        }

        protected @NotNull ItemStack execute(BlockSource source, @NotNull ItemStack stack) {
            var face = source.getBlockState().getValue(DispenserBlock.FACING);
            var level = source.getLevel();
            if (!(level.getBlockEntity(source.getPos().relative(face)) instanceof TrellisBlockEntity trellisBlockEntity)
                    || trellisBlockEntity.cropId() == null) return super.execute(source, stack);
            trellisBlockEntity.prune(face.getOpposite());
            setSuccess(true);
            if (stack.hurt(1, level.random, null)) {
                stack.shrink(1);
                stack.setDamageValue(0);
            }
            return stack;
        }
    }
}
