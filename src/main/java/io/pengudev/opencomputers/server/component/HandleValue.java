package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.prefab.AbstractValue;

import net.minecraft.nbt.CompoundTag;

/**
 * A file handle as seen by user code: the address of the file system component and the handle id. Closes the file
 * when it's garbage collected in the machine.
 */
public final class HandleValue extends AbstractValue {

    private String owner = "";
    private int handle;

    /** For restoring saved values. */
    public HandleValue() {}

    public HandleValue(String owner, int handle) {
        this.owner = owner;
        this.handle = handle;
    }

    public String owner() {
        return owner;
    }

    public int handle() {
        return handle;
    }

    @Override
    public void dispose(Context context) {
        super.dispose(context);
        if (context.node() == null || context.node().network() == null) {
            return;
        }
        Node node = context.node().network().node(owner);
        if (node != null && node.host() instanceof FileSystemComponent fileSystem) {
            try {
                fileSystem.close(context, handle);
            } catch (Exception ignored) {
                // Already closed.
            }
        }
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        owner = nbt.getString("owner");
        handle = nbt.getInt("handle");
    }

    @Override
    public void save(CompoundTag nbt) {
        super.save(nbt);
        nbt.putInt("handle", handle);
        nbt.putString("owner", owner);
    }

    @Override
    public String toString() {
        return String.valueOf(handle);
    }
}
