package io.pengudev.opencomputers.server.machine;

import io.pengudev.opencomputers.api.machine.Arguments;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.NotNull;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Arguments passed to a callback, as converted from the calling architecture (e.g. Lua). Strings may arrive as
 * either {@link String} or {@code byte[]}, numbers as any {@link Number} and tables as {@link Map}.
 */
public class ArgumentsImpl implements Arguments {

    private final List<Object> args;

    public ArgumentsImpl(Object... args) {
        this.args = args == null ? List.of() : Collections.unmodifiableList(Arrays.asList(args));
    }

    public ArgumentsImpl(List<Object> args) {
        this.args = Collections.unmodifiableList(args);
    }

    @Override
    public @NotNull Iterator<Object> iterator() {
        return args.iterator();
    }

    @Override
    public int count() {
        return args.size();
    }

    // ----------------------------------------------------------------------- //

    @Override
    public Object checkAny(int index) {
        checkIndex(index, "value");
        return args.get(index);
    }

    @Override
    public Object optAny(int index, Object def) {
        return isDefined(index) ? checkAny(index) : def;
    }

    @Override
    public boolean checkBoolean(int index) {
        checkIndex(index, "boolean");
        if (args.get(index) instanceof Boolean value) {
            return value;
        }
        throw typeError(index, args.get(index), "boolean");
    }

    @Override
    public boolean optBoolean(int index, boolean def) {
        return isDefined(index) ? checkBoolean(index) : def;
    }

    @Override
    public double checkDouble(int index) {
        checkIndex(index, "number");
        if (args.get(index) instanceof Number value) {
            return value.doubleValue();
        }
        throw typeError(index, args.get(index), "number");
    }

    @Override
    public double optDouble(int index, double def) {
        return isDefined(index) ? checkDouble(index) : def;
    }

    // Out of range values are clamped rather than rejected, because existing OC programs rely on that
    // (e.g. file:read(math.huge)).
    @Override
    public int checkInteger(int index) {
        checkIndex(index, "integer");
        Object value = args.get(index);
        if (value instanceof Double || value instanceof Float) {
            double d = ((Number) value).doubleValue();
            if (Double.isNaN(d)) throw intError(index, value);
            if (d > Integer.MAX_VALUE) return Integer.MAX_VALUE;
            if (d < Integer.MIN_VALUE) return Integer.MIN_VALUE;
            return (int) d;
        }
        if (value instanceof Long l) {
            if (l > Integer.MAX_VALUE) return Integer.MAX_VALUE;
            if (l < Integer.MIN_VALUE) return Integer.MIN_VALUE;
            return l.intValue();
        }
        if (value instanceof Number n) {
            return n.intValue();
        }
        throw typeError(index, value, "integer");
    }

    @Override
    public int optInteger(int index, int def) {
        return isDefined(index) ? checkInteger(index) : def;
    }

    @Override
    public long checkLong(int index) {
        checkIndex(index, "integer");
        Object value = args.get(index);
        if (value instanceof Double || value instanceof Float) {
            double d = ((Number) value).doubleValue();
            if (Double.isNaN(d)) throw intError(index, value);
            // The cast saturates at Long.MIN_VALUE / Long.MAX_VALUE, same as an explicit clamp.
            return (long) d;
        }
        if (value instanceof Number n) {
            return n.longValue();
        }
        throw typeError(index, value, "integer");
    }

    @Override
    public long optLong(int index, long def) {
        return isDefined(index) ? checkLong(index) : def;
    }

    @Override
    public String checkString(int index) {
        checkIndex(index, "string");
        Object value = args.get(index);
        if (value instanceof String s) return s;
        if (value instanceof byte[] bytes) return new String(bytes, StandardCharsets.UTF_8);
        throw typeError(index, value, "string");
    }

    @Override
    public String optString(int index, String def) {
        return isDefined(index) ? checkString(index) : def;
    }

    @Override
    public byte[] checkByteArray(int index) {
        checkIndex(index, "string");
        Object value = args.get(index);
        if (value instanceof String s) return s.getBytes(StandardCharsets.UTF_8);
        if (value instanceof byte[] bytes) return bytes;
        throw typeError(index, value, "string");
    }

    @Override
    public byte[] optByteArray(int index, byte[] def) {
        return isDefined(index) ? checkByteArray(index) : def;
    }

    @Override
    @SuppressWarnings("rawtypes")
    public Map checkTable(int index) {
        checkIndex(index, "table");
        if (args.get(index) instanceof Map<?, ?> map) {
            return map;
        }
        throw typeError(index, args.get(index), "table");
    }

    @Override
    @SuppressWarnings("rawtypes")
    public Map optTable(int index, Map def) {
        return isDefined(index) ? checkTable(index) : def;
    }

    /**
     * Reads an item stack from a table of the form {@code {name = "minecraft:stone", damage = 0, tag = <gzipped
     * NBT>}}, as produced by the item stack converter.
     */
    @Override
    public ItemStack checkItemStack(int index) {
        Map<?, ?> map = checkTable(index);
        if (!(map.get("name") instanceof String name)) {
            throw new IllegalArgumentException("invalid item stack");
        }
        int damage = map.get("damage") instanceof Number number ? number.intValue() : 0;
        CompoundTag tag = null;
        if (map.get("tag") instanceof byte[] bytes) {
            tag = toTag(bytes);
        } else if (map.get("tag") instanceof String s) {
            tag = toTag(s.getBytes(StandardCharsets.UTF_8));
        }
        return makeStack(name, damage, tag);
    }

    @Override
    public ItemStack optItemStack(int index, ItemStack def) {
        return isDefined(index) ? checkItemStack(index) : def;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public boolean isBoolean(int index) {
        return inRange(index) && args.get(index) instanceof Boolean;
    }

    @Override
    public boolean isDouble(int index) {
        return inRange(index) && args.get(index) instanceof Number;
    }

    @Override
    public boolean isInteger(int index) {
        return inRange(index) && isIntegral(args.get(index));
    }

    @Override
    public boolean isLong(int index) {
        return inRange(index) && isIntegral(args.get(index));
    }

    @Override
    public boolean isString(int index) {
        return inRange(index) && (args.get(index) instanceof String || args.get(index) instanceof byte[]);
    }

    @Override
    public boolean isByteArray(int index) {
        return isString(index);
    }

    @Override
    public boolean isTable(int index) {
        return inRange(index) && args.get(index) instanceof Map;
    }

    @Override
    public boolean isItemStack(int index) {
        if (!isTable(index)) {
            return false;
        }
        Object name = checkTable(index).get("name");
        return name instanceof String || name instanceof byte[];
    }

    /** The arguments, with byte arrays converted to strings. */
    @Override
    public Object[] toArray() {
        return args.stream()
                .map(value -> value instanceof byte[] bytes ? new String(bytes, StandardCharsets.UTF_8) : value)
                .toArray();
    }

    @Override
    public String toString() {
        return Arrays.deepToString(toArray());
    }

    // ----------------------------------------------------------------------- //

    private static boolean isIntegral(Object value) {
        if (value instanceof Double d) return !d.isNaN();
        if (value instanceof Float f) return !f.isNaN();
        return value instanceof Number;
    }

    private boolean inRange(int index) {
        return index >= 0 && index < args.size();
    }

    private boolean isDefined(int index) {
        return inRange(index) && args.get(index) != null;
    }

    private void checkIndex(int index, String name) {
        if (index < 0) {
            throw new IndexOutOfBoundsException();
        }
        if (args.size() <= index) {
            throw new IllegalArgumentException(
                    "bad argument #%d (%s expected, got no value)".formatted(index + 1, name));
        }
    }

    private static IllegalArgumentException typeError(int index, Object have, String want) {
        return new IllegalArgumentException(
                "bad argument #%d (%s expected, got %s)".formatted(index + 1, want, typeName(have)));
    }

    private static IllegalArgumentException intError(int index, Object have) {
        return new IllegalArgumentException(
                "bad argument #%d (%s has no integer representation)".formatted(index + 1, typeName(have)));
    }

    public static String typeName(Object value) {
        if (value == null) return "nil";
        if (value instanceof Boolean) return "boolean";
        if (value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long)
            return "integer";
        if (value instanceof Number) return "number";
        if (value instanceof String || value instanceof byte[]) return "string";
        if (value instanceof Map) return "table";
        return value.getClass().getSimpleName();
    }

    private static ItemStack makeStack(String name, int damage, CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(name);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            throw new IllegalArgumentException("invalid item stack");
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        ItemStack stack = new ItemStack(item);
        if (damage > 0 && stack.isDamageableItem()) {
            stack.setDamageValue(damage);
        }
        if (tag != null) {
            stack.setTag(tag);
        }
        return stack;
    }

    private static CompoundTag toTag(byte[] data) {
        try {
            return NbtIo.readCompressed(new ByteArrayInputStream(data));
        } catch (IOException e) {
            throw new IllegalArgumentException("invalid item stack tag", e);
        }
    }
}
