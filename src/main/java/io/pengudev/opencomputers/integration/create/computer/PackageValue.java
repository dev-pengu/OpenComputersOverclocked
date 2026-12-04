package io.pengudev.opencomputers.integration.create.computer;

import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.prefab.AbstractValue;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A package a packager holds, as userdata: its address can be changed while the packager still holds it. Like
 * ComputerCraft's userdata it isn't saved: after the computer is reloaded, its methods fail.
 */
public final class PackageValue extends AbstractValue {

    private final PackagerBlockEntity packager;
    private final ItemStack box;
    private String address;

    public PackageValue() {
        this.packager = null;
        this.box = null;
    }

    PackageValue(PackagerBlockEntity packager, ItemStack box) {
        this.packager = packager;
        this.box = box;
        this.address = PackageItem.getAddress(box);
    }

    private ItemStack box() {
        if (box == null) {
            throw new IllegalStateException("package was lost when the computer was reloaded");
        }
        return box;
    }

    private boolean isEditable() {
        return packager != null && !packager.heldBox.isEmpty() && packager.heldBox == box;
    }

    @Callback(doc = "function():boolean -- Get whether the packager still holds the package, so it can be " +
            "changed.")
    public Object[] isEditable(Context context, Arguments args) {
        return new Object[] { isEditable() };
    }

    @Callback(doc = "function():string -- Get the package's address.")
    public Object[] getAddress(Context context, Arguments args) {
        if (isEditable()) {
            address = PackageItem.getAddress(box);
        }
        box();
        return new Object[] { address };
    }

    @Callback(doc = "function(address:string) -- Change the package's address, while the packager holds it.")
    public Object[] setAddress(Context context, Arguments args) {
        String value = args.checkString(0);
        if (!isEditable()) {
            throw new IllegalStateException("package is not editable");
        }
        PackageItem.addAddress(box, value);
        address = value;
        return null;
    }

    @Callback(doc = "function():table -- Get the package's items, by slot.")
    public Object[] list(Context context, Arguments args) {
        return new Object[] { ItemDetails.list(PackageItem.getContents(box())) };
    }

    @Callback(doc = "function(slot:number):table -- Get details of an item in the package.")
    public Object[] getItemDetail(Context context, Arguments args) {
        return new Object[] { ItemDetails.slot(PackageItem.getContents(box()), args.checkInteger(0)) };
    }

    @Callback(doc = "function():table -- Get the order the package is part of (orderID, index, isFinal, " +
            "linkIndex, isFinalLink, and the order's items and crafts), nil if none.")
    public Object[] getOrderData(Context context, Arguments args) {
        ItemStack box = box();
        if (!PackageItem.hasFragmentData(box)) {
            return new Object[] { null };
        }
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("orderID", PackageItem.getOrderId(box));
        order.put("index", PackageItem.getIndex(box) + 1);
        order.put("isFinal", PackageItem.isFinal(box));
        order.put("linkIndex", PackageItem.getLinkIndex(box) + 1);
        order.put("isFinalLink", PackageItem.isFinalLink(box));
        PackageOrderWithCrafts orderContext = PackageItem.getOrderContext(box);
        if (orderContext != null) {
            List<Object> items = new ArrayList<>();
            for (BigItemStack stack : orderContext.stacks()) {
                items.add(ItemDetails.basic(stack));
            }
            order.put("items", Tables.list(items));
            List<Object> crafts = new ArrayList<>();
            for (CraftingEntry entry : orderContext.orderedCrafts()) {
                Map<Integer, Object> recipe = new LinkedHashMap<>();
                int slot = 0;
                for (BigItemStack stack : entry.pattern().stacks()) {
                    slot++;
                    if (!stack.stack.isEmpty()) {
                        recipe.put(slot, BuiltInRegistries.ITEM.getKey(stack.stack.getItem()).toString());
                    }
                }
                crafts.add(Map.of("count", entry.count(), "recipe", recipe));
            }
            order.put("crafts", Tables.list(crafts));
        }
        return new Object[] { order };
    }
}
