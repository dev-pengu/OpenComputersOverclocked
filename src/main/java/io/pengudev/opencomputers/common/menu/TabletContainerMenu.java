package io.pengudev.opencomputers.common.menu;

import io.pengudev.opencomputers.api.driver.Item;
import io.pengudev.opencomputers.api.driver.item.Container;
import io.pengudev.opencomputers.api.driver.item.Slot;
import io.pengudev.opencomputers.api.internal.Tablet;
import io.pengudev.opencomputers.common.item.TabletItem;
import io.pengudev.opencomputers.common.item.data.TabletData;
import io.pengudev.opencomputers.common.registry.OCMenus;
import io.pengudev.opencomputers.server.driver.DriverRegistry;
import io.pengudev.opencomputers.server.driver.item.DriverScreen;
import io.pengudev.opencomputers.server.tablet.TabletWrapper;
import io.pengudev.opencomputers.server.tablet.Tablets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

/**
 * The slot a tablet's card or upgrade container provides, opened by sneak-using a tablet with a container. Its
 * content can be changed while the tablet runs. The tablet itself can't be moved while it's open.
 */
public class TabletContainerMenu extends ComponentMenu {

    private final ItemStack tablet;
    private final int lockedSlot;

    public TabletContainerMenu(@Nullable MenuType<?> type, int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(type, id, inventory, buffer.readEnum(InteractionHand.class), new SimpleContainer(1) {

            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return fits(inventory.player.getItemInHand(InteractionHand.MAIN_HAND), stack) ||
                        fits(inventory.player.getItemInHand(InteractionHand.OFF_HAND), stack);
            }
        });
    }

    public TabletContainerMenu(int id, Inventory inventory, InteractionHand hand, TabletWrapper wrapper) {
        this(OCMenus.TABLET_CONTAINER.get(), id, inventory, hand, new WrapperContainer(wrapper,
                inventory.player.getItemInHand(hand)));
    }

    private TabletContainerMenu(@Nullable MenuType<?> type, int id, Inventory inventory, InteractionHand hand,
                                net.minecraft.world.Container container) {
        super(type, id, container);
        tablet = inventory.player.getItemInHand(hand);
        lockedSlot = hand == InteractionHand.MAIN_HAND ? inventory.selected : -1;
        addComponentSlot(80, 35, providedSlot(tablet));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new net.minecraft.world.inventory.Slot(inventory, col + row * 9 + 9, 8 + col * 18,
                        84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new net.minecraft.world.inventory.Slot(inventory, col, 8 + col * 18, 142) {

                @Override
                public boolean mayPickup(Player player) {
                    return getContainerSlot() != lockedSlot;
                }
            });
        }
    }

    public static Slot providedSlot(ItemStack tablet) {
        ItemStack container = new TabletData(tablet).container;
        return DriverRegistry.INSTANCE.driverFor(container) instanceof Container driver ?
                driver.providedSlot(container) : Slot.OCSlot.Upgrade;
    }

    public static boolean fits(ItemStack tablet, ItemStack stack) {
        if (!(tablet.getItem() instanceof TabletItem) || stack.isEmpty()) {
            return false;
        }
        ItemStack container = new TabletData(tablet).container;
        if (!(DriverRegistry.INSTANCE.driverFor(container) instanceof Container provider)) {
            return false;
        }
        Item driver = DriverRegistry.INSTANCE.driverFor(stack, Tablet.class);
        return driver != null && driver != DriverScreen.INSTANCE && driver.slot(stack) ==
                provider.providedSlot(container) && driver.tier(stack) <= provider.providedTier(container);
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
        if (index != 0) {
            return super.quickMoveStack(player, index);
        }
        ItemStack content = container.removeItem(0, 1);
        if (content.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack original = content.copy();
        if (!moveItemStackTo(content, 1, slots.size(), true)) {
            container.setItem(0, content);
            return ItemStack.EMPTY;
        }
        if (!content.isEmpty()) {
            player.drop(content, false);
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getMainHandItem() == tablet || player.getOffhandItem() == tablet;
    }

    private static final class WrapperContainer extends SimpleContainer {

        private final TabletWrapper wrapper;
        private final ItemStack tablet;

        WrapperContainer(TabletWrapper wrapper, ItemStack tablet) {
            super(1);
            this.wrapper = wrapper;
            this.tablet = tablet;
        }

        @Override
        public ItemStack getItem(int slot) {
            return wrapper.containerContent();
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            wrapper.setContainerContent(stack);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack content = wrapper.containerContent();
            if (content.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            wrapper.setContainerContent(ItemStack.EMPTY);
            return content;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return removeItem(slot, 1);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return fits(tablet, stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    public static void open(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (new TabletData(stack).container.isEmpty()) {
            return;
        }
        TabletWrapper wrapper = Tablets.get(stack, player);
        net.minecraftforge.network.NetworkHooks.openScreen(player, new net.minecraft.world.SimpleMenuProvider(
                (id, inventory, p) -> new TabletContainerMenu(id, inventory, hand, wrapper), stack.getHoverName()),
                buffer -> buffer.writeEnum(hand));
    }
}
