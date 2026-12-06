package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.common.blockentity.Hub;
import io.pengudev.opencomputers.common.blockentity.RelayBlockEntity;
import io.pengudev.opencomputers.common.registry.OCMenus;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;

import org.jetbrains.annotations.Nullable;

/** The relay's upgrades, and its relaying statistics. */
public class RelayMenu extends ComponentMenu {

    private final ContainerData stats;

    public RelayMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory, (RelayBlockEntity) inventory.player.level().getBlockEntity(buffer.readBlockPos()),
                new SimpleContainerData(5));
    }

    public RelayMenu(int id, Inventory inventory, RelayBlockEntity relay) {
        this(OCMenus.RELAY.get(), id, inventory, relay, new ContainerData() {

            @Override
            public int get(int index) {
                Hub hub = relay.hub();
                return switch (index) {
                    case 0 -> hub.relayDelay;
                    case 1 -> hub.relayAmount;
                    case 2 -> hub.maxQueueSize;
                    case 3 -> hub.packetsPerCycleAverage();
                    default -> hub.queueSize();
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

    private RelayMenu(@Nullable MenuType<?> type, int id, Inventory inventory, RelayBlockEntity relay,
                      ContainerData stats) {
        super(type, id, relay);
        this.stats = stats;
        addComponentSlot(151, 15, Slot.OCSlot.CPU);
        addComponentSlot(151, 34, Slot.OCSlot.Memory);
        addComponentSlot(151, 53, Slot.OCSlot.HDD);
        addComponentSlot(178, 15, Slot.OCSlot.Card);
        addPlayerInventory(inventory, 8, 84);
        addDataSlots(stats);
    }

    public int relayDelay() {
        return Math.max(1, stats.get(0));
    }

    public int relayAmount() {
        return stats.get(1);
    }

    public int maxQueueSize() {
        return stats.get(2);
    }

    public int packetsPerCycle() {
        return stats.get(3);
    }

    public int queueSize() {
        return stats.get(4);
    }
}
