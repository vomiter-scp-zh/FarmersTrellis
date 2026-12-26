package com.vomiter.farmerstrellis.datagen;

import com.vomiter.farmerstrellis.registry.TrellisItems;
import com.vomiter.farmerstrellis.FarmersTrellis;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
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
import java.util.concurrent.CompletableFuture;

final class TrellisLoot extends LootTableProvider {
    TrellisLoot(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, Set.of(), List.of(new SubProviderEntry(registries -> tables -> {
            tables.accept(ResourceKey.create(Registries.LOOT_TABLE, FarmersTrellis.id("blocks/trellis")), LootTable.lootTable()
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                            .add(LootItem.lootTableItem(TrellisItems.TRELLIS.get()))
                            .when(ExplosionCondition.survivesExplosion())));
            tables.accept(ResourceKey.create(Registries.LOOT_TABLE, FarmersTrellis.id("blocks/glow_berries")), LootTable.lootTable()
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                            .add(LootItem.lootTableItem(Items.GLOW_BERRIES))
                            .when(ExplosionCondition.survivesExplosion())));
            tables.accept(ResourceKey.create(Registries.LOOT_TABLE, FarmersTrellis.id("blocks/tomato")), LootTable.lootTable()
                    .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                            .add(TagEntry.tagContents(TagKey.create(Registries.ITEM,
                                    FarmersTrellis.id("tomato_drop"))))));
        }, LootContextParamSets.BLOCK)), lookup);
    }
}
