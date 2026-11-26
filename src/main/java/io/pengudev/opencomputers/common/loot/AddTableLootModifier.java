package io.pengudev.opencomputers.common.loot;

import io.pengudev.opencomputers.common.registry.OCRegistration;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.ForgeRegistries;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tterrag.registrate.util.entry.RegistryEntry;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.jetbrains.annotations.NotNull;

/**
 * {@code open_computers_rebooted:add_table}: adds what another loot table rolls to the loot, when its conditions
 * hold. The mod uses it to put {@link LootDisk loot disks} in chests.
 */
public class AddTableLootModifier extends LootModifier {

    public static final RegistryEntry<Codec<AddTableLootModifier>> CODEC = OCRegistration.REGISTRATE
            .simple("add_table", ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
                    () -> RecordCodecBuilder.create(instance -> codecStart(instance)
                            .and(ResourceLocation.CODEC.fieldOf("table").forGetter(modifier -> modifier.table))
                            .apply(instance, AddTableLootModifier::new)));

    private final ResourceLocation table;

    public AddTableLootModifier(LootItemCondition[] conditions, ResourceLocation table) {
        super(conditions);
        this.table = table;
    }

    public static void init() {}

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        context.getResolver().getLootTable(table).getRandomItemsRaw(context, loot::add);
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
