package io.pengudev.opencomputers.common.loot;

import io.pengudev.opencomputers.OpenComputers;
import io.pengudev.opencomputers.api.fs.FileSystem;
import io.pengudev.opencomputers.common.item.FileSystemItem;
import io.pengudev.opencomputers.common.item.FloppyDiskItem;
import io.pengudev.opencomputers.common.item.ItemTooltips;
import io.pengudev.opencomputers.server.fs.ArchiveFileSystem;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class LootDisks {

    public static final String TAG_LOOT_FACTORY = "oc:lootFactory";

    private static final Map<ResourceLocation, ArchiveFileSystem.Contents> CONTENTS = new ConcurrentHashMap<>();

    private LootDisks() {}

    public static ItemStack createItemStack(HolderLookup.Provider holders, ResourceLocation id, Item floppy) {
        return holders.lookup(LootDisk.REGISTRY)
                .flatMap(registry -> registry.get(ResourceKey.create(LootDisk.REGISTRY, id)))
                .map(holder -> createItemStack(id, holder.value(), floppy))
                .orElse(ItemStack.EMPTY);
    }

    private static ItemStack createItemStack(ResourceLocation id, LootDisk disk, Item floppy) {
        ItemStack stack = new ItemStack(floppy);
        stack.getOrCreateTag().putString(TAG_LOOT_FACTORY, id.toString());
        CompoundTag data = new CompoundTag();
        data.putString(FileSystemItem.TAG_LABEL, id.getPath());
        stack.getOrCreateTag().put(ItemTooltips.TAG_DATA, data);
        FloppyDiskItem.setColor(stack, disk.color());
        stack.setHoverName(disk.name());
        return stack;
    }

    public static List<ItemStack> all(HolderLookup.Provider holders, Item floppy) {
        return holders.lookup(LootDisk.REGISTRY).stream()
                .flatMap(HolderLookup.RegistryLookup::listElements)
                .sorted(Comparator.comparing(holder -> holder.key().location()))
                .map(holder -> createItemStack(holder.key().location(), holder.value(), floppy))
                .toList();
    }

    public static @Nullable FileSystem create(String factory) {
        MinecraftServer server = OpenComputers.getMinecraftServer();
        ResourceLocation id = ResourceLocation.tryParse(factory);
        if (server == null || id == null) {
            return null;
        }
        Optional<LootDisk> disk = server.registryAccess().registry(LootDisk.REGISTRY)
                .flatMap(registry -> registry.getOptional(id));
        if (disk.isEmpty()) {
            return null;
        }
        ResourceLocation files = disk.get().files(id);
        ArchiveFileSystem.Contents contents = CONTENTS.computeIfAbsent(files, location -> read(server, location));
        return contents == null ? null : new ArchiveFileSystem(contents);
    }

    private static @Nullable ArchiveFileSystem.Contents read(MinecraftServer server, ResourceLocation files) {
        Optional<Resource> resource = server.getResourceManager().getResource(files);
        if (resource.isEmpty()) {
            OpenComputers.log().warn("Missing the files of a loot disk, {}.", files);
            return null;
        }
        try (InputStream stream = resource.get().open()) {
            return ArchiveFileSystem.read(stream);
        } catch (IOException e) {
            OpenComputers.log().warn("Failed reading the files of a loot disk, {}.", files, e);
            return null;
        }
    }

    public static void clearCache() {
        CONTENTS.clear();
    }

    public static String factory(ItemStack stack) {
        return stack.getTag() == null ? "" : stack.getTag().getString(TAG_LOOT_FACTORY);
    }

    public static boolean isLootDisk(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains(TAG_LOOT_FACTORY);
    }
}
