package io.pengudev.opencomputers.server.driver.item;

import io.pengudev.opencomputers.api.driver.EnvironmentProvider;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.common.item.ItemTooltips;
import io.pengudev.opencomputers.common.item.TabletItem;
import io.pengudev.opencomputers.common.item.data.TabletData;
import io.pengudev.opencomputers.server.tablet.Tablets;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/**
 * Tablets, as items in chargers: their hard drive, as a {@code filesystem} component in the
 * charger's network. The tablet stops while its drive is used this way.
 */
public class DriverTablet extends ItemDriver {

    public static final DriverTablet INSTANCE = new DriverTablet();
    public static final EnvironmentProvider PROVIDER = stack -> {
        if (!INSTANCE.worksWith(stack)) {
            return null;
        }
        ItemStack drive = drive(stack);
        return drive.isEmpty() ? null : DriverFileSystem.PROVIDER.getEnvironment(drive);
    };

    private DriverTablet() {}

    @Override
    public boolean worksWith(ItemStack stack) {
        return stack.getItem() instanceof TabletItem;
    }

    @Override
    public Slot slot(ItemStack stack) {
        return Slot.OCSlot.Tablet;
    }

    private static int driveIndex(ItemStack stack) {
        TabletData data = new TabletData(stack);
        for (int i = 0; i < data.items.size(); i++) {
            if (DriverFileSystem.INSTANCE.worksWith(data.items.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private static ItemStack drive(ItemStack stack) {
        int index = driveIndex(stack);
        return index < 0 ? ItemStack.EMPTY : new TabletData(stack).items.get(index);
    }

    @Override
    public @Nullable ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host) {
        if (isClient(host)) {
            return null;
        }
        Tablets.unload(stack);
        ItemStack drive = drive(stack);
        if (drive.isEmpty()) {
            return null;
        }
        ManagedEnvironment environment = (ManagedEnvironment) DriverFileSystem.INSTANCE.createEnvironment(drive, host);
        if (environment == null || !(environment.node() instanceof Component component)) {
            return null;
        }
        component.setVisibility(Visibility.Network);
        CompoundTag data = getOrCreateDataTag(stack);
        CompoundTag node = data.getCompound("node");
        node.putInt("visibility", Visibility.Network.ordinal());
        data.put("node", node);
        return environment;
    }

    /** The data of the tablet's drive, which lives in the tablet's stored items rather than in its own tag. */
    @Override
    public CompoundTag dataTag(ItemStack stack) {
        return driveData(stack, false);
    }

    @Override
    public CompoundTag getOrCreateDataTag(ItemStack stack) {
        return driveData(stack, true);
    }

    private CompoundTag driveData(ItemStack stack, boolean create) {
        int index = driveIndex(stack);
        CompoundTag tag = stack.getTag();
        if (index < 0 || tag == null) {
            return new CompoundTag();
        }
        ListTag items = tag.getList(TabletData.TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag slot = items.getCompound(i);
            if (slot.getByte("slot") != index) {
                continue;
            }
            CompoundTag item = slot.getCompound("item");
            CompoundTag itemTag = item.getCompound("tag");
            CompoundTag data = itemTag.getCompound(ItemTooltips.TAG_DATA);
            if (create) {
                slot.put("item", item);
                item.put("tag", itemTag);
                itemTag.put(ItemTooltips.TAG_DATA, data);
            }
            return data;
        }
        return new CompoundTag();
    }
}
