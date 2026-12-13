package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.common.blockentity.RobotBlockEntity;
import io.pengudev.opencomputers.common.registry.OCMenus;
import io.pengudev.opencomputers.common.robot.Robot;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A robot's GUI: its screen if it has one, its tool and container slots, its main inventory (16
 * slots shown at a time, scrolled in rows), and the player's inventory. The scroll offset is kept
 * in sync with the server, which shows the matching slots.
 */
public class RobotMenu extends AbstractContainerMenu {

    public static final int SCROLL_BUTTON = 1000;
    private static final int ENERGY_FACTOR = 100;

    private final Container container;
    private final @Nullable Robot robot;
    private final ContainerData data;
    private final boolean hasScreen;
    private final @Nullable CompoundTag screenState;
    private final boolean hasKeyboard;
    private final int deltaY;
    private int offset;

    public RobotMenu(
                     @Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(
                type,
                id,
                inventory,
                robotAt(inventory, buffer),
                buffer.readNbt(),
                buffer.readBoolean(),
                new SimpleContainerData(5));
    }

    private static @Nullable Robot robotAt(Inventory inventory, FriendlyByteBuf buffer) {
        return inventory.player.level().getBlockEntity(buffer.readBlockPos()) instanceof RobotBlockEntity proxy ?
                proxy.robot() : null;
    }

    public RobotMenu(int id, Inventory inventory, RobotBlockEntity proxy) {
        this(
                OCMenus.ROBOT.get(),
                id,
                inventory,
                proxy.robot(),
                null,
                proxy.robot().hasKeyboard(),
                new ContainerData() {

                    @Override
                    public int get(int index) {
                        Robot robot = proxy.robot();
                        return switch (index) {
                            case 0 -> robot.isRunning() ? 1 : 0;
                            case 1 -> (int) (robot.globalBuffer() / ENERGY_FACTOR);
                            case 2 -> (int) (robot.globalBufferSize() / ENERGY_FACTOR);
                            case 3 -> robot.selectedSlot();
                            default -> robot.inventory().inventorySize();
                        };
                    }

                    @Override
                    public void set(int index, int value) {}

                    @Override
                    public int getCount() {
                        return 5;
                    }
                });
    }

    private RobotMenu(
                      @Nullable MenuType<?> type,
                      int id,
                      Inventory inventory,
                      @Nullable Robot robot,
                      @Nullable CompoundTag screenState,
                      boolean hasKeyboard,
                      ContainerData data) {
        super(type, id);
        this.robot = robot;
        this.data = data;
        this.screenState = screenState;
        this.hasKeyboard = hasKeyboard;
        boolean server = !inventory.player.level().isClientSide();
        this.container = server && robot != null ? robot : new SimpleContainer(Robot.SIZE);
        this.hasScreen = server ? robot != null && robot.screen() != null : screenState != null;
        this.deltaY = hasScreen ? 0 : 256 - 108;
        addSlot(new RobotSlot(0, 170, 232 - deltaY));
        for (int i = 1; i < Robot.EQUIPMENT_SLOTS; i++) {
            addSlot(new RobotSlot(i, 170 + i * 18, 232 - deltaY));
        }
        for (int i = 0; i < 16; i++) {
            addSlot(new InventorySlot(i, 170 + (i % 4) * 18, 156 + (i / 4) * 18 - deltaY));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(
                        new net.minecraft.world.inventory.Slot(
                                inventory, col + row * 9 + 9, 6 + col * 18, 174 + row * 18 - deltaY));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new net.minecraft.world.inventory.Slot(inventory, col, 6 + col * 18, 232 - deltaY));
        }
        addDataSlots(data);
    }

    public @Nullable Robot robot() {
        return robot;
    }

    public boolean hasScreen() {
        return hasScreen;
    }

    public @Nullable CompoundTag screenState() {
        return screenState;
    }

    public boolean hasKeyboard() {
        return hasKeyboard;
    }

    public int deltaY() {
        return deltaY;
    }

    public boolean isRunning() {
        return data.get(0) != 0;
    }

    public double energy() {
        return data.get(1) * (double) ENERGY_FACTOR;
    }

    public double maxEnergy() {
        return data.get(2) * (double) ENERGY_FACTOR;
    }

    public int selectedSlot() {
        return data.get(3);
    }

    public int inventorySize() {
        return data.get(4);
    }

    public int offset() {
        return offset;
    }

    public int maxOffset() {
        return Math.max(0, inventorySize() / 4 - 4);
    }

    public void setOffset(int value) {
        offset = Math.max(0, Math.min(maxOffset(), value));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= SCROLL_BUTTON && id < SCROLL_BUTTON + Robot.MAX_INVENTORY / 4) {
            setOffset(id - SCROLL_BUTTON);
            return true;
        }
        return false;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        net.minecraft.world.inventory.Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        int robotSlots = Robot.EQUIPMENT_SLOTS + 16;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < robotSlots) {
            ItemStack taken = slot.remove(stack.getCount());
            if (!moveItemStackTo(taken, robotSlots, slots.size(), true)) {
                slot.set(taken);
                return ItemStack.EMPTY;
            }
            if (!taken.isEmpty()) {
                slot.set(taken);
            }
            return original;
        }
        if (!(container instanceof Robot r)) {
            return ItemStack.EMPTY;
        }
        ItemStack rest = r.inventory().insert(stack);
        if (rest.getCount() == stack.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.set(rest);
        return original;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return container.stillValid(player);
    }

    public class RobotSlot extends net.minecraft.world.inventory.Slot {

        RobotSlot(int index, int x, int y) {
            super(RobotMenu.this.container, index, x, y);
        }

        public @Nullable Slot type() {
            if (getContainerSlot() == 0) {
                return null;
            }
            return robot == null ? null : robot.containerSlotType(getContainerSlot());
        }

        public int tier() {
            return robot == null ? -1 : robot.containerSlotTier(getContainerSlot());
        }

        @Override
        public boolean isActive() {
            return getContainerSlot() == 0 || type() != null;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isActive() && (robot == null || robot.canPlaceItem(getContainerSlot(), stack));
        }

        @Override
        public int getMaxStackSize() {
            return getContainerSlot() == 0 ? 64 : 1;
        }
    }

    public class InventorySlot extends net.minecraft.world.inventory.Slot {

        private final int display;

        InventorySlot(int display, int x, int y) {
            super(RobotMenu.this.container, Robot.EQUIPMENT_SLOTS + display, x, y);
            this.display = display;
        }

        public int inventoryIndex() {
            return offset * 4 + display;
        }

        private int index() {
            return Robot.EQUIPMENT_SLOTS + inventoryIndex();
        }

        @Override
        public boolean isActive() {
            return inventoryIndex() < inventorySize();
        }

        @Override
        public @NotNull ItemStack getItem() {
            return container.getItem(index());
        }

        @Override
        public void set(@NotNull ItemStack stack) {
            container.setItem(index(), stack);
            setChanged();
        }

        @Override
        public void setByPlayer(@NotNull ItemStack stack) {
            set(stack);
        }

        @Override
        public @NotNull ItemStack remove(int amount) {
            return container.removeItem(index(), amount);
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) {
            return isActive();
        }

        @Override
        public boolean hasItem() {
            return !getItem().isEmpty();
        }
    }
}
