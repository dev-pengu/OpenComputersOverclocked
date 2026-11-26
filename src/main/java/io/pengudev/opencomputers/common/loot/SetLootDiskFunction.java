package io.pengudev.opencomputers.common.loot;

import io.pengudev.opencomputers.common.registry.OCRegistration;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.tterrag.registrate.util.entry.RegistryEntry;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * {@code open_computers_rebooted:set_loot_disk}: makes the floppy the {@link LootDisk} with the id in {@code disk}.
 * Unknown disks drop nothing.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class SetLootDiskFunction extends LootItemConditionalFunction {

    public static final RegistryEntry<LootItemFunctionType> TYPE = OCRegistration.REGISTRATE
            .simple("set_loot_disk", Registries.LOOT_FUNCTION_TYPE, () -> new LootItemFunctionType(new Serializer()));

    private final ResourceLocation disk;

    protected SetLootDiskFunction(LootItemCondition[] conditions, ResourceLocation disk) {
        super(conditions);
        this.disk = disk;
    }

    public static void init() {}

    public static LootItemConditionalFunction.Builder<?> setLootDisk(ResourceLocation disk) {
        return simpleBuilder(conditions -> new SetLootDiskFunction(conditions, disk));
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        return LootDisks.createItemStack(context.getLevel().registryAccess(), disk, stack.getItem());
    }

    @Override
    public LootItemFunctionType getType() {
        return TYPE.get();
    }

    public static class Serializer extends LootItemConditionalFunction.Serializer<SetLootDiskFunction> {

        @Override
        public void serialize(JsonObject json, SetLootDiskFunction function, JsonSerializationContext context) {
            super.serialize(json, function, context);
            json.addProperty("disk", function.disk.toString());
        }

        @Override
        public SetLootDiskFunction deserialize(JsonObject json, JsonDeserializationContext context,
                                               LootItemCondition[] conditions) {
            return new SetLootDiskFunction(conditions, new ResourceLocation(GsonHelper.getAsString(json, "disk")));
        }
    }
}
