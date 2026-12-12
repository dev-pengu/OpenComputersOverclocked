package io.pengudev.opencomputers.api.driver;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * Interface for item component drivers, eg. internal drives, memory, and graphic cards.
 */
public interface Item extends Driver {

    /** The child of an item's tag that built-in components keep their data in. */
    String DATA_TAG = "oc:data";

    /**
     * Used to determine the item types this driver handles. Used to determine which driver to use for
     * an item when it should be installed in a computer.
     * 
     * @param stack the item to check
     * @return <tt>true</tt> if the item is supported; <tt>false</tt> otherwise
     */
    boolean worksWith(ItemStack stack);

    /**
     * Create a new managed environment interfacing the specified item. Used to connect the component
     * to the component network when it is added to a computer. To not implement this, it is safe to
     * return <tt>null</tt>. Keep in mid that the host's location may change if the owner is a robot.
     * This is important if the location is cached somewhere.
     * <br>
     * This is expected to return a <em>new instance</em> each time it is called. the created
     * instance's life cycle is managed by the host tha caused its creation.
     * 
     * @param stack the item stack for which to get the environment
     * @param host  the host the environment will be managed by
     * @return the environment for that item
     */
    ManagedEnvironment createEnvironment(ItemStack stack, EnvironmentHost host);

    /**
     * The slot type of the specified item this driver supports. Used to determine into which slot of
     * a computer the components this driver supports may go. This will only be called if a previous
     * call to {@link #worksWith(ItemStack)} with the same stack returned true.
     * 
     * @param stack the item stack to get the slot type of
     * @return the slot type of the specified item
     * @see io.pengudev.opencomputers.api.driver.item.Slot.OCSlot
     */
    Slot slot(ItemStack stack);

    /**
     * The tier of the specified item this driver supports. Used to determine into which slot of a
     * computer the components this driver supports may go. This will only be called if a previous call
     * to {@link #worksWith(ItemStack)} with the ame stack returned true. Tiers are zero indexes
     * 
     * @param stack the item stack to get the tier for
     * @return the tier of the specified item
     */
    int tier(ItemStack stack);

    /**
     * The read-only view of the item's environment data, passed to the environment's <tt>load</tt>
     * method. This must never change the stack: an item with an empty tag no longer stacks or matches
     * recipes with the same item without one. If the item has no data yet, return a new, empty
     * compound that is not attached to the stack.
     * <br>
     * Override this together with {@link #getOrCreateDataTag(ItemStack)} to keep the data somewhere
     * other than the default <tt>oc:data</tt> child of the stack's tag.
     *
     * @param stack the item to read the data of
     * @return the item's data; changes to it are only kept if the item already had data
     */
    default CompoundTag dataTag(ItemStack stack) {
        CompoundTag data = stack.getTagElement(DATA_TAG);
        return data != null ? data : new CompoundTag();
    }

    /**
     * The item's environment data for writing, passed to the environment's <tt>save</tt> method (on
     * world save and when the item is removed from its host). Creates the data, attached to the stack,
     * if the item has none yet; only call this when actually saving to the item.
     *
     * @param stack the item to get the data of
     * @return the item's data, attached to the stack
     */
    default CompoundTag getOrCreateDataTag(ItemStack stack) {
        return stack.getOrCreateTagElement(DATA_TAG);
    }
}
