package io.pengudev.opencomputers.common.blockentity;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.StateAware;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Connector;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.SidedEnvironment;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.api.prefab.BlockEntityEnvironment;
import io.pengudev.opencomputers.common.item.PrintItem;
import io.pengudev.opencomputers.common.menu.PrinterMenu;
import io.pengudev.opencomputers.common.power.RfAcceptor;
import io.pengudev.opencomputers.common.print.PrintData;
import io.pengudev.opencomputers.common.print.PrintShape;
import io.pengudev.opencomputers.common.registry.OCBlockEntities;
import io.pengudev.opencomputers.common.registry.OCItems;
import io.pengudev.opencomputers.config.ConfigModules;
import io.pengudev.opencomputers.config.module.PowerConfig;
import io.pengudev.opencomputers.config.module.PrinterConfig;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Map;

/**
 * The 3D printer: a {@code printer3d} component computers configure a {@link PrintData} with, which it then prints
 * from chamelium and ink, as many times as asked.
 * <p>
 * The configuration is immutable and swapped under a lock, so the setters and getters are direct calls: a
 * computer can set up a whole model in one tick. Changes reach clients (for the preview above the printer) at
 * most once per tick. Inputs are only looked at when a slot changed or the buffers have room again, and the
 * costs and output stack are worked out once per configuration, so an idle printer does next to nothing.
 */
public class PrinterBlockEntity extends BlockEntityEnvironment implements SidedEnvironment, WorldlyContainer,
                                MenuProvider, DeviceInfo, StateAware {

    public static final int MAX_MATERIAL = 256000;
    public static final int MAX_INK = 100000;

    public static final int SLOT_MATERIAL = 0;
    public static final int SLOT_INK = 1;
    public static final int SLOT_OUTPUT = 2;
    private static final int[] SLOTS = { SLOT_MATERIAL, SLOT_INK, SLOT_OUTPUT };

    private static final String TAG_MATERIAL = "oc:material";
    private static final String TAG_INK = "oc:ink";
    private static final String TAG_ACTIVE = "oc:active";
    private static final String TAG_LIMIT = "oc:limit";
    private static final String TAG_OUTPUT = "oc:output";
    private static final String TAG_TOTAL = "oc:total";
    private static final String TAG_REMAINING = "oc:remaining";

    private final NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);

    private final Object lock = new Object();
    private PrintData data = PrintData.EMPTY;
    private @Nullable ItemStack template;
    private boolean active;
    private int limit;

    private int material;
    private int ink;
    private ItemStack printing = ItemStack.EMPTY;
    private double totalRequiredEnergy;
    private double requiredEnergy;

    private volatile boolean syncPending;
    private boolean inputsChanged = true;

    private final RfAcceptor rfAcceptor = new RfAcceptor(side -> node, this::getLevel,
            () -> ConfigModules.get(PrinterConfig.class).printerRate);

    public PrinterBlockEntity(BlockPos pos, BlockState state) {
        super(OCBlockEntities.PRINTER.get(), pos, state);
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network)
                .withComponent("printer3d")
                .withConnector(1000)
                .create();
    }

    private static PrinterConfig config() {
        return ConfigModules.get(PrinterConfig.class);
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return Map.of(
                DeviceAttribute.Class, DeviceClass.Printer,
                DeviceAttribute.Description, "3D Printer",
                DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
                DeviceAttribute.Product, "Omni-Materializer T6.1");
    }

    @Override
    public @Nullable Node sidedNode(Direction side) {
        return side != Direction.UP ? node : null;
    }

    @Override
    public boolean canConnect(Direction side) {
        return side != Direction.UP;
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        if (side != Direction.UP) {
            LazyOptional<T> energy = rfAcceptor.capability(capability, side);
            if (energy != null) {
                return energy;
            }
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        rfAcceptor.invalidate();
    }

    @Override
    public EnumSet<State> getCurrentState() {
        if (isPrinting()) {
            return EnumSet.of(State.Working);
        }
        return data().isPrintable() ? EnumSet.of(State.Idle) : EnumSet.noneOf(State.class);
    }

    // ----------------------------------------------------------------------- //

    public PrintData data() {
        synchronized (lock) {
            return data;
        }
    }

    private void setData(PrintData data) {
        synchronized (lock) {
            this.data = data;
            this.template = null;
            this.active = false;
        }
        syncPending = true;
    }

    private ItemStack template() {
        synchronized (lock) {
            if (template == null) {
                template = new ItemStack(OCItems.PRINT.get());
                data.writeTo(template);
            }
            return template;
        }
    }

    public boolean isPrinting() {
        return !printing.isEmpty();
    }

    public double progress() {
        return totalRequiredEnergy <= 0 ? 0 : (1 - requiredEnergy / totalRequiredEnergy) * 100;
    }

    public int material() {
        return material;
    }

    public int ink() {
        return ink;
    }

    // ----------------------------------------------------------------------- //

    @Callback(direct = true,
              doc = "function() -- Resets the configuration of the printer and stops printing " +
                      "(the current job will finish).")
    public Object[] reset(Context context, Arguments args) {
        setData(PrintData.EMPTY);
        return null;
    }

    @Callback(direct = true, doc = "function(value:string) -- Set a label for the block being printed.")
    public Object[] setLabel(Context context, Arguments args) {
        setData(data().withLabel(truncate(args.optString(0, null), 24)));
        return null;
    }

    @Callback(direct = true, doc = "function():string -- Get the current label for the block being printed.")
    public Object[] getLabel(Context context, Arguments args) {
        return new Object[] { data().label() };
    }

    @Callback(direct = true, doc = "function(value:string) -- Set a tooltip for the block being printed.")
    public Object[] setTooltip(Context context, Arguments args) {
        setData(data().withTooltip(truncate(args.optString(0, null), 128)));
        return null;
    }

    @Callback(direct = true, doc = "function():string -- Get the current tooltip for the block being printed.")
    public Object[] getTooltip(Context context, Arguments args) {
        return new Object[] { data().tooltip() };
    }

    @Callback(direct = true, doc = "function(value:number) -- Set what light level the printed block should have.")
    public Object[] setLightLevel(Context context, Arguments args) {
        int level = Math.max(0, Math.min(config().maxBaseLightLevel, args.checkInteger(0)));
        setData(data().withLightLevel(level));
        return null;
    }

    @Callback(direct = true, doc = "function():number -- Get which light level the printed block should have.")
    public Object[] getLightLevel(Context context, Arguments args) {
        return new Object[] { data().lightLevel() };
    }

    @Callback(direct = true,
              doc = "function(value:boolean or number) -- Set whether the printed block should emit " +
                      "redstone when in its active state.")
    public Object[] setRedstoneEmitter(Context context, Arguments args) {
        int level = args.isBoolean(0) ? args.checkBoolean(0) ? 15 : 0 :
                Math.max(0, Math.min(15, args.checkInteger(0)));
        setData(data().withRedstoneLevel(level));
        return null;
    }

    @Callback(direct = true,
              doc = "function():boolean, number -- Get whether the printed block should emit " +
                      "redstone when in its active state.")
    public Object[] isRedstoneEmitter(Context context, Arguments args) {
        PrintData data = data();
        return new Object[] { data.emitsRedstone(), data.redstoneLevel() };
    }

    @Callback(direct = true,
              doc = "function(value:boolean) -- Set whether the printed block should automatically " +
                      "return to its off state.")
    public Object[] setButtonMode(Context context, Arguments args) {
        setData(data().withButtonMode(args.checkBoolean(0)));
        return null;
    }

    @Callback(direct = true,
              doc = "function():boolean -- Get whether the printed block should automatically " +
                      "return to its off state.")
    public Object[] isButtonMode(Context context, Arguments args) {
        return new Object[] { data().buttonMode() };
    }

    @Callback(direct = true,
              doc = "function(collideOff:boolean, collideOn:boolean) -- Set whether the printed " +
                      "block should be collidable or not.")
    public Object[] setCollidable(Context context, Arguments args) {
        boolean collideOff = args.checkBoolean(0);
        boolean collideOn = args.checkBoolean(1);
        synchronized (lock) {
            data = data.withCollision(collideOff, collideOn);
            template = null;
        }
        syncPending = true;
        return null;
    }

    @Callback(direct = true,
              doc = "function():boolean, boolean -- Get whether the printed block should be " +
                      "collidable or not.")
    public Object[] isCollidable(Context context, Arguments args) {
        PrintData data = data();
        return new Object[] { !data.noclipOff(), !data.noclipOn() };
    }

    @Callback(direct = true,
              doc = "function(minX:number, minY:number, minZ:number, maxX:number, maxY:number, " +
                      "maxZ:number, texture:string[, state:boolean=false][,tint:number]) -- Adds a shape to the printers " +
                      "configuration, optionally specifying whether it is for the off or on state.")
    public Object[] addShape(Context context, Arguments args) {
        int x0 = clampPixel(args.checkInteger(0));
        int y0 = clampPixel(args.checkInteger(1));
        int z0 = 16 - clampPixel(args.checkInteger(2));
        int x1 = clampPixel(args.checkInteger(3));
        int y1 = clampPixel(args.checkInteger(4));
        int z1 = 16 - clampPixel(args.checkInteger(5));
        String texture = truncate(args.checkString(6), 64);
        boolean state = args.isBoolean(7) && args.checkBoolean(7);
        Integer tint = args.isInteger(7) ? Integer.valueOf(args.checkInteger(7)) :
                args.isInteger(8) ? Integer.valueOf(args.checkInteger(8)) : null;
        if (x0 == x1 || y0 == y1 || z0 == z1) {
            throw new IllegalArgumentException(ErrorMessage.EMPTY_BLOCK);
        }
        PrintShape shape = new PrintShape(Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1),
                Math.max(x0, x1), Math.max(y0, y1), Math.max(z0, z1), texture == null ? "" : texture, tint);
        int max = config().maxShapes;
        synchronized (lock) {
            if ((state ? data.on() : data.off()).size() >= max) {
                return new Object[] { null, ErrorMessage.MODEL_TOO_COMPLEX };
            }
            setData(data.withShape(shape, state));
        }
        return new Object[] { true };
    }

    @Callback(direct = true, doc = "function():number -- Get the number of shapes in the current configuration.")
    public Object[] getShapeCount(Context context, Arguments args) {
        PrintData data = data();
        return new Object[] { data.off().size(), data.on().size() };
    }

    @Callback(direct = true, doc = "function():number -- Get the maximum allowed number of shapes.")
    public Object[] getMaxShapeCount(Context context, Arguments args) {
        return new Object[] { config().maxShapes };
    }

    @Callback(direct = true,
              doc = "function([count:number]):boolean -- Commit and begin printing the current " +
                      "configuration.")
    public Object[] commit(Context context, Arguments args) {
        synchronized (lock) {
            if (!data.isPrintable()) {
                return new Object[] { null, ErrorMessage.MODEL_INVALID };
            }
            limit = (int) Math.max(0, Math.min(Integer.MAX_VALUE, args.optDouble(0, 1)));
            active = limit > 0;
        }
        return new Object[] { true };
    }

    @Callback(direct = true,
              doc = "function(): string, number or boolean -- The current state of the printer, " +
                      "`busy' or `idle', followed by the progress or model validity, respectively.")
    public Object[] status(Context context, Arguments args) {
        if (isPrinting()) {
            return new Object[] { "busy", progress() };
        }
        return new Object[] { "idle", data().isPrintable() };
    }

    private static int clampPixel(int value) {
        return Math.max(0, Math.min(16, value));
    }

    private static @Nullable String truncate(@Nullable String value, int length) {
        return value == null || value.length() <= length ? value : value.substring(0, length);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void serverTick() {
        super.serverTick();
        if (syncPending) {
            syncPending = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            setChanged();
        }
        startPrinting();
        if (isPrinting()) {
            continuePrinting();
        }
        if (inputsChanged) {
            inputsChanged = false;
            takeInputs();
        }
    }

    private void startPrinting() {
        if (isPrinting()) {
            return;
        }
        ItemStack template;
        int materialCost;
        int inkCost;
        synchronized (lock) {
            if (!active) {
                return;
            }
            if (!data.isPrintable() || data.materialCost() <= 0) {
                active = false;
                data = PrintData.EMPTY;
                this.template = null;
                syncPending = true;
                return;
            }
            template = template();
            materialCost = data.materialCost();
            inkCost = data.inkCost();
        }
        if (!canMerge(template) || material < materialCost || ink < inkCost) {
            return;
        }
        material -= materialCost;
        ink -= inkCost;
        synchronized (lock) {
            if (--limit < 1) {
                active = false;
            }
        }
        printing = template.copy();
        totalRequiredEnergy = config().printCost;
        requiredEnergy = totalRequiredEnergy;
        inputsChanged = true;
        setChanged();
    }

    private void continuePrinting() {
        PrinterConfig config = config();
        if (requiredEnergy > 0) {
            double want = Math.max(1, Math.min(requiredEnergy, config.printerTickAmount));
            boolean powered = ConfigModules.get(PowerConfig.class).ignorePower ||
                    node instanceof Connector connector && connector.tryChangeBuffer(-want);
            if (powered) {
                requiredEnergy -= want;
            }
        }
        if (requiredEnergy > 0) {
            return;
        }
        ItemStack output = items.get(SLOT_OUTPUT);
        if (output.isEmpty()) {
            items.set(SLOT_OUTPUT, printing);
        } else if (output.getCount() < output.getMaxStackSize() && ItemStack.isSameItemSameTags(output, printing)) {
            output.grow(1);
        } else {
            return;
        }
        printing = ItemStack.EMPTY;
        requiredEnergy = 0;
        setChanged();
    }

    private boolean canMerge(ItemStack template) {
        ItemStack output = items.get(SLOT_OUTPUT);
        return output.isEmpty() || output.getCount() < output.getMaxStackSize() &&
                ItemStack.isSameItemSameTags(output, template);
    }

    private void takeInputs() {
        int materialValue = materialValue(items.get(SLOT_MATERIAL));
        if (materialValue > 0 && MAX_MATERIAL - material >= materialValue) {
            items.get(SLOT_MATERIAL).shrink(1);
            material += materialValue;
            setChanged();
        }
        ItemStack inkStack = items.get(SLOT_INK);
        int inkValue = inkValue(inkStack);
        if (inkValue > 0 && MAX_INK - ink >= inkValue) {
            ItemStack remainder = inkStack.is(OCItems.INK_CARTRIDGE.get()) ?
                    new ItemStack(OCItems.INK_CARTRIDGE_EMPTY.get()) : inkStack.getCraftingRemainingItem();
            inkStack.shrink(1);
            if (inkStack.isEmpty()) {
                items.set(SLOT_INK, remainder);
            }
            ink += inkValue;
            setChanged();
        }
    }

    public static int materialValue(ItemStack stack) {
        if (stack.is(OCItems.CHAMELIUM.get())) {
            return config().materialValue;
        }
        if (stack.getItem() instanceof PrintItem) {
            return (int) (PrintItem.data(stack).materialCost() * config().recycleRate);
        }
        return 0;
    }

    public static int inkValue(ItemStack stack) {
        if (stack.is(OCItems.INK_CARTRIDGE.get())) {
            return config().inkValue;
        }
        if (stack.is(Tags.Items.DYES)) {
            return config().inkValue / 10;
        }
        return 0;
    }

    // ----------------------------------------------------------------------- //

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(items, slot, amount);
        if (!result.isEmpty()) {
            inputsChanged = true;
            setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public void setChanged() {
        inputsChanged = true;
        super.setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case SLOT_MATERIAL -> materialValue(stack) > 0;
            case SLOT_INK -> inkValue(stack) > 0;
            default -> false;
        };
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot != SLOT_OUTPUT && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return !canPlaceItem(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PrinterMenu(id, inventory, this);
    }

    // ----------------------------------------------------------------------- //

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
        synchronized (lock) {
            data = PrintData.load(tag.getCompound(PrintData.TAG));
            template = null;
            active = tag.getBoolean(TAG_ACTIVE);
            limit = tag.getInt(TAG_LIMIT);
        }
        material = tag.getInt(TAG_MATERIAL);
        ink = tag.getInt(TAG_INK);
        printing = tag.contains(TAG_OUTPUT) ? ItemStack.of(tag.getCompound(TAG_OUTPUT)) : ItemStack.EMPTY;
        totalRequiredEnergy = tag.getDouble(TAG_TOTAL);
        requiredEnergy = tag.getDouble(TAG_REMAINING);
        inputsChanged = true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        synchronized (lock) {
            tag.put(PrintData.TAG, data.save());
            tag.putBoolean(TAG_ACTIVE, active);
            tag.putInt(TAG_LIMIT, limit);
        }
        tag.putInt(TAG_MATERIAL, material);
        tag.putInt(TAG_INK, ink);
        if (!printing.isEmpty()) {
            tag.put(TAG_OUTPUT, printing.save(new CompoundTag()));
        }
        tag.putDouble(TAG_TOTAL, totalRequiredEnergy);
        tag.putDouble(TAG_REMAINING, requiredEnergy);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.put(PrintData.TAG, data().save());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        synchronized (lock) {
            data = PrintData.load(tag.getCompound(PrintData.TAG));
            template = null;
        }
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        handleUpdateTag(packet.getTag() == null ? new CompoundTag() : packet.getTag());
    }

    public ItemStack preview() {
        return data().off().isEmpty() ? ItemStack.EMPTY : template();
    }
}
