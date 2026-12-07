package io.pengudev.opencomputers.common.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.pengudev.opencomputers.api.OpenComputersAPI;
import lombok.Getter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.*;

public abstract class OCRegistry<K, V> implements Iterable<V> {

    public static final Map<ResourceLocation, OCRegistry<?, ?>> REGISTERED = new HashMap<>();

    protected final Map<K, V> entries;
    protected final Map<V, K> reversed;
    @Getter
    protected final ResourceLocation registryName;
    @Getter
    // Open for registration during mod loading, frozen once loading completes (see CommonProxy#loadComplete).
    protected boolean frozen = false;
    @Getter
    protected int version = 0;

    public OCRegistry(ResourceLocation registryName) {
        this.entries = new HashMap<>();
        this.reversed = new HashMap<>();
        this.registryName = registryName;

        REGISTERED.put(registryName, this);
    }

    public boolean containKey(K key) { return entries.containsKey(key); }

    public boolean containValue(V value) { return entries.containsValue(value); }

    public void freeze() {
        if (frozen) {
            throw new IllegalStateException("Attempted to freeze an already frozen registry!");
        }

        if (checkActiveModContainer()) {
            return;
        }

        this.frozen = true;
    }

    public void unfreeze() {
        if (!frozen) {
            throw new IllegalStateException("Attempted to unfreeze an already unfrozen registry!");
        }

        if (checkActiveModContainer()) {
            return;
        }

        this.frozen = false;
    }

    public <T extends V> T register(K key, T value) {
        if (entries.containsKey(key)) {
            throw new IllegalStateException("[register] Attempted to register a duplicate key: %s to %s".formatted(key, registryName));
        }
        return registerOrOverride(key, value);
    }

    public void remap(K oldKey, K newKey) {
        if (frozen) {
            throw new IllegalStateException("[register] Registry %s is frozen".formatted(registryName));
        }

        if (entries.containsKey(oldKey) || !entries.containsKey(newKey)) {
            return;
        }
        V newValue = entries.get(newKey);
        entries.put(oldKey, newValue);
        version++;
    }

    @Nullable
    public <T extends V> T replace(K key, T value) {
        return registerOrOverride(key, value);
    }

    public <T extends V> T registerOrOverride(K key, T value) {
        if (frozen) {
            throw new IllegalStateException("[register] Registry %s is frozen".formatted(registryName));
        }
        entries.put(key, value);
        reversed.put(value, key);
        version++;
        return value;
    }


    @NotNull
    @Override
    public @UnmodifiableView Iterator<V> iterator() {
        return registry().values().iterator();
    }

    public @UnmodifiableView Set<V> values() {
        return Collections.unmodifiableMap(reversed).keySet();
    }

    public @UnmodifiableView Set<K> keys() {
        return registry().keySet();
    }

    public @UnmodifiableView Set<Map.Entry<K, V>> entries() {
        return registry().entrySet();
    }

    public @UnmodifiableView Map<K, V> registry() {
        return Collections.unmodifiableMap(entries);
    }

    public void clear() {
        if (frozen) {
            throw new IllegalArgumentException("Registry is frozen!");
        }
        entries.clear();
        reversed.clear();
        version++;
    }

    @Nullable
    public V get(K key) {
        return entries.get(key);
    }

    public V getOrDefault(K key, V defaultValue) {
        return entries.getOrDefault(key, defaultValue);
    }

    public K getKey(V value) {
        return reversed.get(value);
    }

    public K getOrDefaultKey(V value, K defaultKey) {
        return reversed.getOrDefault(value, defaultKey);
    }

    public abstract void writeBuf(V value, FriendlyByteBuf buf);

    @Nullable
    public abstract V readBuf(FriendlyByteBuf buf);

    public abstract Tag saveToNBT(V value);

    @Nullable
    public abstract V loadFromNBT(Tag tag);

    public boolean remove(K name) {
        var value = entries.remove(name);
        if (value != null) {
            reversed.remove(value);
            version++;
            return true;
        }
        return false;
    }

    public abstract Codec<V> codec();

    /**
     * Returns true when a mod other than the registry's owner, Open Computers or Minecraft is the active
     * container, i.e. when the caller is not allowed to freeze or unfreeze this registry. Outside of mod loading
     * there is no active container, which means our own code is calling, so that is allowed.
     */
    private boolean checkActiveModContainer() {
        ModContainer container = ModLoadingContext.get().getActiveContainer();
        if (container == null) {
            return false;
        }
        String modId = container.getModId();
        return !modId.equals(this.registryName.getNamespace()) &&
                !modId.equals(OpenComputersAPI.MOD_ID) &&
                !modId.equals("minecraft");
    }


    public static class StringKeyed<V> extends OCRegistry<String, V> {

        public StringKeyed(ResourceLocation registryName) { super(registryName); }

        @Override
        public void writeBuf(V value, FriendlyByteBuf buf) {
            buf.writeBoolean(containValue(value));
            if (containValue(value)) {
                buf.writeUtf(getKey(value));
            }
        }

        @Override
        public @Nullable V readBuf(FriendlyByteBuf buf) {
            if (buf.readBoolean()) {
                return get(buf.readUtf());
            }
            return null;
        }

        @Override
        public Tag saveToNBT(V value) {
            if (containValue(value)) {
                return StringTag.valueOf(getKey(value));
            }
            return new CompoundTag();
        }

        @Override
        public @Nullable V loadFromNBT(Tag tag) {
            return get(tag.getAsString());
        }

        @Override
        public Codec<V> codec() {
            return Codec.STRING.flatXmap(
                    key -> Optional.ofNullable(this.get(key)).map(DataResult::success)
                            .orElseGet(() -> DataResult.error(
                                    () -> "Unknown registry key in %s: %s".formatted(this.registryName, key)
                            )),
                    val -> Optional.ofNullable(this.getKey(val)).map(DataResult::success)
                            .orElseGet(() -> DataResult.error(
                                    () -> "Unknown registry value in %s: %s".formatted(this.registryName, val)
                            ))
            );
        }
    }

    public static class RLKeyed<V> extends OCRegistry<ResourceLocation, V> {

        public RLKeyed(ResourceLocation registryName) { super(registryName); }

        @Override
        public void writeBuf(V value, FriendlyByteBuf buf) {
            buf.writeBoolean(containValue(value));
            if (containValue(value)) {
                buf.writeUtf(getKey(value).toString());
            }
        }

        @Override
        public @Nullable V readBuf(FriendlyByteBuf buf) {
            if (buf.readBoolean()) {
                return get(ResourceLocation.parse(buf.readUtf()));
            }
            return null;
        }

        @Override
        public Tag saveToNBT(V value) {
            if (containValue(value)) {
                return StringTag.valueOf(getKey(value).toString());
            }
            return new CompoundTag();
        }

        @Override
        public @Nullable V loadFromNBT(Tag tag) {
            return get(ResourceLocation.parse(tag.getAsString()));
        }

        @Override
        public Codec<V> codec() {
            return ResourceLocation.CODEC.flatXmap(
                    key -> Optional.ofNullable(this.get(key)).map(DataResult::success)
                            .orElseGet(() -> DataResult.error(
                                    () -> "Unknown registry key in %s: %s".formatted(this.registryName, key)
                            )),
                    val -> Optional.ofNullable(this.getKey(val)).map(DataResult::success)
                            .orElseGet(() -> DataResult.error(
                                    () -> "Unknown registry value in %s: %s".formatted(this.registryName, val)
                            ))
            );
        }
    }
}
