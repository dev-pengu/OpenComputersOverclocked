package io.pengudev.opencomputers.util;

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
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NBT as Lua tables that keep the tag types: every tag is a table {@code {type=id, value=...}}, with compounds'
 * values tables of such tables by key, and lists' values sequences of them.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TypedNbt {

    public static Map<String, Object> toTypedMap(Tag tag) {
        Object value;
        if (tag instanceof ByteTag t) {
            value = t.getAsByte();
        } else if (tag instanceof ShortTag t) {
            value = t.getAsShort();
        } else if (tag instanceof IntTag t) {
            value = t.getAsInt();
        } else if (tag instanceof LongTag t) {
            value = t.getAsLong();
        } else if (tag instanceof FloatTag t) {
            value = t.getAsFloat();
        } else if (tag instanceof NumericTag t) {
            value = t.getAsDouble();
        } else if (tag instanceof ByteArrayTag t) {
            value = t.getAsByteArray();
        } else if (tag instanceof IntArrayTag t) {
            value = t.getAsIntArray();
        } else if (tag instanceof LongArrayTag t) {
            value = t.getAsLongArray();
        } else if (tag instanceof ListTag t) {
            value = t.stream().map(TypedNbt::toTypedMap).toList();
        } else if (tag instanceof CompoundTag t) {
            Map<String, Object> entries = new HashMap<>();
            for (String key : t.getAllKeys()) {
                entries.put(key, toTypedMap(t.get(key)));
            }
            value = entries;
        } else {
            value = tag.getAsString();
        }
        Map<String, Object> result = new HashMap<>();
        result.put("type", (int) tag.getId());
        result.put("value", value);
        return result;
    }

    public static Tag fromTypedMap(Object typed) {
        Map<?, ?> map = asMap(typed);
        if (!(map.get("type") instanceof Number type)) {
            throw new IllegalArgumentException(map.containsKey("type") ? "Illegal NBT type '" + map.get("type") + "'." :
                    "Missing NBT type.");
        }
        Object value = map.get("value");
        return switch (type.intValue()) {
            case Tag.TAG_BYTE -> ByteTag.valueOf(number(value).byteValue());
            case Tag.TAG_SHORT -> ShortTag.valueOf(number(value).shortValue());
            case Tag.TAG_INT -> IntTag.valueOf(number(value).intValue());
            case Tag.TAG_LONG -> LongTag.valueOf(number(value).longValue());
            case Tag.TAG_FLOAT -> FloatTag.valueOf(number(value).floatValue());
            case Tag.TAG_DOUBLE -> DoubleTag.valueOf(number(value).doubleValue());
            case Tag.TAG_STRING -> {
                if (value instanceof String string) {
                    yield StringTag.valueOf(string);
                } else if (value instanceof byte[] bytes) {
                    yield StringTag.valueOf(new String(bytes, StandardCharsets.UTF_8));
                }
                throw new IllegalArgumentException("Illegal or missing value.");
            }
            case Tag.TAG_BYTE_ARRAY -> {
                List<?> values = asList(value);
                byte[] bytes = new byte[values.size()];
                for (int i = 0; i < bytes.length; i++) {
                    bytes[i] = number(values.get(i)).byteValue();
                }
                yield new ByteArrayTag(bytes);
            }
            case Tag.TAG_INT_ARRAY -> new IntArrayTag(asList(value).stream().mapToInt(v -> number(v).intValue())
                    .toArray());
            case Tag.TAG_LONG_ARRAY -> new LongArrayTag(asList(value).stream().mapToLong(v -> number(v).longValue())
                    .toArray());
            case Tag.TAG_LIST -> {
                ListTag list = new ListTag();
                for (Object entry : asList(value)) {
                    list.add(fromTypedMap(entry));
                }
                yield list;
            }
            case Tag.TAG_COMPOUND -> {
                CompoundTag compound = new CompoundTag();
                for (Map.Entry<?, ?> entry : asMap(value).entrySet()) {
                    try {
                        compound.put(String.valueOf(entry.getKey()), fromTypedMap(entry.getValue()));
                    } catch (IllegalArgumentException e) {
                        throw new IllegalArgumentException(
                                "Error converting entry '" + entry.getKey() + "': " + e.getMessage());
                    }
                }
                yield compound;
            }
            default -> throw new IllegalArgumentException("Unsupported NBT type '" + type.intValue() + "'.");
        };
    }

    private static Number number(Object value) {
        if (value instanceof Number number) {
            return number;
        }
        throw new IllegalArgumentException("Illegal or missing value.");
    }

    private static Map<?, ?> asMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            return map;
        }
        throw new IllegalArgumentException("Illegal value.");
    }

    /** Lua sequences arrive as maps of numbers; other keys, like {@code n} from {@code table.pack}, are ignored. */
    private static List<?> asList(Object value) {
        if (value instanceof List<?> list) {
            return list;
        } else if (value instanceof Object[] array) {
            return List.of(array);
        } else if (value instanceof String string) {
            return toList(string.getBytes(StandardCharsets.UTF_8));
        } else if (value instanceof byte[] bytes) {
            return toList(bytes);
        } else if (value instanceof int[] ints) {
            return java.util.Arrays.stream(ints).boxed().toList();
        } else if (value instanceof Map<?, ?> map) {
            return map.entrySet().stream()
                    .filter(e -> e.getKey() instanceof Number)
                    .sorted(Comparator.comparingDouble(e -> ((Number) e.getKey()).doubleValue()))
                    .map(Map.Entry::getValue)
                    .toList();
        }
        throw new IllegalArgumentException("Illegal or missing value.");
    }

    private static List<Byte> toList(byte[] bytes) {
        List<Byte> list = new ArrayList<>(bytes.length);
        for (byte b : bytes) {
            list.add(b);
        }
        return list;
    }
}
