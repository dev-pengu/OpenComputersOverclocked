package io.pengudev.opencomputers.integration.create.computer;

import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.simibubi.create.compat.computercraft.events.ComputerEvent;
import com.simibubi.create.compat.computercraft.events.PackageEvent;
import com.simibubi.create.compat.computercraft.events.RepackageEvent;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packagePort.PackagePortBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.repackager.RepackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour.RequestType;
import com.simibubi.create.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.PackageOrder;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.simibubi.create.content.logistics.tableCloth.TableClothBlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Create's logistics blocks. Package events are signals with the package's address, not the package (signals
 * can't carry objects); packagers' {@code getPackage} returns the package with methods.
 */
final class LogisticsEnvironments {

    private LogisticsEnvironments() {}

    /**
     * Frogports and postboxes. Signals {@code package_received(address, packageAddress)} and
     * {@code package_sent(address, packageAddress)}.
     */
    static final class PackagePort extends CreateEnvironment<PackagePortBlockEntity> {

        PackagePort(PackagePortBlockEntity blockEntity, String name) {
            super(blockEntity, name);
        }

        @Callback(doc = "function(address:string) -- Set the address filter of packages it takes.")
        public Object[] setAddress(Context context, Arguments args) {
            target.addressFilter = args.checkString(0);
            target.filterChanged();
            target.notifyUpdate();
            return null;
        }

        @Callback(doc = "function():string -- Get the address filter.")
        public Object[] getAddress(Context context, Arguments args) {
            return new Object[] { target.addressFilter };
        }

        @Callback(doc = "function():string -- Get whether it sends and receives (send_recieve) or only sends " +
                "(send) packages, nil if it isn't connected.")
        public Object[] getConfiguration(Context context, Arguments args) {
            if (target.target == null) {
                return new Object[] { null };
            }
            return new Object[] { target.acceptsPackages ? "send_recieve" : "send" };
        }

        @Callback(doc = "function(configuration:string):boolean -- Set it to send and receive (send_recieve) or " +
                "only send (send) packages. Returns false if it isn't connected.")
        public Object[] setConfiguration(Context context, Arguments args) {
            String configuration = args.checkString(0);
            if (target.target == null) {
                return new Object[] { false };
            }
            switch (configuration) {
                case "send_recieve" -> target.acceptsPackages = true;
                case "send" -> target.acceptsPackages = false;
                default -> throw new IllegalArgumentException(
                        ErrorMessage.UNKNOWN_CONFIGURATION.formatted(configuration,
                                "\"send_recieve\" and \"send\""));
            }
            target.filterChanged();
            target.notifyUpdate();
            return new Object[] { true };
        }

        @Callback(doc = "function():table -- Get the items in its inventory, by slot.")
        public Object[] list(Context context, Arguments args) {
            return new Object[] { ItemDetails.list(target.inventory) };
        }

        @Callback(doc = "function(slot:number):table -- Get details of the item in a slot.")
        public Object[] getItemDetail(Context context, Arguments args) {
            return new Object[] { ItemDetails.slot(target.inventory, args.checkInteger(0)) };
        }

        @Override
        public void onComputerEvent(ComputerEvent event) {
            if (event instanceof PackageEvent pkg) {
                signal(pkg.status, PackageItem.getAddress(pkg.box));
            }
        }
    }

    /**
     * Packagers and re-packagers. Signals {@code package_created(address, packageAddress)},
     * {@code package_received(address, packageAddress)} and, for re-packagers,
     * {@code package_repackaged(address, packageAddress, count)}.
     */
    static final class Packager extends CreateEnvironment<PackagerBlockEntity> {

        Packager(PackagerBlockEntity blockEntity) {
            super(blockEntity, blockEntity instanceof RepackagerBlockEntity ? "create_repackager" :
                    "create_packager");
        }

        @Override
        protected void onAttach() {
            target.hasCustomComputerAddress = false;
        }

        @Override
        protected void onDetach() {
            target.hasCustomComputerAddress = false;
        }

        @Callback(doc = "function():boolean -- Make a package from the inventory it's on. Returns false if it's " +
                "still holding one or made none.")
        public Object[] makePackage(Context context, Arguments args) {
            if (!target.heldBox.isEmpty()) {
                return new Object[] { false };
            }
            target.activate();
            return new Object[] { !target.heldBox.isEmpty() };
        }

        @Callback(doc = "function():table -- Get the items in the inventory it's on, by slot.")
        public Object[] list(Context context, Arguments args) {
            return new Object[] { ItemDetails.list(target.targetInventory.getInventory()) };
        }

        @Callback(doc = "function(slot:number):table -- Get details of the item in a slot of the inventory it's on.")
        public Object[] getItemDetail(Context context, Arguments args) {
            return new Object[] { ItemDetails.slot(target.targetInventory.getInventory(), args.checkInteger(0)) };
        }

        @Callback(doc = "function():string -- Get the address it gives packages.")
        public Object[] getAddress(Context context, Arguments args) {
            target.updateSignAddress();
            return new Object[] { target.signBasedAddress };
        }

        @Callback(doc = "function([address:string]) -- Set the address it gives packages, instead of its sign's; " +
                "nil for the sign's again.")
        public Object[] setAddress(Context context, Arguments args) {
            String address = args.optString(0, null);
            if (address != null) {
                target.customComputerAddress = address;
                target.signBasedAddress = address;
                target.hasCustomComputerAddress = true;
            } else {
                target.customComputerAddress = "";
                target.hasCustomComputerAddress = false;
            }
            return null;
        }

        @Callback(doc = "function():userdata -- Get the package it's holding, nil if none.")
        public Object[] getPackage(Context context, Arguments args) {
            ItemStack box = target.heldBox;
            return new Object[] { box.isEmpty() ? null : new PackageValue(target, box) };
        }

        @Override
        public void onComputerEvent(ComputerEvent event) {
            if (event instanceof RepackageEvent repackage) {
                signal("package_repackaged", PackageItem.getAddress(repackage.box), repackage.count);
            } else if (event instanceof PackageEvent pkg) {
                signal(pkg.status, PackageItem.getAddress(pkg.box));
            }
        }
    }

    static final class StockTicker extends CreateEnvironment<StockTickerBlockEntity> {

        StockTicker(StockTickerBlockEntity blockEntity) {
            super(blockEntity, "create_stock_ticker");
        }

        @Callback(doc = "function([detailed:boolean]):table -- Get the items in the logistics network.")
        public Object[] stock(Context context, Arguments args) {
            boolean detailed = args.optBoolean(0, false);
            List<Object> stock = new ArrayList<>();
            for (BigItemStack stack : target.getAccurateSummary().getStacks()) {
                stock.add(detailed ? ItemDetails.detailed(stack) : ItemDetails.basic(stack));
            }
            return new Object[] { Tables.list(stock) };
        }

        @Callback(doc = "function(index:number):table -- Get details of an entry of the network's items.")
        public Object[] getStockItemDetail(Context context, Arguments args) {
            return new Object[] { ItemDetails.slot(target.getAccurateSummary().getStacks(), args.checkInteger(0)) };
        }

        @Callback(doc = "function(address:string, filter:table...):number -- Request items matching the filters " +
                "(item tables, with _requestCount as the most to take) to be sent to the address. Returns the " +
                "number of items requested.")
        public Object[] requestFiltered(Context context, Arguments args) {
            String address = args.checkString(0);
            List<BigItemStack> stock = target.getAccurateSummary().getStacks();
            List<BigItemStack> order = new ArrayList<>();
            int total = 0;
            for (int i = 1; i < args.count(); i++) {
                if (!args.isTable(i)) {
                    throw new IllegalArgumentException(ErrorMessage.FILTER_NOT_TABLE);
                }
                Map<Object, Object> filter = Tables.normalize(args.checkTable(i));
                for (Object key : filter.keySet()) {
                    if (!(key instanceof String)) {
                        throw new IllegalArgumentException("filter keys must be strings");
                    }
                }
                int wanted = Integer.MAX_VALUE;
                if (filter.containsKey("_requestCount")) {
                    Object count = filter.remove("_requestCount");
                    if (!(count instanceof Number number) || number.intValue() < 1) {
                        throw new IllegalArgumentException(
                                ErrorMessage.INVALID_REQUEST_COUNT);
                    }
                    wanted = number.intValue();
                }
                for (BigItemStack entry : stock) {
                    int found = ItemFilters.matches(entry, filter);
                    if (found > 0) {
                        int take = Math.min(found, wanted);
                        wanted -= take;
                        total += take;
                        entry.count -= take;
                        order.add(new BigItemStack(entry.stack.copy(), take));
                    }
                    if (wanted <= 0) {
                        break;
                    }
                }
            }
            target.broadcastPackageRequest(RequestType.RESTOCK, PackageOrderWithCrafts.simple(order), null,
                    address);
            return new Object[] { total };
        }

        @Callback(doc = "function():table -- Get the payments it received, by slot.")
        public Object[] list(Context context, Arguments args) {
            return new Object[] { ItemDetails.list(target.getReceivedPaymentsHandler()) };
        }

        @Callback(doc = "function(slot:number):table -- Get details of a payment it received.")
        public Object[] getItemDetail(Context context, Arguments args) {
            return new Object[] { ItemDetails.slot(target.getReceivedPaymentsHandler(), args.checkInteger(0)) };
        }
    }

    static final class RedstoneRequester extends CreateEnvironment<RedstoneRequesterBlockEntity> {

        RedstoneRequester(RedstoneRequesterBlockEntity blockEntity) {
            super(blockEntity, "create_redstone_requester");
        }

        @Callback(doc = "function() -- Send its request.")
        public Object[] request(Context context, Arguments args) {
            target.triggerRequest();
            return null;
        }

        @Callback(doc = "function(item:string or table...) -- Set its request: up to 9 items, as ids or tables " +
                "with name and count (up to 256).")
        public Object[] setRequest(Context context, Arguments args) {
            target.encodedRequest = PackageOrderWithCrafts.simple(order(args, 0));
            target.notifyUpdate();
            return null;
        }

        @Callback(doc = "function(count:number, item:string or table...) -- Set its request to crafting the " +
                "items (up to 9, in a crafting grid's order) count times.")
        public Object[] setCraftingRequest(Context context, Arguments args) {
            int count = args.checkInteger(0);
            List<BigItemStack> stacks = order(args, 1);
            PackageOrder pattern = new PackageOrder(stacks.stream()
                    .map(stack -> new BigItemStack(stack.stack.copyWithCount(1))).toList());
            target.encodedRequest = new PackageOrderWithCrafts(new PackageOrder(stacks),
                    List.of(new CraftingEntry(pattern, count)));
            target.notifyUpdate();
            return null;
        }

        @Callback(doc = "function():table -- Get the items of its request.")
        public Object[] getRequest(Context context, Arguments args) {
            Map<Integer, Object> result = new LinkedHashMap<>();
            List<BigItemStack> stacks = target.encodedRequest.stacks();
            for (int i = 0; i < stacks.size(); i++) {
                if (!stacks.get(i).stack.isEmpty()) {
                    result.put(i + 1, ItemDetails.detailed(stacks.get(i)));
                }
            }
            return new Object[] { result };
        }

        @Callback(doc = "function():string -- Get whether it sends partial requests (allow_partial) or not " +
                "(strict).")
        public Object[] getConfiguration(Context context, Arguments args) {
            return new Object[] { target.allowPartialRequests ? "allow_partial" : "strict" };
        }

        @Callback(doc = "function(configuration:string) -- Set whether it sends partial requests (allow_partial) " +
                "or not (strict).")
        public Object[] setConfiguration(Context context, Arguments args) {
            String configuration = args.checkString(0);
            switch (configuration) {
                case "allow_partial" -> target.allowPartialRequests = true;
                case "strict" -> target.allowPartialRequests = false;
                default -> throw new IllegalArgumentException(
                        ErrorMessage.UNKNOWN_CONFIGURATION.formatted(configuration,
                                "\"allow_partial\" and \"strict\""));
            }
            target.notifyUpdate();
            return null;
        }

        @Callback(doc = "function(address:string) -- Set the address the request is sent to.")
        public Object[] setAddress(Context context, Arguments args) {
            target.encodedTargetAdress = args.checkString(0);
            target.notifyUpdate();
            return null;
        }

        @Callback(doc = "function():string -- Get the address the request is sent to.")
        public Object[] getAddress(Context context, Arguments args) {
            return new Object[] { target.encodedTargetAdress };
        }

        private static List<BigItemStack> order(Arguments args, int first) {
            List<BigItemStack> stacks = new ArrayList<>();
            for (int i = 0; i < 9; i++) {
                int index = first + i;
                Object arg = index < args.count() ? Tables.normalizeValue(args.checkAny(index)) : null;
                if (arg instanceof String id) {
                    stacks.add(new BigItemStack(new ItemStack(item(id)), 1));
                } else if (arg instanceof Map<?, ?> table) {
                    stacks.add(stack(table));
                } else {
                    stacks.add(new BigItemStack(ItemStack.EMPTY, 1));
                }
            }
            return stacks;
        }
    }

    static final class TableClothShop extends CreateEnvironment<TableClothBlockEntity> {

        TableClothShop(TableClothBlockEntity blockEntity) {
            super(blockEntity, "create_table_cloth_shop");
        }

        private void checkShop() {
            if (!target.isShop()) {
                throw new IllegalStateException(ErrorMessage.NOT_A_SHOP);
            }
        }

        @Callback(doc = "function():boolean -- Get whether the table cloth is a shop.")
        public Object[] isShop(Context context, Arguments args) {
            return new Object[] { target.isShop() };
        }

        @Callback(doc = "function():string -- Get the address bought items are sent to.")
        public Object[] getAddress(Context context, Arguments args) {
            checkShop();
            return new Object[] { target.requestData.encodedTargetAdress };
        }

        @Callback(doc = "function(address:string) -- Set the address bought items are sent to.")
        public Object[] setAddress(Context context, Arguments args) {
            checkShop();
            target.requestData.encodedTargetAdress = args.checkString(0);
            return null;
        }

        @Callback(doc = "function():table -- Get the price's item.")
        public Object[] getPriceTagItem(Context context, Arguments args) {
            checkShop();
            return new Object[] { ItemDetails.detailed(target.priceTag.getFilter()) };
        }

        @Callback(doc = "function([item:string]) -- Set the price's item, nil for none.")
        public Object[] setPriceTagItem(Context context, Arguments args) {
            checkShop();
            String id = args.optString(0, null);
            target.priceTag.setFilter(id == null ? ItemStack.EMPTY : new ItemStack(item(id)));
            return null;
        }

        @Callback(doc = "function():number -- Get the price's count.")
        public Object[] getPriceTagCount(Context context, Arguments args) {
            checkShop();
            return new Object[] { target.priceTag.count };
        }

        @Callback(doc = "function([count:number]) -- Set the price's count (1 to 100, default 1).")
        public Object[] setPriceTagCount(Context context, Arguments args) {
            checkShop();
            target.priceTag.count = Math.max(1, Math.min(100, args.optInteger(0, 1)));
            target.notifyUpdate();
            return null;
        }

        @Callback(doc = "function():table -- Get the items for sale.")
        public Object[] getWares(Context context, Arguments args) {
            checkShop();
            List<Object> wares = new ArrayList<>();
            for (BigItemStack stack : target.requestData.encodedRequest.stacks()) {
                wares.add(ItemDetails.detailed(stack));
            }
            return new Object[] { Tables.list(wares) };
        }

        @Callback(doc = "function(item:table...) -- Set the items for sale (up to 9, as tables with name and " +
                "count), on a table cloth without items on it.")
        public Object[] setWares(Context context, Arguments args) {
            if (!target.manuallyAddedItems.isEmpty()) {
                throw new IllegalStateException(ErrorMessage.TABLE_CLOTH_NOT_EMPTY);
            }
            List<BigItemStack> wares = new ArrayList<>();
            for (int i = 0; i < 9 && i < args.count(); i++) {
                Object arg = Tables.normalizeValue(args.checkAny(i));
                if (arg == null) {
                    continue;
                }
                if (!(arg instanceof Map<?, ?> table)) {
                    throw new IllegalArgumentException(ErrorMessage.INVALID_WARE_ENTRY);
                }
                BigItemStack stack = stack(table);
                if (stack.stack.isEmpty()) {
                    throw new IllegalArgumentException(ErrorMessage.INVALID_ITEM_AT_INDEX.formatted(i + 1));
                }
                wares.add(stack);
            }
            target.requestData.encodedRequest = PackageOrderWithCrafts.simple(wares);
            target.notifyUpdate();
            target.notifyShopUpdate();
            return null;
        }
    }

    private static Item item(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location == null ? Items.AIR : BuiltInRegistries.ITEM.get(location);
    }

    private static BigItemStack stack(Map<?, ?> table) {
        String name = table.get("name") instanceof String s ? s : "minecraft:air";
        int count = table.get("count") instanceof Number n ? n.intValue() : 1;
        if (count > 256) {
            throw new IllegalArgumentException(ErrorMessage.COUNT_EXCEEDS_LIMIT.formatted(name));
        }
        return new BigItemStack(new ItemStack(item(name)), count);
    }
}
