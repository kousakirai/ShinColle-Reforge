package com.lulan.shincolle.datagen.server;

import com.lulan.shincolle.loot.AddItemModifier;
import com.lulan.shincolle.loot.InjectLootTableModifier;
import com.lulan.shincolle.reference.Reference;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.data.GlobalLootModifierProvider;
import net.minecraftforge.common.loot.LootTableIdCondition;

public class ShinColleGlobalLootModifierProvider extends GlobalLootModifierProvider {

    public ShinColleGlobalLootModifierProvider(PackOutput output) {
        super(output, Reference.MOD_ID);
    }

    @Override
    protected void start() {
        add("add_drop", new AddItemModifier(new LootItemCondition[]{}));

        // legacy chest loot (ConfigLoot chest IDs 0-9) injected into vanilla chests
        inject("spawn_bonus", "spawn_bonus_chest");
        inject("igloo", "igloo_chest");
        inject("dungeon", "simple_dungeon");
        inject("village_blacksmith", "village/village_weaponsmith");
        inject("mineshaft", "abandoned_mineshaft");
        inject("pyramid", "desert_pyramid");
        inject("jungle_temple", "jungle_temple");
        inject("nether_bridge", "nether_bridge");
        inject("stronghold_library", "inject/stronghold", "stronghold_library");
        inject("stronghold_crossing", "inject/stronghold", "stronghold_crossing");
        inject("stronghold_corridor", "inject/stronghold", "stronghold_corridor");
        inject("end_city", "end_city_treasure");
    }

    private void inject(String name, String vanillaChest) {
        inject(name, "inject/" + name, vanillaChest);
    }

    private void inject(String name, String injectTable, String vanillaChest) {
        add("inject_" + name, new InjectLootTableModifier(new LootItemCondition[] {
                LootTableIdCondition.builder(new ResourceLocation("minecraft", "chests/" + vanillaChest)).build() },
                new ResourceLocation(Reference.MOD_ID, injectTable)));
    }
}
