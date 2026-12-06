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
     * Get the compound tag based on the item stack to use for persisting the environment associated
     * with the specified item stack. This is only used if the item has an environment. This must
     * always be a child tag of the item stack's own compound tag, it will not be saved otherwise.
     * Built-in components use a child compound tag with the name <tt>oc:data</tt> which will also be
     * used if this returns <tt>null</tt>.
     * <br>
     * This tag will be passed to the environment's <tt>save</tt> and <tt>load</tt> methods when
     * appropriate (world save / load and when removed from their hosting inventory).
     * 
     * @param stack the item to get the child tag from
     * @return the tag to use for saving and loading, or <tt>null</tt> to use the default tag
     *         <tt>oc:data</tt>
     */
    CompoundTag dataTag(ItemStack stack);
}
