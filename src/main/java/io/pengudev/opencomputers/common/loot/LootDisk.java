package io.pengudev.opencomputers.common.loot;

import io.pengudev.opencomputers.Constants;

import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.DyeColor;
import net.minecraftforge.registries.DataPackRegistryEvent;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * A floppy with read-only contents, found in chests. Datapacks define them in
 * {@code data/<namespace>/open_computers_rebooted/loot_disk/<name>.json}, synced to clients so they can be shown in
 * the creative tab:
 *
 * <pre>
 * { "name": { "translate": "...", "fallback": "My Program" }, "color": "lime", "files": "namespace:path/to.zip" }
 * </pre>
 *
 * The color defaults to gray, the files to {@code <namespace>:loot_disks/<name>.zip}: a zip in the datapack, at
 * {@code data/<namespace>/loot_disks/<name>.zip}, with the disk's files. How often a disk turns up in which chests is
 * up to the {@code open_computers_rebooted:chests/loot_disks} loot table and the global loot modifier using it.
 */
public record LootDisk(Component name, DyeColor color, Optional<ResourceLocation> files) {

    public static final ResourceKey<Registry<LootDisk>> REGISTRY = ResourceKey.createRegistryKey(
            Constants.resource("loot_disk"));

    public static final Codec<LootDisk> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.COMPONENT.fieldOf("name").forGetter(LootDisk::name),
            DyeColor.CODEC.optionalFieldOf("color", DyeColor.GRAY).forGetter(LootDisk::color),
            ResourceLocation.CODEC.optionalFieldOf("files").forGetter(LootDisk::files))
            .apply(instance, LootDisk::new));

    public ResourceLocation files(ResourceLocation id) {
        return files.orElseGet(() -> Constants.resource(
                id.getNamespace(), "loot_disks/" + id.getPath() + ".zip"));
    }

    public static void onNewRegistry(DataPackRegistryEvent.NewRegistry e) {
        e.dataPackRegistry(REGISTRY, CODEC, CODEC);
    }
}
