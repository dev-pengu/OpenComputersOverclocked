package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.common.item.PocketGeneratorItem;
import io.pengudev.opencomputers.common.item.data.PocketGeneratorData;
import io.pengudev.opencomputers.common.registry.OCMenus;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PocketGeneratorMenu extends AbstractContainerMenu {

    public static final int BUTTON_TOGGLE_CHARGING = 0;

    private static final int SLOT_SIZE = 18;
    private static final int DATA_ENERGY = 0; // Two slots, as data slots are sent as shorts.
    private static final int DATA_CAPACITY = 2; // Two slots.
    private static final int DATA_BURN = 4; // Thousandths of the fuel left.
    private static final int DATA_FLAGS = 5;
    private static final int FLAG_CHARGING = 1;
    private static final int FLAG_LIT = 2;

    private final ItemStack stack;
    private final ContainerData data;
    private final int lockedSlot;

    public PocketGeneratorMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory, buffer.readEnum(InteractionHand.class), new SimpleContainer(1),
                new SimpleContainerData(6));
    }

    public PocketGeneratorMenu(int id, Inventory inventory, InteractionHand hand) {
        this(OCMenus.POCKET_GENERATOR.get(), id, inventory, hand,
                new FuelContainer(inventory.player.getItemInHand(hand)),
                new GeneratorData(inventory.player.getItemInHand(hand)));
    }

    private PocketGeneratorMenu(@Nullable MenuType<?> type, int id, Inventory inventory, InteractionHand hand,
                                Container fuel, ContainerData data) {
        super(type, id);
        this.stack = inventory.player.getItemInHand(hand);
        this.data = data;
        lockedSlot = hand == InteractionHand.MAIN_HAND ? inventory.selected : -1;

        addSlot(new Slot(fuel, 0, 80, 35) {

            @Override
            public boolean mayPlace(ItemStack item) {
                return PocketGeneratorItem.isFuel(item);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * SLOT_SIZE, 84 + row * SLOT_SIZE));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * SLOT_SIZE, 142) {

                @Override
                public boolean mayPickup(Player player) {
                    return getContainerSlot() != lockedSlot;
                }

                @Override
                public boolean mayPlace(ItemStack item) {
                    return getContainerSlot() != lockedSlot;
                }
            });
        }
        addDataSlots(data);
    }

    private static int join(ContainerData data, int index) {
        return (data.get(index) & 0xFFFF) | (data.get(index + 1) << 16);
    }

    public int energy() {
        return join(data, DATA_ENERGY);
    }

    public int capacity() {
        return join(data, DATA_CAPACITY);
    }

    public float burnProgress() {
        return data.get(DATA_BURN) / 1000f;
    }

    public boolean isLit() {
        return (data.get(DATA_FLAGS) & FLAG_LIT) != 0;
    }

    public boolean isCharging() {
        return (data.get(DATA_FLAGS) & FLAG_CHARGING) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_TOGGLE_CHARGING) {
            PocketGeneratorData.toggleCharging(stack);
            return true;
        }
        return false;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (clickType == ClickType.SWAP && button == lockedSlot) {
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || slot.getItem() == stack) {
            return ItemStack.EMPTY;
        }
        ItemStack item = slot.getItem();
        ItemStack before = item.copy();
        if (index == 0) {
            if (!moveItemStackTo(item, 1, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!PocketGeneratorItem.isFuel(item) || !moveItemStackTo(item, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (item.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return (player.getMainHandItem() == stack || player.getOffhandItem() == stack) &&
                stack.getItem() instanceof PocketGeneratorItem;
    }

    private record GeneratorData(ItemStack stack) implements ContainerData {

        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ENERGY -> PocketGeneratorData.energy(stack) & 0xFFFF;
                case DATA_ENERGY + 1 -> PocketGeneratorData.energy(stack) >>> 16;
                case DATA_CAPACITY -> PocketGeneratorItem.capacity() & 0xFFFF;
                case DATA_CAPACITY + 1 -> PocketGeneratorItem.capacity() >>> 16;
                case DATA_BURN -> Math.round(PocketGeneratorData.burnProgress(stack) * 1000);
                case DATA_FLAGS -> (PocketGeneratorData.isCharging(stack) ? FLAG_CHARGING : 0) |
                        (PocketGeneratorData.isLit(stack) ? FLAG_LIT : 0);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 6;
        }
    }

    private static final class FuelContainer implements Container {

        private final ItemStack generator;
        private @Nullable CompoundTag loaded;
        private ItemStack fuel = ItemStack.EMPTY;

        FuelContainer(ItemStack generator) {
            this.generator = generator;
            loaded = PocketGeneratorData.fuelTag(generator);
            fuel = PocketGeneratorData.fuel(generator);
        }

        private ItemStack fuel() {
            CompoundTag tag = PocketGeneratorData.fuelTag(generator);
            if (tag != loaded) {
                loaded = tag;
                fuel = tag == null ? ItemStack.EMPTY : ItemStack.of(tag);
            }
            return fuel;
        }

        @Override
        public int getContainerSize() {
            return 1;
        }

        @Override
        public boolean isEmpty() {
            return fuel().isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            return fuel();
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack removed = ContainerHelper.removeItem(List.of(fuel()), 0, amount);
            setChanged();
            return removed;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack removed = fuel();
            fuel = ItemStack.EMPTY;
            setChanged();
            return removed;
        }

        @Override
        public void setItem(int slot, ItemStack item) {
            fuel = item;
            setChanged();
        }

        @Override
        public void setChanged() {
            loaded = PocketGeneratorData.setFuel(generator, fuel);
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            setItem(0, ItemStack.EMPTY);
        }
    }
}
