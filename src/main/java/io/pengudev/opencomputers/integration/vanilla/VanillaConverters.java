package io.pengudev.opencomputers.integration.vanilla;

import io.pengudev.opencomputers.api.driver.Converter;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.IntegrationConfig;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import com.google.common.hash.Hashing;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The table representations of vanilla's things: item and fluid stacks, tanks, NBT and worlds. */
public final class VanillaConverters {

    private VanillaConverters() {}

    private static boolean insertIds() {
        return ConfigModules.get(IntegrationConfig.class).insertIdsInConverters;
    }

    public static final Converter ITEM_STACK = value -> {
        if (!(value instanceof ItemStack stack)) {
            return null;
        }
        Map<Object, Object> output = new HashMap<>();
        if (insertIds()) {
            output.put("id", BuiltInRegistries.ITEM.getId(stack.getItem()));
            output.put("tags", stack.getTags().map(tag -> tag.location().toString()).toArray(String[]::new));
        }
        output.put("damage", stack.getDamageValue());
        output.put("maxDamage", stack.getMaxDamage());
        output.put("size", stack.getCount());
        output.put("maxSize", stack.getMaxStackSize());
        output.put("hasTag", stack.hasTag());
        output.put("name", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        output.put("label", stack.getHoverName().getString());
        CompoundTag display = stack.getTagElement(ItemStack.TAG_DISPLAY);
        if (display != null && display.contains(ItemStack.TAG_LORE, Tag.TAG_LIST)) {
            List<String> lore = new ArrayList<>();
            ListTag lines = display.getList(ItemStack.TAG_LORE, Tag.TAG_STRING);
            for (int i = 0; i < lines.size(); i++) {
                Component line = Component.Serializer.fromJson(lines.getString(i));
                lore.add(line == null ? lines.getString(i) : line.getString());
            }
            output.put("lore", String.join("\n", lore));
        }
        List<Map<String, Object>> enchantments = new ArrayList<>();
        for (Map.Entry<Enchantment, Integer> entry : EnchantmentHelper.getEnchantments(stack).entrySet()) {
            Map<String, Object> enchantment = new HashMap<>();
            enchantment.put("name", String.valueOf(BuiltInRegistries.ENCHANTMENT.getKey(entry.getKey())));
            enchantment.put("label", entry.getKey().getFullname(entry.getValue()).getString());
            enchantment.put("level", entry.getValue());
            if (insertIds()) {
                enchantment.put("id", BuiltInRegistries.ENCHANTMENT.getId(entry.getKey()));
            }
            enchantments.add(enchantment);
        }
        if (!enchantments.isEmpty()) {
            output.put("enchantments", enchantments);
        }
        if (stack.hasTag() && ConfigModules.get(IntegrationConfig.class).allowItemStackNBTTags) {
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                NbtIo.writeCompressed(stack.getTag(), bytes);
                output.put("tag", bytes.toByteArray());
            } catch (IOException ignored) {}
        }
        IFluidHandlerItem fluids = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve().orElse(null);
        if (fluids != null && fluids.getTanks() > 0) {
            output.put("capacity", fluids.getTankCapacity(0));
            FluidStack fluid = fluids.getFluidInTank(0);
            output.put("fluid", fluid.isEmpty() ? Map.of("amount", 0) : fluid.copy());
        }
        return output;
    };

    public static final Converter ENERGY_ITEM = value -> {
        if (!(value instanceof ItemStack stack) || stack.isEmpty()) {
            return null;
        }
        return stack.getCapability(ForgeCapabilities.ENERGY).resolve()
                .filter(storage -> storage.getMaxEnergyStored() > 0)
                .<Map<Object, Object>>map(storage -> new HashMap<>(Map.of("energy", storage.getEnergyStored(),
                        "maxEnergy", storage.getMaxEnergyStored())))
                .orElse(null);
    };

    public static final Converter FLUID_STACK = value -> value instanceof FluidStack stack ? fluid(stack) : null;

    private static Map<Object, Object> fluid(FluidStack stack) {
        Map<Object, Object> output = new HashMap<>();
        if (insertIds()) {
            output.put("id", BuiltInRegistries.FLUID.getId(stack.getFluid()));
        }
        output.put("amount", stack.getAmount());
        output.put("hasTag", stack.hasTag());
        if (!stack.isEmpty()) {
            output.put("name", BuiltInRegistries.FLUID.getKey(stack.getFluid()).toString());
            output.put("label", stack.getDisplayName().getString());
        }
        return output;
    }

    public static final Converter FLUID_TANK_INFO = value -> {
        if (!(value instanceof FluidTankInfo tank)) {
            return null;
        }
        Map<Object, Object> output = tank.fluid().isEmpty() ? new HashMap<>(Map.of("amount", 0)) :
                fluid(tank.fluid());
        output.put("capacity", tank.capacity());
        return output;
    };

    public static final Converter NBT = value -> value instanceof CompoundTag tag ?
            new HashMap<>(Map.of("oc:flatten", plain(tag))) : null;

    private static Object plain(Tag tag) {
        if (tag instanceof ByteTag t) {
            return t.getAsByte();
        } else if (tag instanceof ShortTag t) {
            return t.getAsShort();
        } else if (tag instanceof IntTag t) {
            return t.getAsInt();
        } else if (tag instanceof LongTag t) {
            return t.getAsLong();
        } else if (tag instanceof FloatTag t) {
            return t.getAsFloat();
        } else if (tag instanceof DoubleTag t) {
            return t.getAsDouble();
        } else if (tag instanceof ByteArrayTag t) {
            return t.getAsByteArray();
        } else if (tag instanceof IntArrayTag t) {
            return t.getAsIntArray();
        } else if (tag instanceof LongArrayTag t) {
            return t.getAsLongArray();
        } else if (tag instanceof ListTag t) {
            return t.stream().map(VanillaConverters::plain).toArray();
        } else if (tag instanceof CompoundTag t) {
            Map<String, Object> entries = new HashMap<>();
            for (String key : t.getAllKeys()) {
                entries.put(key, plain(t.get(key)));
            }
            return entries;
        }
        return tag.getAsString();
    }

    public static final Converter LEVEL = value -> {
        if (!(value instanceof Level level)) {
            return null;
        }
        long seed = level instanceof net.minecraft.server.level.ServerLevel server ? server.getSeed() : 0;
        String dimension = level.dimension().location().toString();
        Map<Object, Object> output = new HashMap<>();
        output.put("id", UUID.nameUUIDFromBytes(Hashing.md5().newHasher().putLong(seed)
                .putUnencodedChars(dimension).hash().asBytes()).toString());
        output.put("name", dimension);
        return output;
    };
}
