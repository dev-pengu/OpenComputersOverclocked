package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.internal.Database;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.ManagedEnvironment;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;
import io.pengudev.opencomputers.util.DatabaseAccess;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import com.google.common.hash.Hashing;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;

/**
 * The {@code database} component of database upgrades: item stack descriptions, for other components to use, like
 * the geolyzer storing blocks and inventory controllers comparing stacks. The entries live in the upgrade's item.
 */
public class DatabaseUpgrade extends ManagedEnvironment implements Database, DeviceInfo {

    private final Container data;
    private Map<String, String> deviceInfo;

    public DatabaseUpgrade(Container data) {
        this.data = data;
        setNode(NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("database")
                .create());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        if (deviceInfo == null) {
            deviceInfo = Map.of(
                    DeviceAttribute.Class, DeviceClass.Generic,
                    DeviceAttribute.Description, "Object catalogue",
                    DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                    DeviceAttribute.Product, "iCatalogue (patent pending)",
                    DeviceAttribute.Capacity, String.valueOf(size()));
        }
        return deviceInfo;
    }

    // ----------------------------------------------------------------------- //
    // Database

    @Override
    public int size() {
        return data.getContainerSize();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return data.getItem(slot).copy();
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        data.setItem(slot, stack);
    }

    @Override
    public int findStackWithHash(String hash) {
        return indexOf(hash);
    }

    // ----------------------------------------------------------------------- //

    private int checkSlot(Arguments args, int index) {
        int slot = args.checkInteger(index) - 1;
        if (slot < 0 || slot >= size()) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
        }
        return slot;
    }

    @Callback(doc = "function(slot:number):table -- Get the representation of the item stack stored in the specified slot.")
    public Object[] get(Context context, Arguments args) {
        ItemStack stack = data.getItem(checkSlot(args, 0));
        return new Object[] { stack.isEmpty() ? null : stack.copy() };
    }

    @Callback(doc = "function(slot:number):string -- Computes a hash value for the item stack in the specified slot.")
    public Object[] computeHash(Context context, Arguments args) {
        ItemStack stack = data.getItem(checkSlot(args, 0));
        return stack.isEmpty() ? null : new Object[] { hash(stack) };
    }

    @Callback(doc = "function(hash:string):number -- Get the index of an item stack with the specified hash. Returns a negative value if no such stack was found.")
    public Object[] indexOf(Context context, Arguments args) {
        int slot = indexOf(args.checkString(0));
        return new Object[] { slot < 0 ? -1 : slot + 1 };
    }

    @Callback(doc = "function(slot:number):boolean -- Clears the specified slot. Returns true if there was something in the slot before.")
    public Object[] clear(Context context, Arguments args) {
        int slot = checkSlot(args, 0);
        boolean nonEmpty = !data.getItem(slot).isEmpty();
        data.setItem(slot, ItemStack.EMPTY);
        return new Object[] { nonEmpty };
    }

    @Callback(doc = "function(fromSlot:number, toSlot:number[, address:string]):boolean -- Copies an entry to another slot, optionally to another database. Returns true if something was overwritten.")
    public Object[] copy(Context context, Arguments args) {
        ItemStack entry = data.getItem(checkSlot(args, 0));
        Database target = args.count() > 2 ? DatabaseAccess.database(node(), args.checkString(2)) : this;
        int toSlot = args.checkInteger(1) - 1;
        if (toSlot < 0 || toSlot >= target.size()) {
            throw new IllegalArgumentException(ErrorMessage.INVALID_SLOT);
        }
        boolean nonEmpty = !target.getStackInSlot(toSlot).isEmpty();
        target.setStackInSlot(toSlot, entry.copy());
        return new Object[] { nonEmpty };
    }

    @Callback(doc = "function(address:string):number -- Copies the data stored in this database to another database with the specified address.")
    public Object[] clone(Context context, Arguments args) {
        Database target = DatabaseAccess.database(node(), args.checkString(0));
        int count = Math.min(size(), target.size());
        for (int slot = 0; slot < count; slot++) {
            target.setStackInSlot(slot, data.getItem(slot).copy());
        }
        context.pause(0.25);
        return new Object[] { count };
    }

    private int indexOf(String hash) {
        for (int slot = 0; slot < size(); slot++) {
            ItemStack stack = data.getItem(slot);
            if (!stack.isEmpty() && hash(stack).equals(hash)) {
                return slot;
            }
        }
        return -1;
    }

    static String hash(ItemStack stack) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            NbtIo.write(stack.save(new CompoundTag()), new DataOutputStream(bytes));
            return Hashing.sha256().hashBytes(bytes.toByteArray()).toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
