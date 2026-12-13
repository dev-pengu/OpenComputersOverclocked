package io.pengudev.opencomputers.server.component;

import io.pengudev.opencomputers.Constants;
import io.pengudev.opencomputers.Constants.ErrorMessage;
import io.pengudev.opencomputers.api.StateAware;
import io.pengudev.opencomputers.api.component.RackBusConnectable;
import io.pengudev.opencomputers.api.component.RackMountable;
import io.pengudev.opencomputers.api.driver.DeviceInfo;
import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.machine.Arguments;
import io.pengudev.opencomputers.api.machine.Callback;
import io.pengudev.opencomputers.api.machine.Context;
import io.pengudev.opencomputers.api.network.Analyzable;
import io.pengudev.opencomputers.api.network.Component;
import io.pengudev.opencomputers.api.network.EnvironmentHost;
import io.pengudev.opencomputers.api.network.ManagedEnvironment;
import io.pengudev.opencomputers.api.network.Node;
import io.pengudev.opencomputers.api.network.Visibility;
import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.inventory.ItemComponents;
import io.pengudev.opencomputers.common.inventory.ServerItemInventory;
import io.pengudev.opencomputers.common.menu.DiskDriveMountableMenu;
import io.pengudev.opencomputers.common.registry.OCSounds;
import io.pengudev.opencomputers.server.network.NetworkAPIImpl;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Map;

/**
 * A disk drive for racks: a {@code disk_drive} component with a floppy slot, like the block. Sneak-clicking its
 * front ejects the floppy, or inserts the one in hand; clicking it opens its slot. Server side only.
 */
public class DiskDriveMountable implements RackMountable, EnvironmentHost, Analyzable, DeviceInfo, Container {

    private static final Map<String, String> DEVICE_INFO = Map.of(
            DeviceAttribute.Class, DeviceClass.Disk,
            DeviceAttribute.Description, "Floppy disk drive",
            DeviceAttribute.Vendor, Constants.DeviceInfo.DEFAULT_VENDOR,
            DeviceAttribute.Product, "RackDrive 100 Rev. 2");

    private final RackBlockEntity rack;
    private final int slot;
    private final Node node;
    private final ItemComponents floppy;
    public volatile long lastAccess;

    public DiskDriveMountable(RackBlockEntity rack, int slot, ItemStack stack) {
        this.rack = rack;
        this.slot = slot;
        node = NetworkAPIImpl.INSTANCE.newNode(this, Visibility.Network).withComponent("disk_drive").create();
        floppy = new ItemComponents(this, DiskDriveMountable.class, () -> node, 1);
        ServerItemInventory.load(stack, floppy.items());
    }

    @Override
    public Map<String, String> getDeviceInfo() {
        return DEVICE_INFO;
    }

    private @Nullable Node filesystemNode() {
        ManagedEnvironment component = floppy.component(0);
        return component == null ? null : component.node();
    }

    public boolean isFloppy(Node node) {
        return node != null && node == filesystemNode();
    }

    // ----------------------------------------------------------------------- //

    @Callback(doc = "function():boolean -- Checks whether some medium is currently in the drive.")
    public Object[] isEmpty(Context context, Arguments args) {
        return new Object[] { filesystemNode() == null };
    }

    @Callback(doc = "function([velocity:number]):boolean -- Eject the currently present medium from the drive.")
    public Object[] eject(Context context, Arguments args) {
        double velocity = Math.max(0, Math.min(1, args.optDouble(0, 0)));
        return new Object[] { eject(velocity) };
    }

    @Callback(doc = "function(): string -- Return the internal floppy disk address")
    public Object[] media(Context context, Arguments args) {
        Node node = filesystemNode();
        return node == null ? new Object[] { null, ErrorMessage.DRIVE_IS_EMPTY } : new Object[] { node.address() };
    }

    private boolean eject(double velocity) {
        ItemStack stack = removeItemNoUpdate(0);
        Level level = rack.getLevel();
        if (stack.isEmpty() || level == null) {
            return false;
        }
        Direction facing = rack.facing();
        ItemEntity entity = new ItemEntity(level, xPosition() + facing.getStepX() * 0.75, yPosition(),
                zPosition() + facing.getStepZ() * 0.75, stack);
        entity.setDeltaMovement(facing.getStepX() * velocity, 0, facing.getStepZ() * velocity);
        level.addFreshEntity(entity);
        return true;
    }

    // ----------------------------------------------------------------------- //
    // ManagedEnvironment

    @Override
    public Node node() {
        return node;
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void update() {}

    @Override
    public void onConnect(Node node) {
        if (node == this.node) {
            floppy.connect();
        }
    }

    @Override
    public void onDisconnect(Node node) {
        if (node == this.node) {
            floppy.disconnect();
        }
    }

    @Override
    public void onMessage(io.pengudev.opencomputers.api.network.Message message) {}

    @Override
    public void load(CompoundTag nbt) {
        node.load(nbt.getCompound("node"));
        ServerItemInventory.load(rack.getItem(slot), floppy.items());
    }

    @Override
    public void save(CompoundTag nbt) {
        CompoundTag nodeTag = new CompoundTag();
        node.save(nodeTag);
        nbt.put("node", nodeTag);
        floppy.saveAll();
        ServerItemInventory.save(rack.getItem(slot), floppy.items());
    }

    // ----------------------------------------------------------------------- //
    // RackMountable

    @Override
    public CompoundTag getData() {
        CompoundTag nbt = new CompoundTag();
        nbt.putLong("lastAccess", lastAccess);
        nbt.put("disk", getItem(0).save(new CompoundTag()));
        return nbt;
    }

    @Override
    public int getConnectableCount() {
        return 0;
    }

    @Override
    public @Nullable RackBusConnectable getConnectableAt(int index) {
        return null;
    }

    @Override
    public boolean onActivate(Player player, float hitX, float hitY) {
        if (!(player instanceof ServerPlayer serverPlayer) || !rack.stillValid(player)) {
            return true;
        }
        if (player.isShiftKeyDown()) {
            boolean hadDisk = !getItem(0).isEmpty();
            ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
            boolean holdsDisk = canPlaceItem(0, held);
            if (hadDisk) {
                eject(0);
            }
            if (holdsDisk) {
                setItem(0, held.split(1));
            }
            return hadDisk || holdsDisk;
        }
        NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                (id, inventory, p) -> new DiskDriveMountableMenu(id, inventory, this),
                rack.getItem(slot).getHoverName()), buffer -> {
                    buffer.writeBlockPos(rack.getBlockPos());
                    buffer.writeVarInt(slot);
                });
        return true;
    }

    @Override
    public EnumSet<State> getCurrentState() {
        return EnumSet.noneOf(StateAware.State.class);
    }

    public RackBlockEntity rack() {
        return rack;
    }

    public int slot() {
        return slot;
    }

    // ----------------------------------------------------------------------- //
    // Container, the floppy slot

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return getItem(0).isEmpty();
    }

    @Override
    public ItemStack getItem(int index) {
        return index == 0 ? floppy.items().get(0) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int index, int amount) {
        return removeItemNoUpdate(index);
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        ItemStack stack = getItem(index);
        if (!stack.isEmpty()) {
            floppy.removed(0, stack);
            playSound(OCSounds.FLOPPY_EJECT.get());
            changed();
        }
        return stack;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        if (index != 0) {
            return;
        }
        removeItemNoUpdate(0);
        if (!stack.isEmpty()) {
            ManagedEnvironment component = floppy.added(0, stack);
            if (component != null && component.node() instanceof Component node) {
                node.setVisibility(Visibility.Network);
            }
            playSound(OCSounds.FLOPPY_INSERT.get());
            changed();
        }
    }

    private void changed() {
        ServerItemInventory.save(rack.getItem(slot), floppy.items());
        rack.markChanged(slot);
        rack.setChanged();
    }

    private void playSound(SoundEvent sound) {
        Level level = rack.getLevel();
        if (level != null) {
            level.playSound(null, rack.getBlockPos(), sound, SoundSource.BLOCKS, 1, 1);
        }
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        Item driver = floppy.driverFor(stack);
        return index == 0 && driver != null && driver.slot(stack) == Slot.OCSlot.Floppy;
    }

    @Override
    public void setChanged() {
        rack.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return rack.stillValid(player) && rack.getMountable(slot) == this;
    }

    @Override
    public void clearContent() {
        removeItemNoUpdate(0);
    }

    // ----------------------------------------------------------------------- //
    // EnvironmentHost, for the floppy

    @Override
    public Level level() {
        return rack.getLevel();
    }

    @Override
    public double xPosition() {
        return rack.xPosition();
    }

    @Override
    public double yPosition() {
        return rack.yPosition();
    }

    @Override
    public double zPosition() {
        return rack.zPosition();
    }

    @Override
    public void markDirty() {
        rack.markDirty();
    }

    @Override
    public Node[] onAnalyze(ItemStack analyzer, UseOnContext context) {
        Node node = filesystemNode();
        return node == null ? new Node[0] : new Node[] { node };
    }
}
