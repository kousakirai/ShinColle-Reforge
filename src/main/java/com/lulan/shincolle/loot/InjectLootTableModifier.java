package com.lulan.shincolle.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

/**
 * Adds the items rolled from a ShinColle loot table to another (vanilla) loot
 * table's result. Replaces the legacy LootTableLoadEvent extra pool
 * (ChestLootTable.addNewPoolToTable).
 */
public class InjectLootTableModifier extends LootModifier {
    public static final Codec<InjectLootTableModifier> CODEC = RecordCodecBuilder.create(
            instance -> codecStart(instance)
                    .and(ResourceLocation.CODEC.fieldOf("table").forGetter(m -> m.table))
                    .apply(instance, InjectLootTableModifier::new));

    private final ResourceLocation table;

    public InjectLootTableModifier(LootItemCondition[] conditionsIn, ResourceLocation table) {
        super(conditionsIn);
        this.table = table;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot,
            LootContext context) {
        LootTable injected = context.getResolver().getLootTable(this.table);
        // getRandomItemsRaw does not run global loot modifiers again, so no recursion
        injected.getRandomItemsRaw(context, generatedLoot::add);
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
