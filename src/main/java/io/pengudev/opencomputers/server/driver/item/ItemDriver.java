package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.common.item.ItemTooltips;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/** Base for the drivers of the mod's own items. */
abstract class ItemDriver implements Item {

    @Override
    public int tier(ItemStack stack) {
        return 0;
    }

    @Override
    public CompoundTag dataTag(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(ItemTooltips.TAG_DATA, Tag.TAG_COMPOUND)) {
            tag.put(ItemTooltips.TAG_DATA, new CompoundTag());
        }
        return tag.getCompound(ItemTooltips.TAG_DATA);
    }

    /** Components only exist on the server; hosts on clients get none. */
    protected static boolean isClient(@Nullable EnvironmentHost host) {
        return host != null && host.level() != null && host.level().isClientSide();
    }
}
