package com.vomiter.farmerstrellis.datagen;

import com.vomiter.farmerstrellis.registry.TrellisItems;
import com.vomiter.farmerstrellis.FarmersTrellis;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.TagEntry;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.List;
import java.util.Set;

final class TrellisLoot extends LootTableProvider {
    TrellisLoot(PackOutput output) {
        super(output, Set.of(), List.of(new SubProviderEntry(() -> tables -> {
            tables.accept(FarmersTrellis.id("blocks/trellis"), LootTable.lootTable()
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                            .add(LootItem.lootTableItem(TrellisItems.TRELLIS.get()))
                            .when(ExplosionCondition.survivesExplosion())));
            tables.accept(FarmersTrellis.id("blocks/glow_berries"), LootTable.lootTable()
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                            .add(LootItem.lootTableItem(Items.GLOW_BERRIES))
                            .when(ExplosionCondition.survivesExplosion())));
            tables.accept(FarmersTrellis.id("blocks/tomato"), LootTable.lootTable()
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                            .add(TagEntry.tagContents(TagKey.create(Registries.ITEM,
                                    FarmersTrellis.id("tomato_drop"))))));
        }, LootContextParamSets.BLOCK)));
    }
}
