package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.common.blockentity.RackBlockEntity;
import io.pengudev.opencomputers.common.inventory.InventorySlots;
import io.pengudev.opencomputers.common.inventory.ServerItemInventory;
import io.pengudev.opencomputers.common.registry.OCMenus;
import io.pengudev.opencomputers.server.component.RackServer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A server's components: of one in a rack, which can be turned on and off here, or of one in the player's hand,
 * which is locked in place while open.
 */
public class ServerMenu extends ComponentMenu {

    private static final int SLOT_SIZE = 18;

    private final @Nullable RackServer server;
    private final @Nullable BlockPos rackPos;
    private final int rackSlot;
    private final int tier;
    private final int lockedSlot;
    private final ContainerData running;
    private int nextSlot;

    public ServerMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory, buffer.readBoolean(), buffer);
    }

    private ServerMenu(@Nullable MenuType<?> type, int id, Inventory inventory, boolean inRack,
                       FriendlyByteBuf buffer) {
        this(type, id, inventory, inRack ? buffer.readBlockPos() : null, inRack ? buffer.readVarInt() : 0,
                inRack ? null : buffer.readEnum(InteractionHand.class), inRack ? buffer.readVarInt() : -1);
    }

    private ServerMenu(@Nullable MenuType<?> type, int id, Inventory inventory, @Nullable BlockPos rackPos,
                       int rackSlot, @Nullable InteractionHand hand, int tier) {
        this(type, id, inventory, hand == null ?
                new SimpleContainer(InventorySlots.server(tier).size()) :
                new ServerItemInventory(inventory.player.getItemInHand(hand)),
                null, rackPos, rackSlot, hand,
                hand == null ? tier :
                        io.pengudev.opencomputers.common.item.ServerItem.tier(inventory.player.getItemInHand(hand)));
    }

    public ServerMenu(int id, Inventory inventory, RackServer server) {
        this(OCMenus.SERVER.get(), id, inventory, server, server, server.rack().getBlockPos(), server.slot(), null,
                server.tier());
    }

    public ServerMenu(int id, Inventory inventory, InteractionHand hand) {
        this(OCMenus.SERVER.get(), id, inventory, new ServerItemInventory(inventory.player.getItemInHand(hand)),
                null, null, 0, hand,
                io.pengudev.opencomputers.common.item.ServerItem.tier(inventory.player.getItemInHand(hand)));
    }

    private ServerMenu(@Nullable MenuType<?> type, int id, Inventory inventory, Container container,
                       @Nullable RackServer server, @Nullable BlockPos rackPos, int rackSlot,
                       @Nullable InteractionHand hand, int tier) {
        super(type, id, container);
        this.server = server;
        this.rackPos = rackPos;
        this.rackSlot = rackSlot;
        this.tier = tier;
        this.lockedSlot = hand == InteractionHand.MAIN_HAND ? inventory.selected : -1;
        List<InventorySlots.SlotInfo> slots = InventorySlots.server(tier);
        for (int i = 0; i <= 1; i++) {
            add(slots, 76, 7 + i * SLOT_SIZE);
        }
        int vertical = Math.min(3, 1 + tier);
        for (int x : new int[] { 100, 124, 148 }) {
            for (int i = 0; i <= vertical; i++) {
                add(slots, x, 7 + i * SLOT_SIZE);
            }
        }
        for (int i = 2; i <= vertical; i++) {
            add(slots, 76, 7 + i * SLOT_SIZE);
        }
        add(slots, 26, 34);
        addPlayerInventory(inventory, 8, 84);
        running = new SimpleContainerData(1) {

            @Override
            public int get(int index) {
                return ServerMenu.this.server != null ? (ServerMenu.this.server.machine().isRunning() ? 1 : 0) :
                        super.get(index);
            }
        };
        addDataSlots(running);
    }

    private void add(List<InventorySlots.SlotInfo> slots, int x, int y) {
        if (nextSlot < slots.size()) {
            addComponentSlot(x, y, slots.get(nextSlot++).slot());
        }
    }

    public boolean isInRack() {
        return rackPos != null;
    }

    public @Nullable BlockPos rackPos() {
        return rackPos;
    }

    public int rackSlot() {
        return rackSlot;
    }

    public int tier() {
        return tier;
    }

    public @Nullable RackServer server() {
        return server;
    }

    public boolean isRunning() {
        return running.get(0) != 0;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (lockedSlot >= 0) {
            if (clickType == ClickType.SWAP && button == lockedSlot) {
                return;
            }
            if (slotId >= 0 && slotId < slots.size() && slots.get(slotId).container instanceof Inventory &&
                    slots.get(slotId).getContainerSlot() == lockedSlot) {
                return;
            }
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean stillValid(Player player) {
        if (server != null) {
            return server.stillValid(player);
        }
        if (container instanceof ServerItemInventory inventory) {
            return player.getMainHandItem() == inventory.container() ||
                    player.getOffhandItem() == inventory.container();
        }
        return !(rackPos != null && player.level().getBlockEntity(rackPos) instanceof RackBlockEntity rack) ||
                !rack.getItem(rackSlot).isEmpty();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (lockedSlot >= 0 && index >= 0 && index < slots.size() &&
                slots.get(index).container instanceof Inventory &&
                slots.get(index).getContainerSlot() == lockedSlot) {
            return ItemStack.EMPTY;
        }
        return super.quickMoveStack(player, index);
    }
}
